package com.vishal.nexus.administration;

import com.vishal.nexus.security.Role;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class AdminDtos {
    private AdminDtos() {}
    public enum InvitationStatus { PENDING, CONSUMED, EXPIRED, REVOKED }
    public enum AccountStatus { ACTIVE, PENDING_VERIFICATION, DISABLED }
    public record InviteRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @Min(24) @Max(168) Integer expiresInHours) {}
    public record InvitationSummary(String id, String email, InvitationStatus status, String issuedBy,
        Instant createdAt, Instant expiresAt, Instant consumedAt) {}
    /** The raw invitation code is returned only by issuance, never by a read endpoint. */
    public record IssuedInvitation(InvitationSummary invitation, String invitationCode) {}
    public record UserSummary(String id, String name, String email, List<Role> roles,
        AccountStatus status, Instant createdAt) {}
    public record Page<T>(List<T> items, int page, int size, long totalElements, int totalPages) {}
}