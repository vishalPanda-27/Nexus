package com.vishal.nexus.notification;
import com.vishal.nexus.attendance.AttendanceSettings;
import com.vishal.nexus.security.*;
import com.vishal.nexus.user.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named="NEXUS_AVAILABILITY_INTEGRATION",matches="true")
class NotificationIntegrationTest {
 @Autowired TestRestTemplate http;@Autowired UserRepository users;@Autowired JwtService jwt;@Autowired AttendanceSettings settings;@Autowired MeetingReminderJob reminders;
 record Account(String id,String token){}
 Account account(Role role){var u=new User();u.setId(UUID.randomUUID().toString());u.setEmail(u.getId()+"@example.test");u.setDisplayName("Notify "+role);u.setEnabled(true);u.setVerified(true);u.setPasswordHash("unused");u.setCreatedAt(Instant.now());var r=new UserRole();r.setId(UUID.randomUUID().toString());r.setUser(u);r.setRole(role);u.getRoles().add(r);users.saveAndFlush(u);return new Account(u.getId(),jwt.issue(u.getId(),List.of(role)));}
 ResponseEntity<JsonNode> call(String token,String path,HttpMethod method,Object body){var h=new HttpHeaders();if(token!=null)h.setBearerAuth(token);h.setContentType(MediaType.APPLICATION_JSON);return http.exchange("/api/v1"+path,method,new HttpEntity<>(body,h),JsonNode.class);}
 JsonNode data(ResponseEntity<JsonNode> r){assertEquals(200,r.getStatusCode().value(),String.valueOf(r.getBody()));return r.getBody().path("data");}
 long unread(Account a){return data(call(a.token(),"/notifications/unread-count",HttpMethod.GET,null)).path("unread").asLong();}
 Map<String,Object> meeting(LocalDateTime start,int minutes,List<String> people){return Map.of("title","Sync","agenda","Agenda","date",start.toLocalDate().toString(),"startTime",start.toLocalTime().withSecond(0).withNano(0).toString(),"endTime",start.plusMinutes(minutes).toLocalTime().withSecond(0).withNano(0).toString(),"type","VIRTUAL","location","Video link","participantIds",people);}
 @Test void recipientScopedDeliveryReadStatePreferencesAndAnnouncements(){
  var org=account(Role.EMPLOYEE);var guest=account(Role.EMPLOYEE);var outsider=account(Role.EMPLOYEE);var admin=account(Role.ADMIN);
  assertEquals(401,call(null,"/notifications",HttpMethod.GET,null).getStatusCode().value());
  var day=LocalDate.now(settings.zone()).plusDays(4).atTime(9,0);
  var id=data(call(org.token(),"/meetings",HttpMethod.POST,meeting(day,60,List.of(guest.id())))).path("meeting").path("id").asText();
  assertEquals(1,unread(guest));assertEquals(0,unread(org));
  var list=data(call(guest.token(),"/notifications?filter=MEETING",HttpMethod.GET,null));
  var n=list.path("items").get(0);assertEquals("MEETING_INVITED",n.path("kind").asText());assertEquals("/time/meetings",n.path("link").asText());
  assertEquals(0,data(call(guest.token(),"/notifications?filter=ATTENDANCE",HttpMethod.GET,null)).path("items").size());
  // another user can neither read nor delete it
  assertEquals(0,data(call(outsider.token(),"/notifications",HttpMethod.GET,null)).path("items").size());
  assertEquals(404,call(outsider.token(),"/notifications/"+n.path("id").asText()+"/read",HttpMethod.POST,null).getStatusCode().value());
  assertEquals(404,call(outsider.token(),"/notifications/"+n.path("id").asText(),HttpMethod.DELETE,null).getStatusCode().value());
  assertTrue(data(call(guest.token(),"/notifications/"+n.path("id").asText()+"/read",HttpMethod.POST,null)).path("read").asBoolean());
  assertEquals(0,unread(guest));
  // responses notify the organizer
  data(call(guest.token(),"/meetings/"+id+"/response",HttpMethod.POST,Map.of("response","ACCEPTED")));assertEquals(1,unread(org));
  // preferences suppress meeting updates
  data(call(guest.token(),"/notifications/preferences",HttpMethod.PUT,Map.of("meetings",false,"attendance",true,"reminders",true,"system",false)));
  assertFalse(data(call(guest.token(),"/notifications/preferences",HttpMethod.GET,null)).path("meetings").asBoolean());
  data(call(org.token(),"/meetings/"+id,HttpMethod.PUT,meeting(day.plusHours(2),60,List.of(guest.id()))));assertEquals(0,unread(guest));
  // announcements: admin only; critical ignores preferences, ordinary respects them
  assertEquals(403,call(org.token(),"/notifications/announcements",HttpMethod.POST,Map.of("title","x","body","y","critical",false)).getStatusCode().value());
  data(call(admin.token(),"/notifications/announcements",HttpMethod.POST,Map.of("title","Maintenance","body","Tonight","critical",false)));assertEquals(0,unread(guest));
  data(call(admin.token(),"/notifications/announcements",HttpMethod.POST,Map.of("title","Security notice","body","Reset passwords","critical",true)));assertEquals(1,unread(guest));
  var sys=data(call(guest.token(),"/notifications?filter=SYSTEM",HttpMethod.GET,null)).path("items").get(0);assertTrue(sys.path("critical").asBoolean());
  // cancellation notifies participants with meeting preference on; mark-all and delete
  data(call(org.token(),"/meetings/"+id+"/cancel",HttpMethod.POST,Map.of()));
  data(call(org.token(),"/notifications/read-all",HttpMethod.POST,null));assertEquals(0,unread(org));
  data(call(guest.token(),"/notifications/"+sys.path("id").asText(),HttpMethod.DELETE,null));
  assertEquals(0,data(call(guest.token(),"/notifications?filter=SYSTEM",HttpMethod.GET,null)).path("items").size());
 }
 @Test void remindersAreSentOncePerPerson(){
  var org=account(Role.EMPLOYEE);var guest=account(Role.EMPLOYEE);var declined=account(Role.EMPLOYEE);
  var start=LocalDateTime.now(settings.zone()).plusMinutes(8);
  if(start.toLocalDate().isAfter(LocalDate.now(settings.zone()))||start.getHour()==23)return; // window would cross midnight
  var id=data(call(org.token(),"/meetings",HttpMethod.POST,meeting(start,30,List.of(guest.id(),declined.id())))).path("meeting").path("id").asText();
  data(call(declined.token(),"/meetings/"+id+"/response",HttpMethod.POST,Map.of("response","DECLINED")));
  data(call(org.token(),"/notifications/read-all",HttpMethod.POST,null));data(call(guest.token(),"/notifications/read-all",HttpMethod.POST,null));data(call(declined.token(),"/notifications/read-all",HttpMethod.POST,null));
  reminders.run();reminders.run();
  assertEquals(1,unread(org));assertEquals(1,unread(guest));assertEquals(0,unread(declined));
  assertEquals("MEETING_REMINDER",data(call(guest.token(),"/notifications?filter=UNREAD",HttpMethod.GET,null)).path("items").get(0).path("kind").asText());
 }
}
