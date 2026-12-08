package com.vishal.nexus.work;
import jakarta.persistence.*;
import java.time.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="work_tasks") @Getter @Setter
public class WorkTask {
 @Id private String id;
 @Column(nullable=false) private String projectId;
 @Column(nullable=false) private String stageId;
 @Column(nullable=false) private String title;
 @Column(nullable=false) private String description;
 private LocalDate dueDate;
 @Column(nullable=false) private String status;
 @Column(nullable=false) private Instant createdAt;
 @Column(nullable=false) private Instant updatedAt;
 private Instant completedAt;
}
