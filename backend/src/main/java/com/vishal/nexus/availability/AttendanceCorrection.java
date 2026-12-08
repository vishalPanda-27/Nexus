package com.vishal.nexus.availability;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="attendance_corrections") @Getter @Setter
public class AttendanceCorrection {
 @Id private String id;
 @Column(nullable=false,length=36) private String userId;
 @Column(nullable=false,length=36) private String sessionId;
 @Column(nullable=false) private Instant proposedIn;
 @Column(nullable=false) private Instant proposedOut;
 @Column(nullable=false) private Instant originalIn;
 @Column(nullable=false) private Instant originalOut;
 @Column(nullable=false,length=1000) private String reason;
 @Column(nullable=false,length=24) private String status;
 @Column(nullable=false) private Instant createdAt;
 private Instant reviewedAt;
 @Column(length=36) private String reviewerId;
 @Column(length=1000) private String decisionNote;
}
