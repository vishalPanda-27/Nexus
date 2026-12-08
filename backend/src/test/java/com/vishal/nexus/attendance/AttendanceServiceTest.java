package com.vishal.nexus.attendance;

import com.vishal.nexus.exceptions.NexusException;
import com.vishal.nexus.user.User;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AttendanceServiceTest {
    AttendanceRepository repository;
    AttendanceOwnerRepository owners;
    AttendanceSettings settings;
    AttendanceService service;
    AttendanceSession session;
    Instant instant = Instant.parse("2026-11-14T10:00:00Z");
    @BeforeEach void setup() {
        repository = mock(AttendanceRepository.class); owners = mock(AttendanceOwnerRepository.class);
        settings = mock(AttendanceSettings.class);
        when(settings.zone()).thenReturn(ZoneId.of("Asia/Kolkata")); when(settings.targetSeconds()).thenReturn(28800L);
        when(settings.clock()).thenReturn(Clock.fixed(instant, ZoneOffset.UTC));
        when(owners.lockOwner("owner")).thenReturn(Optional.of(new User()));
        when(repository.findByUserIdAndCheckOutIsNull("owner")).thenReturn(Optional.empty());
        when(repository.findByUserIdAndWorkDate(eq("owner"), any())).thenReturn(Optional.empty());
        service = new AttendanceService(repository, owners, settings);
        session = new AttendanceSession(); session.setId("session"); session.setUserId("owner");
        session.setZoneId("Asia/Kolkata"); session.setWorkDate(LocalDate.of(2026,11,14)); session.setTargetSeconds(28800);
        session.setCheckIn(instant.minusSeconds(7200));
    }
    void active() { when(repository.findByUserIdAndCheckOutIsNull("owner")).thenReturn(Optional.of(session)); }
    AttendanceBreak breakRecord(Instant start, Instant end) {
        var b = new AttendanceBreak(); b.setId("break"); b.setSession(session); b.setStartAt(start); b.setEndAt(end);
        session.getBreaks().add(b); return b;
    }
    @Test void checkInUsesServerInstantAndOrganizationDate() {
        when(settings.clock()).thenReturn(Clock.fixed(Instant.parse("2026-11-14T20:00:00Z"), ZoneOffset.UTC));
        service.transition("owner", "check-in");
        var captor = org.mockito.ArgumentCaptor.forClass(AttendanceSession.class);
        verify(repository).saveAndFlush(captor.capture());
        assertEquals(LocalDate.of(2026,11,15), captor.getValue().getWorkDate());
        assertEquals(Instant.parse("2026-11-14T20:00:00Z"), captor.getValue().getCheckIn());
        assertEquals("owner", captor.getValue().getUserId());
        verify(owners).lockOwner("owner");
    }
    @Test void duplicateActiveCheckInRejected() { active(); assertThrows(NexusException.class, () -> service.transition("owner","check-in")); }
    @Test void completedDateCannotCheckInAgain() {
        when(repository.findByUserIdAndWorkDate(eq("owner"), any())).thenReturn(Optional.of(session));
        assertThrows(NexusException.class, () -> service.transition("owner","check-in"));
    }
    @Test void checkoutWithoutCheckinRejected() { assertThrows(NexusException.class, () -> service.transition("owner","check-out")); }
    @Test void breakOutsideSessionRejected() { assertThrows(NexusException.class, () -> service.transition("owner","breaks/start")); }
    @Test void duplicateBreakRejected() { active(); breakRecord(instant.minusSeconds(600), null); assertThrows(NexusException.class, () -> service.transition("owner","breaks/start")); }
    @Test void endingMissingBreakRejected() { active(); assertThrows(NexusException.class, () -> service.transition("owner","breaks/end")); }
    @Test void checkoutOnBreakRejected() { active(); breakRecord(instant.minusSeconds(600),null); assertThrows(NexusException.class, () -> service.transition("owner","check-out")); }
    @Test void endingBreakPersistsServerTimestamp() { active(); var b = breakRecord(instant.minusSeconds(600),null); service.transition("owner","breaks/end"); assertEquals(instant,b.getEndAt()); }
    @Test void startingBreakPersistsServerTimestamp() { active(); service.transition("owner","breaks/start"); assertEquals(instant,session.getBreaks().getFirst().getStartAt()); }
    @Test void durationExcludesCompletedBreaks() { breakRecord(instant.minusSeconds(1800),instant.minusSeconds(1200)); var dto = AttendanceMapper.map(session,instant); assertEquals(6600,dto.workedSeconds()); assertEquals(600,dto.breakSeconds()); assertEquals(22200,dto.remainingSeconds()); }
    @Test void workDurationStopsDuringBreak() { breakRecord(instant.minusSeconds(600),null); assertEquals(6600,AttendanceMapper.map(session,instant).workedSeconds()); assertEquals(6600,AttendanceMapper.map(session,instant.plusSeconds(300)).workedSeconds()); }
    @Test void completedDurationNeverGrows() { session.setCheckOut(instant); assertEquals(7200,AttendanceMapper.map(session,instant.plusSeconds(3600)).workedSeconds()); }
    @Test void overnightOpenSessionRemainsVisible() { active(); session.setWorkDate(LocalDate.of(2026,11,13)); assertEquals(session.getId(), service.status("owner").session().id()); }
    @Test void clockRollbackRejected() { active(); breakRecord(instant.plusSeconds(1),null); assertThrows(NexusException.class, () -> service.transition("owner","breaks/end")); }
    @Test void invalidPaginationRejected() { assertThrows(NexusException.class, () -> service.history("owner",null,null,0,101)); }
    @Test void reversedDateRangeRejected() { assertThrows(NexusException.class, () -> service.history("owner",LocalDate.of(2026,11,15),LocalDate.of(2026,11,14),0,20)); }
    @Test void historyAlwaysScopesOwner() {
        when(repository.findByUserIdAndWorkDateBetween(eq("owner"),any(),any(),any())).thenReturn(org.springframework.data.domain.Page.empty());
        service.history("owner",null,null,0,20);
        verify(repository).findByUserIdAndWorkDateBetween(eq("owner"),any(),any(),any());
        verify(repository, never()).findByWorkDateBetween(any(),any(),any());
    }
    @Test void weeklySummaryUsesMondayBoundary() {
        when(repository.findByUserIdAndWorkDateBetween(eq("owner"),any(),any())).thenReturn(java.util.List.of(session));
        var dto = service.summary("owner","weekly",LocalDate.of(2026,11,14));
        assertEquals(LocalDate.of(2026,11,9),dto.from()); assertEquals(LocalDate.of(2026,11,15),dto.to()); assertEquals(7200,dto.workedSeconds());
    }
    @Test void monthlySummaryUsesCalendarMonth() {
        when(repository.findByUserIdAndWorkDateBetween(eq("owner"),any(),any())).thenReturn(java.util.List.of());
        var dto = service.summary("owner","monthly",LocalDate.of(2026,2,14));
        assertEquals(LocalDate.of(2026,2,1),dto.from()); assertEquals(LocalDate.of(2026,2,28),dto.to());
    }
    @Test void unknownSummaryPeriodRejected() { assertThrows(NexusException.class, () -> service.summary("owner","yearly",null)); }
    @Test void settingsRequireValidTimezone() { assertThrows(java.time.DateTimeException.class, () -> new AttendanceSettings("Invalid/Zone",480)); }
    @Test void settingsRequirePositiveTarget() { assertThrows(IllegalArgumentException.class, () -> new AttendanceSettings("UTC",0)); }
    @Test void missingOwnerRejected() { when(owners.lockOwner("owner")).thenReturn(Optional.empty()); assertThrows(NexusException.class, () -> service.transition("owner","check-in")); }
}