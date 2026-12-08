package com.vishal.nexus.work;
import jakarta.persistence.*;
import java.time.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="work_task_assignees") @Getter @Setter
public class WorkAssignee {
 @EmbeddedId private Key id;
 @Column(nullable=false) private Instant assignedAt;
 @Embeddable @Getter @Setter @lombok.EqualsAndHashCode @lombok.NoArgsConstructor @lombok.AllArgsConstructor
 public static class Key implements java.io.Serializable { @Column(name="task_id") private String taskId; @Column(name="user_id") private String userId; }
}
