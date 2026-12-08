package com.vishal.nexus.availability;
public final class AvailabilityMapper {
 private AvailabilityMapper() {}
 public static AvailabilityDtos.Entry entry(AvailabilityEntry e) {
  return new AvailabilityDtos.Entry(e.getId(),e.getWorkDate(),e.getStartTime(),e.getEndTime(),e.getStatus(),e.getRemarks(),e.getZoneId(),e.getUpdatedAt());
 }
 public static AvailabilityDtos.Correction correction(AttendanceCorrection c) {
  return new AvailabilityDtos.Correction(c.getId(),c.getUserId(),c.getSessionId(),c.getProposedIn(),c.getProposedOut(),c.getOriginalIn(),c.getOriginalOut(),c.getReason(),c.getStatus(),c.getCreatedAt(),c.getReviewedAt(),c.getReviewerId(),c.getDecisionNote());
 }
}
