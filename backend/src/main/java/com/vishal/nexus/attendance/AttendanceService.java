package com.vishal.nexus.attendance;

import com.vishal.nexus.exceptions.NexusException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceService {
    private final AttendanceRepository repository;
    private final AttendanceOwnerRepository owners;
    private final AttendanceSettings settings;
    public AttendanceService(AttendanceRepository repository, AttendanceOwnerRepository owners, AttendanceSettings settings) {
        this.repository = repository; this.owners = owners; this.settings = settings;
    }
    public AttendanceDtos.Settings settings() { return new AttendanceDtos.Settings(settings.zone().getId(), settings.targetSeconds()); }
    private Instant now() { return settings.clock().instant(); }
    private LocalDate today(Instant now) { return now.atZone(settings.zone()).toLocalDate(); }
    private NexusException invalid(String message) { return new NexusException(HttpStatus.CONFLICT, "ATTENDANCE_STATE", message); }

    @Transactional(readOnly = true)
    public AttendanceDtos.Status status(String userId) {
        Instant now = now(); LocalDate date = today(now);
        var session = repository.findByUserIdAndCheckOutIsNull(userId)
                .or(() -> repository.findByUserIdAndWorkDate(userId, date)).orElse(null);
        var dto = session == null ? null : AttendanceMapper.map(session, now);
        return new AttendanceDtos.Status(date, settings.zone().getId(), now, dto == null ? "NOT_STARTED" : dto.status(), dto);
    }

    @Transactional
    public AttendanceDtos.Status transition(String userId, String action) {
        owners.lockOwner(userId).orElseThrow(() -> new NexusException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Account not found"));
        Instant now = now(); LocalDate date = today(now);
        var active = repository.findByUserIdAndCheckOutIsNull(userId).orElse(null);
        if (action.equals("check-in")) {
            if (active != null || repository.findByUserIdAndWorkDate(userId, date).isPresent())
                throw invalid("Already checked in for this date or an earlier session remains open.");
            var session = new AttendanceSession();
            session.setId(UUID.randomUUID().toString()); session.setUserId(userId); session.setWorkDate(date);
            session.setZoneId(settings.zone().getId()); session.setTargetSeconds(settings.targetSeconds()); session.setCheckIn(now);
            repository.saveAndFlush(session);
        } else {
            if (active == null) throw invalid("Check in before changing attendance.");
            var openBreak = active.getBreaks().stream().filter(b -> b.getEndAt() == null).findFirst().orElse(null);
            Instant latest = active.getBreaks().stream().map(b -> b.getEndAt() == null ? b.getStartAt() : b.getEndAt())
                    .max(Instant::compareTo).orElse(active.getCheckIn());
            if (now.isBefore(latest)) throw invalid("Server clock is earlier than the last attendance event. Try again later.");
            switch (action) {
                case "breaks/start" -> {
                    if (openBreak != null) throw invalid("A break is already active.");
                    var b = new AttendanceBreak(); b.setId(UUID.randomUUID().toString()); b.setSession(active); b.setStartAt(now);
                    active.getBreaks().add(b);
                }
                case "breaks/end" -> {
                    if (openBreak == null) throw invalid("There is no active break.");
                    openBreak.setEndAt(now);
                }
                case "check-out" -> {
                    if (openBreak != null) throw invalid("End your break before checking out.");
                    active.setCheckOut(now);
                }
                default -> throw new NexusException(HttpStatus.BAD_REQUEST, "INVALID_ACTION", "Unknown attendance action");
            }
            repository.saveAndFlush(active);
        }
        return status(userId);
    }

    private void validateRange(LocalDate from, LocalDate to, int page, int size) {
        if (from.isAfter(to) || page < 0 || size < 1 || size > 100)
            throw new NexusException(HttpStatus.BAD_REQUEST, "INVALID_RANGE", "Use an ordered date range, page >= 0 and size between 1 and 100.");
    }
    @Transactional(readOnly = true)
    public AttendanceDtos.History history(String userId, LocalDate from, LocalDate to, int page, int size) {
        Instant now = now();
        from = from == null ? LocalDate.of(1970, 1, 1) : from; to = to == null ? today(now) : to;
        validateRange(from, to, page, size);
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("workDate"), Sort.Order.desc("id")));
        var result = userId == null ? repository.findByWorkDateBetween(from, to, pageable) :
                repository.findByUserIdAndWorkDateBetween(userId, from, to, pageable);
        return new AttendanceDtos.History(result.map(s -> AttendanceMapper.map(s, now)).getContent(),
                page, size, result.getTotalElements(), result.getTotalPages());
    }
    @Transactional(readOnly = true)
    public AttendanceDtos.Summary summary(String userId, String period, LocalDate date) {
        Instant now = now(); date = date == null ? today(now) : date;
        LocalDate from; LocalDate to;
        switch (period) {
            case "daily" -> { from = date; to = date; }
            case "weekly" -> { from = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); to = from.plusDays(6); }
            case "monthly" -> { from = date.withDayOfMonth(1); to = date.with(TemporalAdjusters.lastDayOfMonth()); }
            default -> throw new NexusException(HttpStatus.BAD_REQUEST, "INVALID_PERIOD", "Period must be daily, weekly or monthly.");
        }
        var records = repository.findByUserIdAndWorkDateBetween(userId, from, to).stream()
                .sorted(java.util.Comparator.comparing(AttendanceSession::getWorkDate))
                .map(s -> AttendanceMapper.map(s, now)).toList();
        return new AttendanceDtos.Summary(period, from, to, settings.zone().getId(),
                records.stream().mapToLong(AttendanceDtos.SessionDto::workedSeconds).sum(),
                records.stream().mapToLong(AttendanceDtos.SessionDto::breakSeconds).sum(), records.size(), records);
    }
}