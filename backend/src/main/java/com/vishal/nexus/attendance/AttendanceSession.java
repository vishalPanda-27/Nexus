package com.vishal.nexus.attendance;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "attendance_sessions") @Getter @Setter
public class AttendanceSession {
    @Id private String id;
    @Column(nullable = false, length = 36) private String userId;
    @Column(nullable = false) private LocalDate workDate;
    @Column(nullable = false, length = 64) private String zoneId;
    @Column(nullable = false) private long targetSeconds;
    @Column(nullable = false) private Instant checkIn;
    private Instant checkOut;
    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL)
    @OrderBy("startAt ASC")
    private List<AttendanceBreak> breaks = new ArrayList<>();
}