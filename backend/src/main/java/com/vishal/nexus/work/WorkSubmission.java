package com.vishal.nexus.work;
import jakarta.persistence.*;
import java.time.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="work_submissions") @Getter @Setter
public class WorkSubmission {
 @Id private String id;
 @Column(nullable=false) private String taskId;
 @Column(nullable=false) private String submitterId;
 @Column(nullable=false) private String notes;
 @Column(nullable=false) private String link;
 @Column(nullable=false) private Instant submittedAt;
}
