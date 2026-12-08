package com.vishal.nexus.auth;

import com.vishal.nexus.user.User;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity @Table(name = "verification_tokens") @Getter @Setter @NoArgsConstructor
public class VerificationToken {
    @Id private String id;
    @Column(nullable = false, unique = true, length = 64) private String tokenHash;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "user_id") private User user;
    @Column(nullable = false) private Instant expiresAt;
    private Instant consumedAt;
}
