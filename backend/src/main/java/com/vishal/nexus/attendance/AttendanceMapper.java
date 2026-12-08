package com.vishal.nexus.attendance;

import java.time.Duration;
import java.time.Instant;

public final class AttendanceMapper {
    private AttendanceMapper() {}
    public static long seconds(Instant start, Instant end) {
        return Math.max(0, Duration.between(start, end).getSeconds());
    }
    public static AttendanceDtos.SessionDto map(AttendanceSession session, Instant now) {
        Instant end = session.getCheckOut() == null ? now : session.getCheckOut();
        var breaks = session.getBreaks().stream().map(b -> new AttendanceDtos.BreakDto(
                b.getId(), b.getStartAt(), b.getEndAt(), seconds(b.getStartAt(), b.getEndAt() == null ? end : b.getEndAt()))).toList();
        long breakSeconds = breaks.stream().mapToLong(AttendanceDtos.BreakDto::seconds).sum();
        long worked = Math.max(0, seconds(session.getCheckIn(), end) - breakSeconds);
        String status = session.getCheckOut() != null ? "COMPLETED" :
                session.getBreaks().stream().anyMatch(b -> b.getEndAt() == null) ? "ON_BREAK" : "WORKING";
        return new AttendanceDtos.SessionDto(session.getId(), session.getUserId(), session.getWorkDate(),
                session.getZoneId(), status, session.getCheckIn(), session.getCheckOut(), worked,
                breakSeconds, Math.max(0, session.getTargetSeconds() - worked), breaks);
    }
}