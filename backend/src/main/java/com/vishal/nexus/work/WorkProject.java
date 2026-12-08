package com.vishal.nexus.work;
import jakarta.persistence.*;
import java.time.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="work_projects") @Getter @Setter
public class WorkProject {
 @Id private String id;
 @Column(nullable=false) private String managerId;
 @Column(nullable=false) private String title;
 @Column(nullable=false) private String description;
 @Column(nullable=false) private String status;
 @Column(nullable=false) private Instant createdAt;
 @Column(nullable=false) private Instant updatedAt;
 private Instant completedAt;
}
