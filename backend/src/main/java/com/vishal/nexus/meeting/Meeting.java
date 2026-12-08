package com.vishal.nexus.meeting;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="meetings") @Getter @Setter
public class Meeting {
 @Id private String id;
 @Column(nullable=false,length=36) private String organizerId;
 @Column(nullable=false,length=160) private String title;
 @Column(nullable=false,length=4000) private String agenda;
 @Column(nullable=false) private Instant startsAt;
 @Column(nullable=false) private Instant endsAt;
 @Column(nullable=false,length=16) private String meetingType;
 @Column(nullable=false,length=500) private String location;
 @Column(nullable=false,length=16) private String status;
 @Column(nullable=false,length=64) private String zoneId;
 @Column(nullable=false) private Instant createdAt;
 @Column(nullable=false) private Instant updatedAt;
 private Instant cancelledAt;
}
