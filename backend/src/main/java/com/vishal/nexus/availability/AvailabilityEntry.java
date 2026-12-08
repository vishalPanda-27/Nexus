package com.vishal.nexus.availability;
import jakarta.persistence.*;
import java.time.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="employee_availability") @Getter @Setter
public class AvailabilityEntry {
 @Id private String id;
 @Column(nullable=false,length=36) private String userId;
 @Column(nullable=false) private LocalDate workDate;
 @Column(nullable=false) private LocalTime startTime;
 @Column(nullable=false) private LocalTime endTime;
 @Column(nullable=false,length=24) private String status;
 @Column(nullable=false,length=1000) private String remarks;
 @Column(nullable=false,length=64) private String zoneId;
 @Column(nullable=false) private Instant updatedAt;
}
