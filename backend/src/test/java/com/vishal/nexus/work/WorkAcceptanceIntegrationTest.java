package com.vishal.nexus.work;

import com.fasterxml.jackson.databind.JsonNode;
import com.vishal.nexus.security.*;
import com.vishal.nexus.user.*;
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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "NEXUS_AVAILABILITY_INTEGRATION", matches = "true")
class WorkAcceptanceIntegrationTest {
    @Autowired TestRestTemplate http;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    record Account(String id, String token) {}
    record Fixture(Account manager, Account employee, String project, String first, String second) {}

    Account account(Role role) {
        var u = new User();
        u.setId(UUID.randomUUID().toString());
        u.setEmail(u.getId() + "@example.test");
        u.setDisplayName("Acceptance " + role);
        u.setEnabled(true); u.setVerified(true); u.setPasswordHash("unused");
        u.setCreatedAt(Instant.now());
        var r = new UserRole(); r.setId(UUID.randomUUID().toString()); r.setUser(u); r.setRole(role);
        u.getRoles().add(r); users.saveAndFlush(u);
        return new Account(u.getId(), jwt.issue(u.getId(), List.of(role)));
    }
    ResponseEntity<JsonNode> call(Account a, String path, HttpMethod method, Object body) {
        var headers = new HttpHeaders(); headers.setBearerAuth(a.token());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return http.exchange("/api/v1/work" + path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }
    JsonNode data(Account a, String path, HttpMethod method, Object body) {
        var response = call(a, path, method, body);
        assertEquals(200, response.getStatusCode().value(), String.valueOf(response.getBody()));
        return response.getBody().path("data");
    }
    Fixture fixture() {
        var manager = account(Role.MANAGER); var employee = account(Role.EMPLOYEE);
        var d = data(manager, "/projects", HttpMethod.POST, Map.of("title", "Acceptance", "stages",
            List.of(Map.of("name", "Design"), Map.of("name", "Build"))));
        return new Fixture(manager, employee, d.path("project").path("id").asText(),
            d.path("stages").get(0).path("id").asText(), d.path("stages").get(1).path("id").asText());
    }
    String task(Fixture f, String stage, Account assignee, String title) {
        var d = data(f.manager(), "/projects/" + f.project() + "/tasks", HttpMethod.POST,
            Map.of("stageId", stage, "title", title, "assigneeIds", List.of(assignee.id())));
        for (var s : d.path("stages")) for (var t : s.path("tasks"))
            if (title.equals(t.path("title").asText())) return t.path("id").asText();
        throw new AssertionError("Task missing");
    }
    void submit(Account a, String task) {
        data(a, "/tasks/" + task + "/submit", HttpMethod.POST, Map.of("notes", "Ready"));
    }
    JsonNode approve(Fixture f, String task, int rating) {
        return data(f.manager(), "/tasks/" + task + "/review", HttpMethod.POST,
            Map.of("rating", rating, "decision", "APPROVED"));
    }
    List<Integer> simultaneous(Callable<Integer> first, Callable<Integer> second) throws Exception {
        var ready = new CountDownLatch(2); var start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(() -> { ready.countDown(); assertTrue(start.await(10, TimeUnit.SECONDS)); return first.call(); });
            var b = pool.submit(() -> { ready.countDown(); assertTrue(start.await(10, TimeUnit.SECONDS)); return second.call(); });
            assertTrue(ready.await(10, TimeUnit.SECONDS)); start.countDown();
            var codes = new ArrayList<>(List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS)));
            Collections.sort(codes); return codes;
        } finally { pool.shutdownNow(); }
    }
    @Test void everyTaskMustBeApprovedBeforeUnlock() {
        var f = fixture(); var a = task(f, f.first(), f.employee(), "A"); var b = task(f, f.first(), f.employee(), "B");
        var next = task(f, f.second(), f.employee(), "Next");
        submit(f.employee(), a); submit(f.employee(), b);
        var d = approve(f, a, 1);
        assertEquals("LOCKED", d.path("stages").get(1).path("status").asText());
        assertEquals(409, call(f.employee(), "/tasks/" + next + "/start", HttpMethod.POST, null).getStatusCode().value());
        d = approve(f, b, 5);
        assertEquals("COMPLETED", d.path("stages").get(0).path("status").asText());
        assertEquals("ACTIVE", d.path("stages").get(1).path("status").asText());
        assertEquals(3.0, d.path("stages").get(0).path("averageRating").asDouble());
    }
    @Test void ratingsOneThroughFiveAreAcceptedAndOutOfRangeIsRejected() {
        var f = fixture();
        for (int rating = 1; rating <= 5; rating++) {
            var t = task(f, f.first(), f.employee(), "Rating " + rating);
            // Keep the stage open until all five review cases have been created.
        }
        var d = data(f.manager(), "/projects/" + f.project(), HttpMethod.GET, null);
        int rating = 1;
        for (var t : d.path("stages").get(0).path("tasks")) {
            var id = t.path("id").asText(); submit(f.employee(), id);
            for (int invalid : List.of(0, 6)) assertEquals(400,
                call(f.manager(), "/tasks/" + id + "/review", HttpMethod.POST,
                    Map.of("rating", invalid, "decision", "APPROVED")).getStatusCode().value());
            var reviewed = approve(f, id, rating);
            for (var item : reviewed.path("stages").get(0).path("tasks")) if (id.equals(item.path("id").asText()))
                assertEquals(rating, item.path("latestReview").path("rating").asInt());
            rating++;
        }
    }
    @Test void managersCannotReviewTheirOwnSubmission() {
        var f = fixture(); var t = task(f, f.first(), f.manager(), "Self"); submit(f.manager(), t);
        assertEquals(403, call(f.manager(), "/tasks/" + t + "/review", HttpMethod.POST,
            Map.of("rating", 5, "decision", "APPROVED")).getStatusCode().value());
        var d = data(f.manager(), "/projects/" + f.project(), HttpMethod.GET, null);
        assertEquals("SUBMITTED", d.path("stages").get(0).path("tasks").get(0).path("status").asText());
        assertFalse(d.path("stages").get(0).path("tasks").get(0).path("canReview").asBoolean());
    }
    @Test void simultaneousSubmissionsOnlyPersistOnce() throws Exception {
        var f = fixture(); var t = task(f, f.first(), f.employee(), "Duplicate submit");
        Callable<Integer> action = () -> call(f.employee(), "/tasks/" + t + "/submit", HttpMethod.POST,
            Map.of("notes", "Ready")).getStatusCode().value();
        assertEquals(List.of(200, 409), simultaneous(action, action));
    }
    @Test void simultaneousReviewsOnlyPersistOnce() throws Exception {
        var f = fixture(); var t = task(f, f.first(), f.employee(), "Duplicate review"); submit(f.employee(), t);
        Callable<Integer> action = () -> call(f.manager(), "/tasks/" + t + "/review", HttpMethod.POST,
            Map.of("rating", 5, "decision", "APPROVED")).getStatusCode().value();
        assertEquals(List.of(200, 409), simultaneous(action, action));
        var d = data(f.manager(), "/projects/" + f.project(), HttpMethod.GET, null);
        assertEquals(1, d.path("stages").get(0).path("tasks").get(0).path("reviews").size());
    }
    @Test void simultaneousApprovalsUnlockOnlyAfterBothTasksComplete() throws Exception {
        var f = fixture(); var a = task(f, f.first(), f.employee(), "Concurrent A"); var b = task(f, f.first(), f.employee(), "Concurrent B");
        submit(f.employee(), a); submit(f.employee(), b);
        assertEquals(List.of(200, 200), simultaneous(
            () -> call(f.manager(), "/tasks/" + a + "/review", HttpMethod.POST, Map.of("rating", 4, "decision", "APPROVED")).getStatusCode().value(),
            () -> call(f.manager(), "/tasks/" + b + "/review", HttpMethod.POST, Map.of("rating", 5, "decision", "APPROVED")).getStatusCode().value()));
        var d = data(f.manager(), "/projects/" + f.project(), HttpMethod.GET, null);
        assertEquals("COMPLETED", d.path("stages").get(0).path("status").asText());
        assertEquals("ACTIVE", d.path("stages").get(1).path("status").asText());
    }
}