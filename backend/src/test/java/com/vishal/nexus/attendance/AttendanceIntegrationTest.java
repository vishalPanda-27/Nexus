package com.vishal.nexus.attendance;

import com.vishal.nexus.security.*;
import com.vishal.nexus.user.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import static org.junit.jupiter.api.Assertions.*;

/** Opt-in real MySQL test: configure the normal NEXUS environment against an isolated database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "NEXUS_ATTENDANCE_INTEGRATION", matches = "true")
class AttendanceIntegrationTest {
    @Autowired TestRestTemplate http;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @Autowired AttendanceRepository attendance;
    String createUser(Role role) {
        String id = UUID.randomUUID().toString();
        var user = new User(); user.setId(id); user.setEmail(id+"@example.test"); user.setDisplayName("Attendance integration");
        user.setEnabled(true); user.setVerified(true); user.setPasswordHash("unused-no-login"); user.setCreatedAt(Instant.now());
        var record = new UserRole(); record.setId(UUID.randomUUID().toString()); record.setUser(user); record.setRole(role);
        user.getRoles().add(record); users.saveAndFlush(user);
        return jwt.issue(id,List.of(role));
    }
    ResponseEntity<JsonNode> request(String token, String path, HttpMethod method) {
        var headers = new HttpHeaders(); headers.setBearerAuth(token); headers.setContentType(MediaType.APPLICATION_JSON);
        return http.exchange("/api/v1"+path,method,new HttpEntity<>("{}",headers),JsonNode.class);
    }
    void expect(String token, String path, HttpMethod method, int status) { assertEquals(status, request(token,path,method).getStatusCode().value()); }
    void race(String token, String path) throws Exception {
        try (var executor = Executors.newFixedThreadPool(2)) {
            var gate = new CountDownLatch(1);
            Callable<Integer> write = () -> { gate.await(); return request(token,path,HttpMethod.POST).getStatusCode().value(); };
            var a=executor.submit(write); var b=executor.submit(write); gate.countDown();
            var codes = new ArrayList<>(List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS))); Collections.sort(codes);
            assertEquals(List.of(200,409),codes);
        }
    }
    @Test void realMySqlTransitionsConcurrencyOwnershipAndReadback() throws Exception {
        String employee=createUser(Role.EMPLOYEE), other=createUser(Role.EMPLOYEE), manager=createUser(Role.MANAGER), admin=createUser(Role.ADMIN);
        expect(employee,"/attendance/me/check-out",HttpMethod.POST,409);
        race(employee,"/attendance/me/check-in");
        race(employee,"/attendance/me/breaks/start");
        expect(employee,"/attendance/me/check-out",HttpMethod.POST,409);
        race(employee,"/attendance/me/breaks/end");
        race(employee,"/attendance/me/check-out");
        expect(employee,"/attendance/me/check-in",HttpMethod.POST,409);
        JsonNode history=request(employee,"/attendance/me/history",HttpMethod.GET).getBody(); assertNotNull(history);
        assertEquals(1,history.path("data").path("totalElements").asInt());
        JsonNode record=history.path("data").path("content").get(0);
        assertEquals("COMPLETED",record.path("status").asText()); assertEquals(1,record.path("breaks").size());
        long elapsed=java.time.Duration.between(Instant.parse(record.path("checkIn").asText()),Instant.parse(record.path("checkOut").asText())).getSeconds();
        assertEquals(elapsed-record.path("breakSeconds").asLong(),record.path("workedSeconds").asLong());
        JsonNode privateHistory=request(other,"/attendance/me/history",HttpMethod.GET).getBody(); assertNotNull(privateHistory);
        assertEquals(0,privateHistory.path("data").path("totalElements").asInt());
        expect(employee,"/attendance/organization",HttpMethod.GET,403); expect(manager,"/attendance/organization",HttpMethod.GET,403);
        expect(admin,"/attendance/organization",HttpMethod.GET,200);
        expect(employee,"/attendance/me/history?size=101",HttpMethod.GET,400);
        expect(employee,"/attendance/me/history?from=2026-11-15&to=2026-11-14",HttpMethod.GET,400);
        assertTrue(attendance.findById(record.path("id").asText()).isPresent());
    }
}