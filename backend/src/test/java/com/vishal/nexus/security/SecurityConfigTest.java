package com.vishal.nexus.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vishal.nexus.config.CorsProperties;
import com.vishal.nexus.auth.AuthProperties;
import com.vishal.nexus.user.UserRepository;
import com.vishal.nexus.user.User;
import com.vishal.nexus.user.UserRole;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.BeforeEach;
import static org.mockito.Mockito.when;
import java.util.Optional;
import com.vishal.nexus.health.HealthController;
import com.vishal.nexus.health.HealthResponse;
import com.vishal.nexus.health.HealthService;
import com.vishal.nexus.security.config.SecurityConfig;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = HealthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, RestSecurityHandlers.class})
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class, AuthProperties.class})
@TestPropertySource(properties = {
        "nexus.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "nexus.security.jwt.expiration-minutes=5",
        "nexus.security.jwt.issuer=nexus",
        "nexus.cors.allowed-origins=http://localhost:5173",
        "nexus.auth.app-origin=http://localhost:5173", "nexus.auth.mail-from=noreply@nexus.local",
        "nexus.auth.cookie-same-site=Lax", "nexus.auth.verification-minutes=60",
        "nexus.auth.refresh-hours=12", "nexus.auth.remember-days=30", "nexus.auth.rate-limit-per-minute=20"
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean private UserRepository users;

    @BeforeEach void accounts() {
        for (var pair : List.of(new String[]{"emp-1", "EMPLOYEE"}, new String[]{"admin-1", "ADMIN"})) {
            User user = new User(); user.setId(pair[0]); user.setEnabled(true); user.setVerified(true);
            UserRole role = new UserRole(); role.setRole(Role.valueOf(pair[1])); role.setUser(user);
            user.getRoles().add(role); when(users.findById(pair[0])).thenReturn(Optional.of(user));
        }
    }

    /** Stub avoiding a real DataSource (and Mockito's runtime agent). */
    @TestConfiguration
    static class StubHealth {
        @Bean
        HealthService healthService() {
            return new HealthService(null) {
                @Override
                public HealthResponse check() {
                    return new HealthResponse("UP", "nexus", "UP", Instant.now());
                }
            };
        }
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"));
    }

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/v1/anything"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void employeeCannotReachAdminArea() throws Exception {
        String token = jwtService.issue("emp-1", List.of(Role.EMPLOYEE));
        mvc.perform(get("/api/v1/admin/ping").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCannotReachReports() throws Exception {
        String token = jwtService.issue("emp-1", List.of(Role.EMPLOYEE));
        mvc.perform(get("/api/v1/reports/ping").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminInheritsManagerAccessToReports() throws Exception {
        String token = jwtService.issue("admin-1", List.of(Role.ADMIN));
        // Passes authorization; no controller exists yet, so 404 proves it was not 401/403.
        mvc.perform(get("/api/v1/reports/ping").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
}
