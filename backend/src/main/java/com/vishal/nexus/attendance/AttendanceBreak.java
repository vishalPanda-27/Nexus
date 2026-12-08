package com.vishal.nexus.attendance;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "attendance_breaks") @Getter @Setter
public class AttendanceBreak {
    @Id private String id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false) private AttendanceSession session;
    @Column(nullable = false) private Instant startAt;
    private Instant endAt;
}