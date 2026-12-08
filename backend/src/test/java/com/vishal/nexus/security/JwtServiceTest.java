package com.vishal.nexus.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET =
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    private final JwtService service = new JwtService(new JwtProperties(SECRET, 5, "nexus"));

    @Test
    void issuedTokenRoundTripsSubjectAndRoles() {
        String token = service.issue("emp-1", List.of(Role.MANAGER));

        var principal = service.verify(token).orElseThrow();

        assertThat(principal.subject()).isEqualTo("emp-1");
        assertThat(principal.roles()).containsExactly(Role.MANAGER);
        assertThat(principal.authorities()).extracting("authority").containsExactly("ROLE_MANAGER");
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = service.issue("emp-1", List.of(Role.EMPLOYEE));
        assertThat(service.verify(token + "x")).isEmpty();
    }

    @Test
    void tokenFromOtherIssuerIsRejected() {
        var other = new JwtService(new JwtProperties(SECRET, 5, "someone-else"));
        assertThat(service.verify(other.issue("emp-1", List.of(Role.ADMIN)))).isEmpty();
    }
}
