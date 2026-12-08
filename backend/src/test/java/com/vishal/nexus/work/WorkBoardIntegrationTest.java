package com.vishal.nexus.work;

import com.fasterxml.jackson.databind.JsonNode;
import com.vishal.nexus.security.*;
import com.vishal.nexus.user.*;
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
class WorkBoardIntegrationTest {
 @Autowired TestRestTemplate http; @Autowired UserRepository users; @Autowired JwtService jwt;
 record Account(String id,String token){}
 Account account(Role role){var u=new User();u.setId(UUID.randomUUID().toString());u.setEmail(u.getId()+"@example.test");u.setDisplayName("Board "+role);u.setEnabled(true);u.setVerified(true);u.setPasswordHash("unused");u.setCreatedAt(Instant.now());var r=new UserRole();r.setId(UUID.randomUUID().toString());r.setUser(u);r.setRole(role);u.getRoles().add(r);users.saveAndFlush(u);return new Account(u.getId(),jwt.issue(u.getId(),List.of(role)));}
 ResponseEntity<JsonNode> call(Account a,String path,HttpMethod method,Object body){var h=new HttpHeaders();if(a!=null)h.setBearerAuth(a.token());h.setContentType(MediaType.APPLICATION_JSON);return http.exchange("/api/v1"+path,method,new HttpEntity<>(body,h),JsonNode.class);}
 JsonNode data(Account a,String path,HttpMethod method,Object body){var r=call(a,path,method,body);assertEquals(200,r.getStatusCode().value(),String.valueOf(r.getBody()));return r.getBody().path("data");}
 JsonNode get(Account a,String path){return data(a,path,HttpMethod.GET,null);}
 List<String> kinds(Account a){var out=new ArrayList<String>();get(a,"/notifications?filter=WORK").path("items").forEach(n->out.add(n.path("kind").asText()));return out;}
 String[] project(Account manager,Account employee,Account colleague){var d=data(manager,"/work/projects",HttpMethod.POST,Map.of("title","Scoped launch","stages",List.of(Map.of("name","Design"),Map.of("name","Build"))));
  String p=d.path("project").path("id").asText(),s=d.path("stages").get(0).path("id").asText();
  d=data(manager,"/work/projects/"+p+"/tasks",HttpMethod.POST,Map.of("stageId",s,"title","Draft","assigneeIds",List.of(employee.id())));
  String t=d.path("stages").get(0).path("tasks").get(0).path("id").asText();
  data(manager,"/work/projects/"+p+"/tasks",HttpMethod.POST,Map.of("stageId",d.path("stages").get(1).path("id").asText(),"title","Build","assigneeIds",List.of(colleague.id())));return new String[]{p,t};}
 @Test void boardScopeUsesOwnershipNotManagerRole(){var mgr=account(Role.MANAGER);var emp=account(Role.EMPLOYEE);var colleague=account(Role.EMPLOYEE);var outsider=account(Role.MANAGER);var admin=account(Role.ADMIN);var ids=project(mgr,emp,colleague);
  assertEquals(401,call(null,"/work/tasks",HttpMethod.GET,null).getStatusCode().value());
  assertEquals(2,get(mgr,"/work/tasks").size());assertTrue(get(mgr,"/work/tasks").get(0).path("canManage").asBoolean());
  assertEquals(1,get(emp,"/work/tasks").size());assertEquals(ids[1],get(emp,"/work/tasks").get(0).path("task").path("id").asText());assertFalse(get(emp,"/work/tasks").get(0).path("canManage").asBoolean());
  assertEquals(0,get(outsider,"/work/tasks").size());boolean found=false;for(var item:get(admin,"/work/tasks"))if(item.path("projectId").asText().equals(ids[0])){assertTrue(item.path("canManage").asBoolean());found=true;}assertTrue(found);}
 @Test void workEventsTrackSubmissionReviewAndUnlockWithoutDuplicates(){var mgr=account(Role.MANAGER);var emp=account(Role.EMPLOYEE);var colleague=account(Role.EMPLOYEE);var ids=project(mgr,emp,colleague);String t=ids[1];
  assertEquals(List.of("WORK_ASSIGNED"),kinds(emp));assertEquals(List.of(),kinds(mgr));
  data(emp,"/work/tasks/"+t+"/submit",HttpMethod.POST,Map.of("notes","Ready"));assertEquals(List.of("WORK_SUBMITTED"),kinds(mgr));
  assertEquals(409,call(emp,"/work/tasks/"+t+"/submit",HttpMethod.POST,Map.of("notes","Duplicate")).getStatusCode().value());assertEquals(1,kinds(mgr).size());
  data(mgr,"/work/tasks/"+t+"/review",HttpMethod.POST,Map.of("rating",2,"decision","REVISION","feedback","Improve"));assertTrue(kinds(emp).contains("WORK_REVISION"));assertFalse(kinds(emp).contains("WORK_STAGE_UNLOCKED"));
  data(emp,"/work/tasks/"+t+"/submit",HttpMethod.POST,Map.of("notes","Revised"));
  data(mgr,"/work/tasks/"+t+"/review",HttpMethod.POST,Map.of("rating",5,"decision","APPROVED"));assertTrue(kinds(emp).containsAll(List.of("WORK_APPROVED","WORK_STAGE_UNLOCKED")));assertTrue(kinds(colleague).contains("WORK_STAGE_UNLOCKED"));
  var board=get(colleague,"/work/tasks");String next=board.get(0).path("task").path("id").asText();data(colleague,"/work/tasks/"+next+"/submit",HttpMethod.POST,Map.of("notes","Built"));data(mgr,"/work/tasks/"+next+"/review",HttpMethod.POST,Map.of("rating",4,"decision","APPROVED"));assertTrue(kinds(emp).contains("WORK_PROJECT_COMPLETED"));}
 @Test void workPreferencePersistsAndOlderClientsDoNotResetIt(){var mgr=account(Role.MANAGER);var emp=account(Role.EMPLOYEE);var colleague=account(Role.EMPLOYEE);
  assertTrue(get(emp,"/notifications/preferences").path("work").asBoolean());
  data(emp,"/notifications/preferences",HttpMethod.PUT,Map.of("meetings",true,"attendance",true,"reminders",true,"system",true,"work",false));
  data(emp,"/notifications/preferences",HttpMethod.PUT,Map.of("meetings",false,"attendance",true,"reminders",true,"system",true));assertFalse(get(emp,"/notifications/preferences").path("work").asBoolean());
  project(mgr,emp,colleague);assertEquals(List.of(),kinds(emp));assertEquals(List.of("WORK_ASSIGNED"),kinds(colleague));}
 @Test void reassignmentOnlyNotifiesChangedRecipients(){var mgr=account(Role.MANAGER);var emp=account(Role.EMPLOYEE);var colleague=account(Role.EMPLOYEE);var ids=project(mgr,emp,colleague);
  data(mgr,"/work/tasks/"+ids[1]+"/assignees",HttpMethod.PUT,Map.of("assigneeIds",List.of(emp.id())));assertEquals(1,kinds(emp).size());
  data(mgr,"/work/tasks/"+ids[1]+"/assignees",HttpMethod.PUT,Map.of("assigneeIds",List.of(colleague.id())));assertTrue(kinds(emp).contains("WORK_UNASSIGNED"));assertEquals(2,kinds(colleague).stream().filter("WORK_ASSIGNED"::equals).count());assertEquals(0,get(emp,"/work/tasks").size());}
}