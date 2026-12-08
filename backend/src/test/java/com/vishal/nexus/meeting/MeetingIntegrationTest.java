package com.vishal.nexus.meeting;
import com.vishal.nexus.attendance.AttendanceSettings;
import com.vishal.nexus.security.*;
import com.vishal.nexus.user.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named="NEXUS_AVAILABILITY_INTEGRATION",matches="true")
class MeetingIntegrationTest {
 @Autowired TestRestTemplate http;@Autowired UserRepository users;@Autowired JwtService jwt;@Autowired MeetingRepository meetings;@Autowired AttendanceSettings settings;
 record Account(String id,String token){}
 Account account(Role role){var u=new User();u.setId(UUID.randomUUID().toString());u.setEmail(u.getId()+"@example.test");u.setDisplayName("Meeting "+role+" "+u.getId().substring(0,4));u.setEnabled(true);u.setVerified(true);u.setPasswordHash("unused");u.setCreatedAt(Instant.now());var r=new UserRole();r.setId(UUID.randomUUID().toString());r.setUser(u);r.setRole(role);u.getRoles().add(r);users.saveAndFlush(u);return new Account(u.getId(),jwt.issue(u.getId(),List.of(role)));}
 ResponseEntity<JsonNode> call(String token,String path,HttpMethod method,Object body){var h=new HttpHeaders();if(token!=null)h.setBearerAuth(token);h.setContentType(MediaType.APPLICATION_JSON);return http.exchange("/api/v1"+path,method,new HttpEntity<>(body,h),JsonNode.class);}
 JsonNode data(ResponseEntity<JsonNode> r){assertEquals(200,r.getStatusCode().value(),String.valueOf(r.getBody()));return r.getBody().path("data");}
 Map<String,Object> input(LocalDate d,String s,String e,List<String> people){return Map.of("title","Planning","agenda","Private agenda","date",d.toString(),"startTime",s,"endTime",e,"type","IN_PERSON","location","Room 1","participantIds",people);}
 @Test void meetingsOwnershipInvitationsResponsesAndConflicts() throws Exception {
  var org=account(Role.EMPLOYEE);var guest=account(Role.EMPLOYEE);var outsider=account(Role.EMPLOYEE);var admin=account(Role.ADMIN);
  var day=Instant.now().atZone(settings.zone()).toLocalDate().plusDays(3);
  assertEquals(401,call(null,"/meetings/summary",HttpMethod.GET,null).getStatusCode().value());
  var created=data(call(org.token(),"/meetings",HttpMethod.POST,input(day,"10:00","11:00",List.of(guest.id()))));
  String id=created.path("meeting").path("id").asText();
  assertEquals(org.id(),meetings.findById(id).orElseThrow().getOrganizerId());
  assertEquals("PENDING",created.path("participants").get(0).path("response").asText());
  assertEquals(1,data(call(guest.token(),"/meetings/summary",HttpMethod.GET,null)).path("pendingInvitations").asInt());
  assertEquals(404,call(outsider.token(),"/meetings/"+id,HttpMethod.GET,null).getStatusCode().value());
  assertEquals(404,call(outsider.token(),"/meetings/"+id,HttpMethod.PUT,input(day,"12:00","13:00",List.of())).getStatusCode().value());
  assertEquals(403,call(guest.token(),"/meetings/"+id+"/cancel",HttpMethod.POST,Map.of()).getStatusCode().value());
  assertEquals(404,call(outsider.token(),"/meetings/"+id+"/response",HttpMethod.POST,Map.of("response","ACCEPTED")).getStatusCode().value());
  // conflict for the invited participant, even when another organizer schedules it
  var clash=call(outsider.token(),"/meetings",HttpMethod.POST,input(day,"10:30","11:30",List.of(guest.id())));
  assertEquals(409,clash.getStatusCode().value());assertEquals("MEETING_CONFLICT",clash.getBody().path("error").path("code").asText());
  assertEquals(1,data(call(outsider.token(),"/meetings/conflicts",HttpMethod.POST,input(day,"10:30","11:30",List.of(guest.id())))).path("conflicts").size());
  data(call(guest.token(),"/meetings/"+id+"/response",HttpMethod.POST,Map.of("response","DECLINED")));
  assertEquals(0,data(call(outsider.token(),"/meetings/conflicts",HttpMethod.POST,input(day,"10:30","11:30",List.of(guest.id())))).path("conflicts").size());
  data(call(guest.token(),"/meetings/"+id+"/response",HttpMethod.POST,Map.of("response","ACCEPTED")));
  // reschedule resets responses
  var moved=data(call(org.token(),"/meetings/"+id,HttpMethod.PUT,input(day,"14:00","15:00",List.of(guest.id()))));
  assertEquals("PENDING",moved.path("participants").get(0).path("response").asText());
  assertEquals("RESCHEDULED",moved.path("history").get(moved.path("history").size()-1).path("action").asText());
  // concurrent creation by two organizers for the same participant: exactly one succeeds
  var a=account(Role.EMPLOYEE);var b=account(Role.EMPLOYEE);var shared=account(Role.EMPLOYEE);var pool=Executors.newFixedThreadPool(2);
  var f1=pool.submit(()->call(a.token(),"/meetings",HttpMethod.POST,input(day,"16:00","17:00",List.of(shared.id()))).getStatusCode().value());
  var f2=pool.submit(()->call(b.token(),"/meetings",HttpMethod.POST,input(day,"16:30","17:30",List.of(shared.id()))).getStatusCode().value());
  var codes=new ArrayList<>(List.of(f1.get(),f2.get()));Collections.sort(codes);pool.shutdown();assertEquals(List.of(200,409),codes);
  // admin can manage, cancel closes responses
  assertEquals("CANCELLED",data(call(admin.token(),"/meetings/"+id+"/cancel",HttpMethod.POST,Map.of("reason","Moved"))).path("meeting").path("status").asText());
  assertEquals(409,call(guest.token(),"/meetings/"+id+"/response",HttpMethod.POST,Map.of("response","ACCEPTED")).getStatusCode().value());
  // directory never exposes secrets
  var dir=data(call(org.token(),"/meetings/participants?q=Meeting",HttpMethod.GET,null));assertTrue(dir.size()>0);assertTrue(dir.get(0).path("passwordHash").isMissingNode());
 }
}
