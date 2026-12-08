package com.vishal.nexus.work;
import jakarta.persistence.*;
import java.time.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="work_reviews") @Getter @Setter
public class WorkReview {
 @Id private String id;
 @Column(nullable=false) private String taskId;
 @Column(nullable=false) private String submissionId;
 @Column(nullable=false) private String reviewerId;
 @Column(nullable=false) private int rating;
 @Column(nullable=false) private String decision;
 @Column(nullable=false) private String feedback;
 @Column(nullable=false) private Instant reviewedAt;
}
