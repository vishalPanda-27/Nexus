package com.vishal.nexus.availability;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.List;
public final class AvailabilityDtos {
 private AvailabilityDtos() {}
 public record EntryInput(@NotNull LocalDate date,@NotNull LocalTime startTime,@NotNull LocalTime endTime,
   @NotBlank @Pattern(regexp="AVAILABLE|UNAVAILABLE|REMOTE|LEAVE") String status,@NotNull @Size(max=1000) String remarks) {}
 public record Entry(String id,LocalDate date,LocalTime startTime,LocalTime endTime,String status,String remarks,String timezone,Instant updatedAt) {}
 public record Calendar(LocalDate today,String timezone,List<Entry> entries) {}
 public record CorrectionInput(@NotNull Instant checkIn,@NotNull Instant checkOut,@NotBlank @Size(max=1000) String reason) {}
 public record Decision(@NotBlank @Pattern(regexp="APPROVED|REJECTED") String status,@NotBlank @Size(max=1000) String note) {}
 public record Correction(String id,String userId,String sessionId,Instant checkIn,Instant checkOut,Instant originalIn,Instant originalOut,
   String reason,String status,Instant createdAt,Instant reviewedAt,String reviewerId,String decisionNote) {}
 public record Corrections(List<Correction> content,int page,int size,long totalElements,int totalPages) {}
}
