package com.vishal.nexus.attendance;

import com.vishal.nexus.auth.AuthProperties;
import com.vishal.nexus.config.CorsProperties;
import com.vishal.nexus.security.*;
import com.vishal.nexus.security.config.SecurityConfig;
import com.vishal.nexus.user.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AttendanceController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, RestSecurityHandlers.class})
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class, AuthProperties.class})
@TestPropertySource(properties = {
    "nexus.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
    "nexus.security.jwt.expiration-minutes=5", "nexus.security.jwt.issuer=nexus",
    "nexus.cors.allowed-origins=http://localhost:8080", "nexus.auth.app-origin=http://localhost:8080",
    "nexus.auth.mail-from=noreply@nexus.local", "nexus.auth.cookie-same-site=Lax",
    "nexus.auth.verification-minutes=60", "nexus.auth.refresh-hours=12",
    "nexus.auth.remember-days=30", "nexus.auth.rate-limit-per-minute=20"
})
class AttendanceSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @MockitoBean AttendanceService attendance;
    @MockitoBean UserRepository users;
    @BeforeEach void accounts() {
        for (Role r : Role.values()) {
            var user = new User(); user.setId(r.name()); user.setEnabled(true); user.setVerified(true);
            var role = new UserRole(); role.setUser(user); role.setRole(r); user.getRoles().add(role);
            when(users.findById(r.name())).thenReturn(Optional.of(user));
            when(attendance.status(r.name())).thenReturn(new AttendanceDtos.Status(LocalDate.of(2026,11,14),"UTC",Instant.now(),"NOT_STARTED",null));
        }
        when(attendance.history(isNull(),any(),any(),anyInt(),anyInt())).thenReturn(new AttendanceDtos.History(List.of(),0,20,0,0));
    }
    String token(Role role) { return "Bearer " + jwt.issue(role.name(),List.of(role)); }
    @Test void attendanceWithoutTokenRejected() throws Exception { mvc.perform(get("/api/v1/attendance/me/status")).andExpect(status().isUnauthorized()); }
    @Test void ownStatusDerivesIdentityFromJwt() throws Exception {
        mvc.perform(get("/api/v1/attendance/me/status").param("userId","another-user").header("Authorization",token(Role.EMPLOYEE))).andExpect(status().isOk());
        verify(attendance).status("EMPLOYEE"); verify(attendance,never()).status("another-user");
    }
    @Test void attendanceWritesIgnoreClientOwnerAndTimestamp() throws Exception {
        mvc.perform(post("/api/v1/attendance/me/check-in").header("Authorization",token(Role.EMPLOYEE)).contentType("application/json")
                .content("{\"userId\":\"another-user\",\"checkIn\":\"2000-01-01T00:00:00Z\"}")).andExpect(status().isOk());
        verify(attendance).transition("EMPLOYEE","check-in");
    }
    @Test void employeeCannotReadOrganizationAttendance() throws Exception { mvc.perform(get("/api/v1/attendance/organization").header("Authorization",token(Role.EMPLOYEE))).andExpect(status().isForbidden()); }
    @Test void managerCannotReadOrganizationAttendance() throws Exception { mvc.perform(get("/api/v1/attendance/organization").header("Authorization",token(Role.MANAGER))).andExpect(status().isForbidden()); }
    @Test void adminCanReadOrganizationAttendance() throws Exception { mvc.perform(get("/api/v1/attendance/organization").header("Authorization",token(Role.ADMIN))).andExpect(status().isOk()); }
    @Test void managerCanUseOwnAttendance() throws Exception { mvc.perform(get("/api/v1/attendance/me/status").header("Authorization",token(Role.MANAGER))).andExpect(status().isOk()); }
    @Test void disabledAccountCannotUseAttendance() throws Exception {
        var user = users.findById("EMPLOYEE").orElseThrow(); user.setEnabled(false);
        mvc.perform(get("/api/v1/attendance/me/status").header("Authorization",token(Role.EMPLOYEE))).andExpect(status().isUnauthorized());
    }
}