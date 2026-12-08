package com.vishal.nexus.auth;

import java.time.Duration;
import java.time.Instant;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthCookieService {
    public static final String NAME = "nexus_refresh";
    private final AuthProperties props;
    public AuthCookieService(AuthProperties props) { this.props = props; }
    public String issue(AuthDtos.IssuedSession issued) {
        var cookie = builder(issued.refreshToken());
        if (issued.persistent()) cookie.maxAge(Duration.between(Instant.now(), issued.refreshExpiresAt()));
        return cookie.build().toString();
    }
    public String clear() { return builder("").maxAge(0).build().toString(); }
    private ResponseCookie.ResponseCookieBuilder builder(String value) {
        if ("None".equals(props.cookieSameSite()) && !props.cookieSecure())
            throw new IllegalStateException("SameSite=None requires secure cookies");
        return ResponseCookie.from(NAME, value).httpOnly(true).secure(props.cookieSecure())
            .sameSite(props.cookieSameSite()).path("/api/v1/auth");
    }
}
