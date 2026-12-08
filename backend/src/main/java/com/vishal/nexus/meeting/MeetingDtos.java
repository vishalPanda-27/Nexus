package com.vishal.nexus.meeting;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.List;
public final class MeetingDtos {
 private MeetingDtos(){}
 public record MeetingInput(@NotBlank @Size(max=160) String title,@NotNull @Size(max=4000) String agenda,
  @NotNull LocalDate date,@NotNull LocalTime startTime,@NotNull LocalTime endTime,
  @NotNull @Pattern(regexp="IN_PERSON|VIRTUAL|HYBRID") String type,@NotNull @Size(max=500) String location,
  @NotNull @Size(max=50) List<@NotBlank @Size(max=36) String> participantIds){}
 public record ResponseInput(@NotNull @Pattern(regexp="ACCEPTED|DECLINED|TENTATIVE") String response){}
 public record CancelInput(@Size(max=500) String reason){}
 public record Person(String id,String name){}
 public record Counts(int pending,int accepted,int declined,int tentative){}
 public record Item(String id,String title,Instant startsAt,Instant endsAt,String type,String location,String status,
  Person organizer,String myResponse,boolean canManage,Counts responses){}
 public record Participant(String id,String name,String response,Instant respondedAt){}
 public record HistoryEntry(String action,String actor,String detail,Instant at){}
 public record Detail(Item meeting,String agenda,List<Participant> participants,List<HistoryEntry> history){}
 public record Calendar(LocalDate today,String timezone,List<Item> meetings){}
 public record Summary(LocalDate today,String timezone,int todayCount,int upcoming,int pendingInvitations,int awaitingConfirmation,int recentlyCompleted,List<Item> next){}
 public record Conflict(String userId,String name,Instant startsAt,Instant endsAt){}
 public record ConflictCheck(List<Conflict> conflicts){}
 public record Directory(String id,String name,String email){}
 public record Page(List<Item> items,int page,int size,long total,String timezone){}
}
