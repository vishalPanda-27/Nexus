package com.vishal.nexus.availability;
import com.vishal.nexus.attendance.*;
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
class AvailabilityIntegrationTest {
 @Autowired TestRestTemplate http;@Autowired UserRepository users;@Autowired JwtService jwt;
 @Autowired AvailabilityRepository entries;@Autowired AttendanceRepository attendance;@Autowired CorrectionRepository corrections;@Autowired AttendanceSettings settings;
 record Account(String id,String token){}
 Account account(Role role){var u=new User();u.setId(UUID.randomUUID().toString());u.setEmail(u.getId()+"@example.test");u.setDisplayName("Availability test");u.setEnabled(true);u.setVerified(true);u.setPasswordHash("unused");u.setCreatedAt(Instant.now());var r=new UserRole();r.setId(UUID.randomUUID().toString());r.setUser(u);r.setRole(role);u.getRoles().add(r);users.saveAndFlush(u);return new Account(u.getId(),jwt.issue(u.getId(),List.of(role)));}
 ResponseEntity<JsonNode> call(String token,String path,HttpMethod method,Object body){var h=new HttpHeaders();if(token!=null)h.setBearerAuth(token);h.setContentType(MediaType.APPLICATION_JSON);return http.exchange("/api/v1"+path,method,new HttpEntity<>(body,h),JsonNode.class);}
 JsonNode data(ResponseEntity<JsonNode> response){assertEquals(200,response.getStatusCode().value());assertNotNull(response.getBody());return response.getBody().path("data");}
 @Test void realOwnershipAvailabilityCorrectionsAndConcurrency() throws Exception {
  var employee=account(Role.EMPLOYEE);var other=account(Role.EMPLOYEE);var admin=account(Role.ADMIN);var manager=account(Role.MANAGER);
  var today=Instant.now().atZone(settings.zone()).toLocalDate();var tomorrow=today.plusDays(1);
  var input=Map.of("date",tomorrow.toString(),"startTime","09:00","endTime","17:00","status","AVAILABLE","remarks","Integration","userId",other.id());
  assertEquals(401,call(null,"/availability/me",HttpMethod.POST,input).getStatusCode().value());
  assertEquals(401,call("invalid","/availability/me",HttpMethod.POST,input).getStatusCode().value());
  String id=data(call(employee.token(),"/availability/me",HttpMethod.POST,input)).path("id").asText();
  assertEquals(employee.id(),entries.findById(id).orElseThrow().getUserId());
  assertEquals(404,call(other.token(),"/availability/me/"+id,HttpMethod.PUT,input).getStatusCode().value());
  assertEquals(409,call(employee.token(),"/availability/me",HttpMethod.POST,input).getStatusCode().value());
  assertEquals(1,data(call(employee.token(),"/availability/me?from="+today+"&to="+tomorrow,HttpMethod.GET,null)).path("entries").size());
  assertEquals(0,data(call(other.token(),"/availability/me?from="+today+"&to="+tomorrow,HttpMethod.GET,null)).path("entries").size());
  var changed=Map.of("date",tomorrow.toString(),"startTime","10:00","endTime","18:00","status","REMOTE","remarks","");data(call(employee.token(),"/availability/me/"+id,HttpMethod.PUT,changed));
  assertEquals(LocalTime.of(10,0),entries.findById(id).orElseThrow().getStartTime());
  var yesterday=today.minusDays(1);var start=yesterday.atTime(9,0).atZone(settings.zone()).toInstant();var end=yesterday.atTime(17,0).atZone(settings.zone()).toInstant();
  var s=new AttendanceSession();s.setId(UUID.randomUUID().toString());s.setUserId(employee.id());s.setWorkDate(yesterday);s.setZoneId(settings.zone().getId());s.setTargetSeconds(settings.targetSeconds());s.setCheckIn(start);s.setCheckOut(end);attendance.saveAndFlush(s);
  var proposal=Map.of("checkIn",start.minusSeconds(3600).toString(),"checkOut",end.toString(),"reason","Correct check-in","userId",other.id());
  String correction=data(call(employee.token(),"/attendance/corrections",HttpMethod.POST,proposal)).path("id").asText();
  assertEquals(employee.id(),corrections.findById(correction).orElseThrow().getUserId());
  assertEquals(start,attendance.findById(s.getId()).orElseThrow().getCheckIn());
  assertEquals(409,call(employee.token(),"/attendance/corrections",HttpMethod.POST,proposal).getStatusCode().value());
  assertEquals(403,call(manager.token(),"/attendance/corrections/pending",HttpMethod.GET,null).getStatusCode().value());
  assertEquals(403,call(employee.token(),"/attendance/corrections/"+correction+"/review",HttpMethod.POST,Map.of("status","APPROVED","note","Reviewed")).getStatusCode().value());
  try(var executor=Executors.newFixedThreadPool(2)){var gate=new CountDownLatch(1);Callable<Integer> action=()->{gate.await();return call(admin.token(),"/attendance/corrections/"+correction+"/review",HttpMethod.POST,Map.of("status","APPROVED","note","Verified" )).getStatusCode().value();};var a=executor.submit(action);var b=executor.submit(action);gate.countDown();var codes=new ArrayList<>(List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS)));Collections.sort(codes);assertEquals(List.of(200,409),codes);}
  assertEquals(start.minusSeconds(3600),attendance.findById(s.getId()).orElseThrow().getCheckIn());
  assertEquals(admin.id(),corrections.findById(correction).orElseThrow().getReviewerId());
  assertEquals(9*3600,data(call(employee.token(),"/attendance/me/history",HttpMethod.GET,null)).path("content").get(0).path("workedSeconds").asLong());
 }
 @Test void selfReviewForbiddenAndRejectionPreservesAttendance() {
  var owner=account(Role.ADMIN);var reviewer=account(Role.ADMIN);var day=Instant.now().atZone(settings.zone()).toLocalDate().minusDays(1);
  var start=day.atTime(9,0).atZone(settings.zone()).toInstant();var end=day.atTime(17,0).atZone(settings.zone()).toInstant();
  var s=new AttendanceSession();s.setId(UUID.randomUUID().toString());s.setUserId(owner.id());s.setWorkDate(day);s.setZoneId(settings.zone().getId());s.setTargetSeconds(settings.targetSeconds());s.setCheckIn(start);s.setCheckOut(end);attendance.saveAndFlush(s);
  String id=data(call(owner.token(),"/attendance/corrections",HttpMethod.POST,Map.of("checkIn",start.minusSeconds(3600).toString(),"checkOut",end.toString(),"reason","Review test"))).path("id").asText();
  var decision=Map.of("status","REJECTED","note","Original record is accurate");
  assertEquals(403,call(owner.token(),"/attendance/corrections/"+id+"/review",HttpMethod.POST,decision).getStatusCode().value());
  data(call(reviewer.token(),"/attendance/corrections/"+id+"/review",HttpMethod.POST,decision));
  assertEquals(start,attendance.findById(s.getId()).orElseThrow().getCheckIn());
  assertEquals("REJECTED",corrections.findById(id).orElseThrow().getStatus());
 }
}
