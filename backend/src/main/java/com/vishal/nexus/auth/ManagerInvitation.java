package com.vishal.nexus.auth;

import com.vishal.nexus.user.User;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity @Table(name = "manager_invitations") @Getter @Setter @NoArgsConstructor
public class ManagerInvitation {
    @Id private String id;
    @Column(nullable = false, unique = true, length = 64) private String tokenHash;
    @Column(nullable = false) private Instant expiresAt;
    @Column(nullable = false, length = 254) private String email;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "issued_by") private User issuedBy;
    private Instant consumedAt;
    @Column(nullable = false) private Instant createdAt = Instant.now();
    private Instant revokedAt;
}
