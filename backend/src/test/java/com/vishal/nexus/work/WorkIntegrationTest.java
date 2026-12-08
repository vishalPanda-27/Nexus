package com.vishal.nexus.work;
import com.vishal.nexus.security.*;
import com.vishal.nexus.user.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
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
class WorkIntegrationTest {
 @Autowired TestRestTemplate http;@Autowired UserRepository users;@Autowired JwtService jwt;
 record Account(String id,String token){}
 Account account(Role role){var u=new User();u.setId(UUID.randomUUID().toString());u.setEmail(u.getId()+"@example.test");u.setDisplayName("Work "+role);u.setEnabled(true);u.setVerified(true);u.setPasswordHash("unused");u.setCreatedAt(Instant.now());var r=new UserRole();r.setId(UUID.randomUUID().toString());r.setUser(u);r.setRole(role);u.getRoles().add(r);users.saveAndFlush(u);return new Account(u.getId(),jwt.issue(u.getId(),List.of(role)));}
 ResponseEntity<JsonNode> call(String token,String path,HttpMethod m,Object body){var h=new HttpHeaders();if(token!=null)h.setBearerAuth(token);h.setContentType(MediaType.APPLICATION_JSON);return http.exchange("/api/v1/work"+path,m,new HttpEntity<>(body,h),JsonNode.class);}
 JsonNode data(ResponseEntity<JsonNode> r){assertEquals(200,r.getStatusCode().value(),String.valueOf(r.getBody()));return r.getBody().path("data");}
 int code(ResponseEntity<JsonNode> r){return r.getStatusCode().value();}
 @Test void stageGatingAssignmentSubmissionAndRating(){
  var mgr=account(Role.MANAGER);var emp=account(Role.EMPLOYEE);var other=account(Role.EMPLOYEE);
  assertEquals(403,code(call(emp.token(),"/projects",HttpMethod.POST,Map.of("title","X","stages",List.of(Map.of("name","A"))))));
  var p=data(call(mgr.token(),"/projects",HttpMethod.POST,Map.of("title","Launch","description","d","stages",List.of(Map.of("name","Design"),Map.of("name","Build")))));
  String pid=p.path("project").path("id").asText();var s1=p.path("stages").get(0).path("id").asText();var s2=p.path("stages").get(1).path("id").asText();
  assertEquals("ACTIVE",p.path("stages").get(0).path("status").asText());assertEquals("LOCKED",p.path("stages").get(1).path("status").asText());
  var d=data(call(mgr.token(),"/projects/"+pid+"/tasks",HttpMethod.POST,Map.of("stageId",s1,"title","Wireframes","assigneeIds",List.of(emp.id()))));
  String t1=d.path("stages").get(0).path("tasks").get(0).path("id").asText();
  d=data(call(mgr.token(),"/projects/"+pid+"/tasks",HttpMethod.POST,Map.of("stageId",s2,"title","Code","assigneeIds",List.of(emp.id()))));
  String t2=d.path("stages").get(1).path("tasks").get(0).path("id").asText();
  assertEquals(404,code(call(other.token(),"/projects/"+pid,HttpMethod.GET,null)));
  assertEquals(404,code(call(other.token(),"/tasks/"+t1+"/submit",HttpMethod.POST,Map.of("notes","x"))));
  assertEquals(409,code(call(emp.token(),"/tasks/"+t2+"/submit",HttpMethod.POST,Map.of("notes","early"))));
  assertEquals(409,code(call(mgr.token(),"/tasks/"+t1+"/review",HttpMethod.POST,Map.of("rating",5,"decision","APPROVED"))));
  assertEquals("SUBMITTED",data(call(emp.token(),"/tasks/"+t1+"/submit",HttpMethod.POST,Map.of("notes","done","link",""))).path("task").path("status").asText());
  assertEquals(400,code(call(mgr.token(),"/tasks/"+t1+"/review",HttpMethod.POST,Map.of("rating",6,"decision","APPROVED"))));
  assertEquals(400,code(call(mgr.token(),"/tasks/"+t1+"/review",HttpMethod.POST,Map.of("decision","APPROVED"))));
  assertEquals(403,code(call(emp.token(),"/tasks/"+t1+"/review",HttpMethod.POST,Map.of("rating",5,"decision","APPROVED"))));
  d=data(call(mgr.token(),"/tasks/"+t1+"/review",HttpMethod.POST,Map.of("rating",2,"decision","REVISION","feedback","Add mobile")));
  assertEquals("REVISION",d.path("stages").get(0).path("tasks").get(0).path("status").asText());assertEquals("LOCKED",d.path("stages").get(1).path("status").asText());
  data(call(emp.token(),"/tasks/"+t1+"/submit",HttpMethod.POST,Map.of("notes","v2")));
  d=data(call(mgr.token(),"/tasks/"+t1+"/review",HttpMethod.POST,Map.of("rating",4,"decision","APPROVED","feedback","Good")));
  assertEquals("COMPLETED",d.path("stages").get(0).path("status").asText());assertEquals("ACTIVE",d.path("stages").get(1).path("status").asText());
  assertEquals(4.0,d.path("stages").get(0).path("averageRating").asDouble());assertEquals(2,d.path("stages").get(0).path("tasks").get(0).path("reviews").size());
  data(call(emp.token(),"/tasks/"+t2+"/submit",HttpMethod.POST,Map.of("notes","shipped")));
  d=data(call(mgr.token(),"/tasks/"+t2+"/review",HttpMethod.POST,Map.of("rating",5,"decision","APPROVED")));
  assertEquals("COMPLETED",d.path("project").path("status").asText());
  assertEquals(2,data(call(emp.token(),"/my-tasks",HttpMethod.GET,null)).size());
 }
}
