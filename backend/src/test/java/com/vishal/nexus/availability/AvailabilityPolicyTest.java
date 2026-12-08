package com.vishal.nexus.availability;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AvailabilityPolicyTest {
 private final LocalDate today=LocalDate.of(2026,11,15);
 AvailabilityDtos.EntryInput entry(LocalDate d,LocalTime start,LocalTime end){return new AvailabilityDtos.EntryInput(d,start,end,"AVAILABLE","");}
 @Test void yesterdayCannotBeSubmittedDirectly(){assertThrows(RuntimeException.class,()->AvailabilityPolicy.entry(today,entry(today.minusDays(1),LocalTime.of(9,0),LocalTime.of(17,0)),false));}
 @Test void todayCanBeSubmitted(){assertDoesNotThrow(()->AvailabilityPolicy.entry(today,entry(today,LocalTime.of(9,0),LocalTime.of(17,0)),false));}
 @Test void todayCannotBeEdited(){assertThrows(RuntimeException.class,()->AvailabilityPolicy.entry(today,entry(today,LocalTime.of(9,0),LocalTime.of(17,0)),true));}
 @Test void futureCanBeEdited(){assertDoesNotThrow(()->AvailabilityPolicy.entry(today,entry(today.plusDays(1),LocalTime.of(9,0),LocalTime.of(17,0)),true));}
 @Test void endMustFollowStart(){assertThrows(RuntimeException.class,()->AvailabilityPolicy.entry(today,entry(today,LocalTime.of(17,0),LocalTime.of(9,0)),false));}
 @Test void correctionUsesOrganizationDate(){assertDoesNotThrow(()->AvailabilityPolicy.correction(today.minusDays(1),ZoneId.of("Asia/Kolkata"),Instant.parse("2026-11-15T12:00:00Z"),Instant.parse("2026-11-14T03:30:00Z"),Instant.parse("2026-11-14T11:30:00Z")));}
 @Test void correctionCannotLeaveWorkDate(){assertThrows(RuntimeException.class,()->AvailabilityPolicy.correction(today.minusDays(1),ZoneId.of("Asia/Kolkata"),Instant.parse("2026-11-15T12:00:00Z"),Instant.parse("2026-11-13T12:00:00Z"),Instant.parse("2026-11-14T11:30:00Z")));}
}
