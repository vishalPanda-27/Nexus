package com.vishal.nexus.meeting;
import com.vishal.nexus.exceptions.BadRequestException;
import java.time.*;
/** Pure scheduling rules, kept separate for unit testing. */
public final class MeetingPolicy {
 public static final Duration MAX_LENGTH=Duration.ofHours(12);
 private MeetingPolicy(){}
 public record Window(Instant start,Instant end){}
 public static Window window(MeetingDtos.MeetingInput in,ZoneId zone,Instant now){
  if(!in.endTime().isAfter(in.startTime())) throw new BadRequestException("End time must be after start time.");
  var start=in.date().atTime(in.startTime()).atZone(zone).toInstant();var end=in.date().atTime(in.endTime()).atZone(zone).toInstant();
  if(Duration.between(start,end).compareTo(MAX_LENGTH)>0) throw new BadRequestException("Meetings can last at most 12 hours.");
  if(!start.isAfter(now)) throw new BadRequestException("Meetings must start in the future.");
  if(in.date().isAfter(now.atZone(zone).toLocalDate().plusYears(1))) throw new BadRequestException("Meetings can be scheduled at most one year ahead.");
  if(!"IN_PERSON".equals(in.type())&&in.location().isBlank()) throw new BadRequestException("Virtual and hybrid meetings need a meeting link.");
  return new Window(start,end);
 }
 public static String status(Meeting m,Instant now){
  if("CANCELLED".equals(m.getStatus())) return "CANCELLED";
  if(!m.getEndsAt().isAfter(now)) return "COMPLETED";
  return m.getStartsAt().isAfter(now)?"SCHEDULED":"IN_PROGRESS";
 }
 public static boolean overlaps(Instant aStart,Instant aEnd,Instant bStart,Instant bEnd){return aStart.isBefore(bEnd)&&aEnd.isAfter(bStart);}
}
