package com.vishal.nexus.attendance;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AttendanceDtos {
    private AttendanceDtos() {}
    public record Settings(String timezone, long dailyTargetSeconds) {}
    public record BreakDto(String id, Instant startAt, Instant endAt, long seconds) {}
    public record SessionDto(String id, String userId, LocalDate workDate, String timezone,
                             String status, Instant checkIn, Instant checkOut, long workedSeconds,
                             long breakSeconds, long remainingSeconds, List<BreakDto> breaks) {}
    public record Status(LocalDate date, String timezone, Instant serverNow, String status, SessionDto session) {}
    public record History(List<SessionDto> content, int page, int size, long totalElements, int totalPages) {}
    public record Summary(String period, LocalDate from, LocalDate to, String timezone,
                          long workedSeconds, long breakSeconds, int recordedDays, List<SessionDto> records) {}
}