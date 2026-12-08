package com.vishal.nexus.administration;

import com.fasterxml.jackson.databind.JsonNode;
import com.vishal.nexus.auth.*;
import com.vishal.nexus.security.*;
import com.vishal.nexus.user.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "NEXUS_ADMIN_INTEGRATION", matches = "true")
class AdminIntegrationTest {
    @Autowired TestRestTemplate http;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @Autowired PasswordEncoder passwords;
    @Autowired AdminInvitationRepository invitations;
    @Autowired AdminAuditRepository audits;
    @MockitoBean AuthMailService mail;
    record Account(String id, String email, String token) {}
    Account account(Role role) {
        var user = new User(); user.setId(UUID.randomUUID().toString());
        user.setEmail(user.getId() + "@example.test"); user.setDisplayName("Admin acceptance " + role);
        user.setPasswordHash(passwords.encode("SecurePassword123")); user.setVerified(true); user.setEnabled(true);
        user.setCreatedAt(Instant.now()); var r = new UserRole(); r.setId(UUID.randomUUID().toString());
        r.setUser(user); r.setRole(role); user.getRoles().add(r); users.saveAndFlush(user);
        return new Account(user.getId(), user.getEmail(), jwt.issue(user.getId(), List.of(role)));
    }
    String email() { return UUID.randomUUID() + "@example.test"; }
    ResponseEntity<JsonNode> call(String token, String path, HttpMethod method, Object body) {
        var headers = new HttpHeaders(); headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setOrigin("http://localhost:8080"); if (token != null) headers.setBearerAuth(token);
        return http.exchange("/api/v1" + path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }
    JsonNode data(ResponseEntity<JsonNode> response) {
        assertEquals(200, response.getStatusCode().value(), String.valueOf(response.getBody()));
        assertNotNull(response.getBody()); return response.getBody().path("data");
    }
    JsonNode issue(Account admin, String email, int hours) {
        return data(call(admin.token(), "/admin/invitations", HttpMethod.POST, Map.of("email", email, "expiresInHours", hours)));
    }
    Map<String, Object> signup(String email, String code) {
        return Map.of("fullName", "Invited Manager", "email", email, "password", "SecurePassword123", "role", "MANAGER", "invitationCode", code, "termsAccepted", true);
    }
    @Test void adminOnlyEndpointsRejectAnonymousEmployeeAndManager() {
        var admin = account(Role.ADMIN);
        String id = issue(admin, email(), 24).path("invitation").path("id").asText();
        for (String token : Arrays.asList(null, account(Role.EMPLOYEE).token(), account(Role.MANAGER).token())) {
            int expected = token == null ? 401 : 403;
            assertEquals(expected, call(token, "/admin/invitations", HttpMethod.GET, null).getStatusCode().value());
            assertEquals(expected, call(token, "/admin/users", HttpMethod.GET, null).getStatusCode().value());
            assertEquals(expected, call(token, "/admin/invitations", HttpMethod.POST, Map.of("email", email(), "expiresInHours", 24)).getStatusCode().value());
            assertEquals(expected, call(token, "/admin/invitations/" + id + "/revoke", HttpMethod.POST, null).getStatusCode().value());
        }
        assertEquals(0, audits.countByInvitationIdAndAction(id, "INVITATION_REVOKED"));
    }
    @Test void rawCodeIsOnlyReturnedOnCreationAndAuditIsTransactional() {
        var admin = account(Role.ADMIN); String email = email(); var d = issue(admin, email.toUpperCase(Locale.ROOT), 24);
        String code = d.path("invitationCode").asText(), id = d.path("invitation").path("id").asText();
        assertEquals(43, code.length()); assertEquals(email, d.path("invitation").path("email").asText());
        assertEquals(AuthService.hash(code), invitations.findById(id).orElseThrow().getTokenHash());
        assertEquals(1, audits.countByInvitationIdAndAction(id, "INVITATION_CREATED"));
        var response = call(admin.token(), "/admin/invitations?search=" + email, HttpMethod.GET, null);
        var list = data(response); assertEquals(1, list.path("totalElements").asInt());
        assertFalse(response.getBody().toString().contains(code));
        assertFalse(response.getBody().toString().contains("tokenHash"));
        assertFalse(list.path("items").get(0).has("invitationCode"));
        assertEquals("no-store", response.getHeaders().getFirst("Cache-Control"));
    }
    @Test void expiryAllowsExactly24Hours3DaysOr7Days() {
        var admin = account(Role.ADMIN);
        for (int hours : List.of(24, 72, 168)) {
            var i = issue(admin, email(), hours).path("invitation");
            assertEquals(hours * 3600L, Duration.between(Instant.parse(i.path("createdAt").asText()), Instant.parse(i.path("expiresAt").asText())).getSeconds());
        }
        for (int hours : List.of(0, 23, 25, 48, 169))
            assertEquals(400, call(admin.token(), "/admin/invitations", HttpMethod.POST, Map.of("email", email(), "expiresInHours", hours)).getStatusCode().value());
    }
    @Test void invalidEmailAndExistingAccountAreRejected() {
        var admin = account(Role.ADMIN);
        assertEquals(400, call(admin.token(), "/admin/invitations", HttpMethod.POST, Map.of("email", "not-an-email", "expiresInHours", 24)).getStatusCode().value());
        assertEquals(409, call(admin.token(), "/admin/invitations", HttpMethod.POST, Map.of("email", admin.email(), "expiresInHours", 24)).getStatusCode().value());
    }
    @Test void revocationIsIdempotentAuditedAndBlocksSignup() {
        var admin = account(Role.ADMIN); String email = email(); var i = issue(admin, email, 24);
        String id = i.path("invitation").path("id").asText();
        for (int n = 0; n < 2; n++)
            assertEquals("REVOKED", data(call(admin.token(), "/admin/invitations/" + id + "/revoke", HttpMethod.POST, null)).path("status").asText());
        assertEquals(1, audits.countByInvitationIdAndAction(id, "INVITATION_REVOKED"));
        assertNotNull(invitations.findById(id).orElseThrow().getRevokedAt());
        assertEquals(403, call(null, "/auth/register", HttpMethod.POST, signup(email, i.path("invitationCode").asText())).getStatusCode().value());
        assertTrue(users.findByEmail(email).isEmpty());
    }
    @Test void genuineAdminLoginInvitationSignupVerificationAndManagerLogin() {
        var fixture = account(Role.ADMIN);
        var login = data(call(null, "/auth/login", HttpMethod.POST, Map.of("email", fixture.email(), "password", "SecurePassword123")));
        var admin = new Account(fixture.id(), fixture.email(), login.path("accessToken").asText());
        String email = email(); var issued = issue(admin, email, 72); String id = issued.path("invitation").path("id").asText();
        data(call(null, "/auth/register", HttpMethod.POST, signup(email, issued.path("invitationCode").asText())));
        assertFalse(users.findByEmail(email).orElseThrow().isVerified());
        var cap = ArgumentCaptor.forClass(String.class); verify(mail).verification(eq(email), cap.capture());
        data(call(null, "/auth/verify", HttpMethod.POST, Map.of("token", cap.getValue())));
        var response = call(null, "/auth/login", HttpMethod.POST, Map.of("email", email, "password", "SecurePassword123"));
        var manager = data(response); assertEquals("MANAGER", manager.path("user").path("roles").get(0).asText());
        assertTrue(response.getHeaders().getFirst("Set-Cookie").contains("HttpOnly"));
        assertEquals(200, call(manager.path("accessToken").asText(), "/work/projects", HttpMethod.GET, null).getStatusCode().value());
        assertEquals(403, call(manager.path("accessToken").asText(), "/admin/users", HttpMethod.GET, null).getStatusCode().value());
        assertNotNull(invitations.findById(id).orElseThrow().getConsumedAt());
        assertEquals(409, call(admin.token(), "/admin/invitations/" + id + "/revoke", HttpMethod.POST, null).getStatusCode().value());
        assertEquals(409, call(null, "/auth/register", HttpMethod.POST, signup(email, issued.path("invitationCode").asText())).getStatusCode().value());
    }
    @Test void expiredInvitationIsListedAndCannotBeUsedOrRevoked() {
        var admin = account(Role.ADMIN); String email = email(); var d = issue(admin, email, 24);
        String id = d.path("invitation").path("id").asText(); var i = invitations.findById(id).orElseThrow();
        i.setExpiresAt(Instant.now().minusSeconds(1)); invitations.saveAndFlush(i);
        assertEquals(1, data(call(admin.token(), "/admin/invitations?search=" + email + "&status=EXPIRED", HttpMethod.GET, null)).path("totalElements").asInt());
        assertEquals(403, call(null, "/auth/register", HttpMethod.POST, signup(email, d.path("invitationCode").asText())).getStatusCode().value());
        assertEquals(409, call(admin.token(), "/admin/invitations/" + id + "/revoke", HttpMethod.POST, null).getStatusCode().value());
    }
    @Test void tokenIsBoundToTheInvitedEmail() {
        var d = issue(account(Role.ADMIN), email(), 24);
        assertEquals(403, call(null, "/auth/register", HttpMethod.POST, signup(email(), d.path("invitationCode").asText())).getStatusCode().value());
    }
    @Test void invitationFiltersAndStablePaginationMatchStoredRows() {
        var admin = account(Role.ADMIN); String prefix = UUID.randomUUID().toString();
        var first = issue(admin, prefix + "-a@example.test", 24); issue(admin, prefix + "-b@example.test", 24);
        data(call(admin.token(), "/admin/invitations/" + first.path("invitation").path("id").asText() + "/revoke", HttpMethod.POST, null));
        assertEquals(1, data(call(admin.token(), "/admin/invitations?search=" + prefix + "&status=PENDING", HttpMethod.GET, null)).path("totalElements").asInt());
        assertEquals(1, data(call(admin.token(), "/admin/invitations?search=" + prefix + "&status=REVOKED", HttpMethod.GET, null)).path("totalElements").asInt());
        var p0 = data(call(admin.token(), "/admin/invitations?search=" + prefix + "&size=1&page=0", HttpMethod.GET, null));
        var p1 = data(call(admin.token(), "/admin/invitations?search=" + prefix + "&size=1&page=1", HttpMethod.GET, null));
        assertEquals(2, p0.path("totalPages").asInt());
        assertNotEquals(p0.path("items").get(0).path("id"), p1.path("items").get(0).path("id"));
    }
    @Test void directoryFiltersAndStatusesDoNotExposeAuthenticationSecrets() {
        var admin = account(Role.ADMIN); var employee = account(Role.EMPLOYEE); var manager = account(Role.MANAGER);
        var user = users.findById(employee.id()).orElseThrow(); user.setVerified(false); users.saveAndFlush(user);
        var result = data(call(admin.token(), "/admin/users?search=" + employee.email() + "&role=EMPLOYEE&status=PENDING_VERIFICATION", HttpMethod.GET, null));
        assertEquals(1, result.path("totalElements").asInt()); var item = result.path("items").get(0);
        assertEquals(employee.id(), item.path("id").asText()); assertFalse(item.has("passwordHash"));
        assertFalse(item.has("refreshToken")); assertEquals("PENDING_VERIFICATION", item.path("status").asText());
        user.setEnabled(false); users.saveAndFlush(user);
        assertEquals(1, data(call(admin.token(), "/admin/users?search=" + employee.email() + "&status=DISABLED", HttpMethod.GET, null)).path("totalElements").asInt());
        assertEquals(0, data(call(admin.token(), "/admin/users?search=" + employee.email() + "&role=MANAGER", HttpMethod.GET, null)).path("totalElements").asInt());
        assertEquals(1, data(call(admin.token(), "/admin/users?search=" + manager.email() + "&role=MANAGER&status=ACTIVE", HttpMethod.GET, null)).path("totalElements").asInt());
    }
    @Test void invalidFiltersAndPaginationReturn400Not500() {
        var admin = account(Role.ADMIN);
        for (String path : List.of("/admin/users?role=ROOT", "/admin/users?status=ROOT", "/admin/invitations?status=ROOT",
            "/admin/users?page=-1", "/admin/users?size=101", "/admin/invitations?size=0", "/admin/invitations?page=abc"))
            assertEquals(400, call(admin.token(), path, HttpMethod.GET, null).getStatusCode().value(), path);
        assertEquals(404, call(admin.token(), "/admin/invitations/" + UUID.randomUUID() + "/revoke", HttpMethod.POST, null).getStatusCode().value());
    }
    @Test void disabledOrDemotedAdminCannotUseExistingJwt() {
        var admin = account(Role.ADMIN); var u = users.findById(admin.id()).orElseThrow();
        u.setEnabled(false); users.saveAndFlush(u);
        assertEquals(401, call(admin.token(), "/admin/users", HttpMethod.GET, null).getStatusCode().value());
        u.setEnabled(true); u.getRoles().iterator().next().setRole(Role.EMPLOYEE); users.saveAndFlush(u);
        assertEquals(403, call(admin.token(), "/admin/users", HttpMethod.GET, null).getStatusCode().value());
    }
    @Test void simultaneousRevocationsProduceOneAudit() throws Exception {
        var admin = account(Role.ADMIN); var d = issue(admin, email(), 24);
        String path = "/admin/invitations/" + d.path("invitation").path("id").asText() + "/revoke";
        assertEquals(List.of(200, 200), simultaneous(() -> call(admin.token(), path, HttpMethod.POST, null).getStatusCode().value(),
            () -> call(admin.token(), path, HttpMethod.POST, null).getStatusCode().value()));
        assertEquals(1, audits.countByInvitationIdAndAction(d.path("invitation").path("id").asText(), "INVITATION_REVOKED"));
    }
    @Test void redemptionAndRevocationCannotBothSucceed() throws Exception {
        var admin = account(Role.ADMIN); String email = email(); var d = issue(admin, email, 24);
        String id = d.path("invitation").path("id").asText();
        var codes = simultaneous(() -> call(admin.token(), "/admin/invitations/" + id + "/revoke", HttpMethod.POST, null).getStatusCode().value(),
            () -> call(null, "/auth/register", HttpMethod.POST, signup(email, d.path("invitationCode").asText())).getStatusCode().value());
        assertTrue(codes.equals(List.of(200, 403)) || codes.equals(List.of(200, 409)), codes.toString());
        var stored = invitations.findById(id).orElseThrow();
        assertNotEquals(stored.getConsumedAt() != null, stored.getRevokedAt() != null);
        assertEquals(stored.getConsumedAt() != null, users.findByEmail(email).isPresent());
    }
    List<Integer> simultaneous(Callable<Integer> first, Callable<Integer> second) throws Exception {
        var gate = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> { gate.await(); return first.call(); });
            var b = executor.submit(() -> { gate.await(); return second.call(); }); gate.countDown();
            var codes = new ArrayList<>(List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS))); Collections.sort(codes); return codes;
        }
    }
}