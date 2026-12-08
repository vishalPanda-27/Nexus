package com.vishal.nexus.notification;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="notification_preferences") @Getter @Setter
public class NotificationPreference {
 @Id @Column(length=36) private String userId;
 @Column(nullable=false) private boolean work=true;
 @Column(nullable=false) private boolean meetings=true;
 @Column(nullable=false) private boolean attendance=true;
 @Column(nullable=false) private boolean reminders=true;
 @Column(name="system_updates",nullable=false) private boolean systemUpdates=true;
 @Column(nullable=false) private Instant updatedAt;
}
