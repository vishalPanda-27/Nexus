package com.vishal.nexus.work;
import jakarta.persistence.*;
import java.time.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="work_stages") @Getter @Setter
public class WorkStage {
 @Id private String id;
 @Column(nullable=false) private String projectId;
 @Column(nullable=false) private int position;
 @Column(nullable=false) private String name;
 @Column(nullable=false) private String description;
 @Column(nullable=false) private String status;
 private Instant unlockedAt;
 private Instant completedAt;
}
