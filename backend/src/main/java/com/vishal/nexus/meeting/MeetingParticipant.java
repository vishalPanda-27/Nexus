package com.vishal.nexus.meeting;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="meeting_participants") @Getter @Setter
public class MeetingParticipant {
 @Id private String id;
 @Column(nullable=false,length=36) private String meetingId;
 @Column(nullable=false,length=36) private String userId;
 @Column(nullable=false,length=16) private String response;
 private Instant respondedAt;
}
