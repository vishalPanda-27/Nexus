package com.vishal.nexus.meeting;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="meeting_history") @Getter @Setter
public class MeetingHistory {
 @Id private String id;
 @Column(nullable=false,length=36) private String meetingId;
 @Column(nullable=false,length=36) private String actorId;
 @Column(nullable=false,length=24) private String action;
 @Column(nullable=false,length=1000) private String detail;
 @Column(nullable=false) private Instant createdAt;
}
