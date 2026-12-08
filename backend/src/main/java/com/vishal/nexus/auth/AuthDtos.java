package com.vishal.nexus.auth;

import com.vishal.nexus.security.Role;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class AuthDtos {
    private AuthDtos() {}
    public record RegisterRequest(@NotBlank @Size(min=2,max=100) String fullName,
        @NotBlank @Email @Size(max=254) String email, @NotBlank @Size(min=12,max=72) String password,
        @NotNull Role role, @Size(max=128) String invitationCode, @AssertTrue boolean termsAccepted) {}
    public record LoginRequest(@NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(max=72) String password, boolean rememberMe) {}
    public record TokenRequest(@NotBlank @Size(max=128) String token) {}
    public record EmailRequest(@NotBlank @Email @Size(max=254) String email) {}
    public record UserDto(String id, String displayName, String email, List<Role> roles, boolean verified, boolean enabled) {}
    public record SessionDto(String accessToken, Instant expiresAt, UserDto user) {}
    public record IssuedSession(SessionDto session, String refreshToken, Instant refreshExpiresAt, boolean persistent) {}
}
