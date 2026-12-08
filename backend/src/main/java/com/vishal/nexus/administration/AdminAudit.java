package com.vishal.nexus.administration;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity @Table(name = "administration_audit") @Getter @Setter @NoArgsConstructor
public class AdminAudit {
    @Id private String id;
    @Column(nullable = false) private String actorId;
    @Column(nullable = false) private String invitationId;
    @Column(nullable = false, length = 32) private String action;
    @Column(nullable = false) private Instant occurredAt;
}