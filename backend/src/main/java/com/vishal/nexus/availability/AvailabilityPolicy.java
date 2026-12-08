package com.vishal.nexus.availability;
import com.vishal.nexus.exceptions.BadRequestException;
import java.time.*;
public final class AvailabilityPolicy {
 private AvailabilityPolicy() {}
 public static void entry(LocalDate today,AvailabilityDtos.EntryInput input,boolean editing) {
  if(input.date().isBefore(editing ? today.plusDays(1) : today)) throw new BadRequestException(editing ? "Only future entries can be edited." : "Past availability cannot be submitted directly.");
  if(!input.endTime().isAfter(input.startTime())) throw new BadRequestException("End time must follow start time on the same day.");
 }
 public static void correction(LocalDate workDate,ZoneId zone,Instant now,Instant start,Instant end) {
  if(!end.isAfter(start) || end.isAfter(now) || !start.atZone(zone).toLocalDate().equals(workDate) || !end.atZone(zone).toLocalDate().equals(workDate))
   throw new BadRequestException("Correction times must be ordered, in the attendance date and not in the future.");
 }
}
