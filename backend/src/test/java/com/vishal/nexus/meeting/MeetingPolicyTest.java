package com.vishal.nexus.meeting;
import com.vishal.nexus.exceptions.BadRequestException;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class MeetingPolicyTest {
 ZoneId zone=ZoneId.of("Asia/Kolkata");Instant now=LocalDate.of(2026,11,16).atTime(9,0).atZone(zone).toInstant();
 MeetingDtos.MeetingInput in(LocalDate d,String s,String e,String type,String loc){return new MeetingDtos.MeetingInput("Sync","",d,LocalTime.parse(s),LocalTime.parse(e),type,loc,List.of());}
 @Test void convertsOrganizationLocalTimes(){var w=MeetingPolicy.window(in(LocalDate.of(2026,11,16),"10:00","11:00","IN_PERSON","Room"),zone,now);assertEquals(Instant.parse("2026-11-16T04:30:00Z"),w.start());}
 @Test void rejectsEndBeforeStart(){assertThrows(BadRequestException.class,()->MeetingPolicy.window(in(LocalDate.of(2026,11,17),"11:00","10:00","IN_PERSON",""),zone,now));}
 @Test void rejectsPastStart(){assertThrows(BadRequestException.class,()->MeetingPolicy.window(in(LocalDate.of(2026,11,16),"08:00","10:00","IN_PERSON",""),zone,now));}
 @Test void rejectsLongerThanTwelveHours(){assertThrows(BadRequestException.class,()->MeetingPolicy.window(in(LocalDate.of(2026,11,17),"06:00","18:30","IN_PERSON",""),zone,now));}
 @Test void virtualNeedsLink(){assertThrows(BadRequestException.class,()->MeetingPolicy.window(in(LocalDate.of(2026,11,17),"10:00","11:00","VIRTUAL"," "),zone,now));}
 @Test void adjacentMeetingsDoNotOverlap(){var a=Instant.parse("2026-11-16T10:00:00Z");var b=a.plusSeconds(3600);assertFalse(MeetingPolicy.overlaps(a,b,b,b.plusSeconds(60)));assertTrue(MeetingPolicy.overlaps(a,b,b.minusSeconds(1),b.plusSeconds(60)));}
 @Test void derivesStatus(){var m=new Meeting();m.setStatus("SCHEDULED");m.setStartsAt(now.minusSeconds(60));m.setEndsAt(now.plusSeconds(60));assertEquals("IN_PROGRESS",MeetingPolicy.status(m,now));
  m.setEndsAt(now);assertEquals("COMPLETED",MeetingPolicy.status(m,now));m.setStatus("CANCELLED");assertEquals("CANCELLED",MeetingPolicy.status(m,now));}
}
