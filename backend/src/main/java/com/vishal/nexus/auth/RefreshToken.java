package com.vishal.nexus.auth;

import com.vishal.nexus.user.User;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity @Table(name = "refresh_tokens") @Getter @Setter @NoArgsConstructor
public class RefreshToken {
    @Id private String id;
    @Column(nullable = false, unique = true, length = 64) private String tokenHash;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "user_id") private User user;
    @Column(nullable = false) private Instant expiresAt;
    @Column(nullable = false, length = 36) private String familyId;
    @Column(nullable = false) private boolean persistent;
    private Instant consumedAt;
    private Instant revokedAt;
}
