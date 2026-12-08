package com.vishal.nexus.notification;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="notifications") @Getter @Setter
public class Notification {
 @Id private String id;
 @Column(nullable=false,length=36) private String recipientId;
 @Column(nullable=false,length=16) private String category;
 @Column(nullable=false,length=40) private String kind;
 @Column(nullable=false) private boolean critical;
 @Column(nullable=false,length=160) private String title;
 @Column(nullable=false,length=1000) private String body;
 @Column(length=300) private String link;
 @Column(length=190) private String dedupeKey;
 private Instant readAt;
 @Column(nullable=false) private Instant createdAt;
}
