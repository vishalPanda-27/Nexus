package com.vishal.nexus.availability;
import com.vishal.nexus.attendance.*;
import com.vishal.nexus.exceptions.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AvailabilityService {
 private final com.vishal.nexus.notification.NotificationService notifications;
 private final AvailabilityRepository entries; private final CorrectionRepository corrections;
 private final AttendanceRepository attendance; private final AttendanceOwnerRepository owners; private final AttendanceSettings settings;
 public AvailabilityService(AvailabilityRepository entries,CorrectionRepository corrections,AttendanceRepository attendance,AttendanceOwnerRepository owners,AttendanceSettings settings,com.vishal.nexus.notification.NotificationService notifications) {
  this.notifications=notifications;
  this.entries=entries;this.corrections=corrections;this.attendance=attendance;this.owners=owners;this.settings=settings;
 }
 private LocalDate today() {return settings.clock().instant().atZone(settings.zone()).toLocalDate();}
 private void lock(String owner) {owners.lockOwner(owner).orElseThrow(()->new NexusException(HttpStatus.UNAUTHORIZED,"UNAUTHORIZED","Account not found"));}
 private NexusException conflict(String message) {return new NexusException(HttpStatus.CONFLICT,"AVAILABILITY_STATE",message);}
 private NexusException missing() {return new NexusException(HttpStatus.NOT_FOUND,"NOT_FOUND","Record not found");}
 @Transactional(readOnly=true)
 public AvailabilityDtos.Calendar calendar(String owner,LocalDate from,LocalDate to) {
  if(from.isAfter(to)||ChronoUnit.DAYS.between(from,to)>366) throw new BadRequestException("Use an ordered range of at most 366 days.");
  return new AvailabilityDtos.Calendar(today(),settings.zone().getId(),entries.findByUserIdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc(owner,from,to).stream().map(AvailabilityMapper::entry).toList());
 }
 @Transactional
 public AvailabilityDtos.Entry save(String owner,String id,AvailabilityDtos.EntryInput input) {
  lock(owner);AvailabilityPolicy.entry(today(),input,id!=null);
  var e=id==null ? new AvailabilityEntry() : entries.findByIdAndUserId(id,owner).orElseThrow(this::missing);
  if(id!=null && !e.getWorkDate().isAfter(today())) throw new BadRequestException("Only future entries can be edited.");
  boolean overlap=entries.findByUserIdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc(owner,input.date(),input.date()).stream()
    .anyMatch(other->!Objects.equals(other.getId(),id)&&other.getStartTime().isBefore(input.endTime())&&other.getEndTime().isAfter(input.startTime()));
  if(overlap) throw conflict("This availability overlaps an existing entry.");
  if(id==null)e.setId(UUID.randomUUID().toString());e.setUserId(owner);e.setWorkDate(input.date());e.setStartTime(input.startTime());e.setEndTime(input.endTime());
  e.setStatus(input.status());e.setRemarks(input.remarks());e.setZoneId(settings.zone().getId());e.setUpdatedAt(settings.clock().instant());
  return AvailabilityMapper.entry(entries.saveAndFlush(e));
 }
 @Transactional
 public AvailabilityDtos.Correction submit(String owner,AvailabilityDtos.CorrectionInput input) {
  lock(owner);var session=attendance.findByUserIdAndWorkDate(owner,today().minusDays(1)).orElseThrow(this::missing);
  if(session.getCheckOut()==null)throw conflict("Complete the attendance session before requesting a correction.");
  if(corrections.existsBySessionIdAndStatus(session.getId(),"PENDING"))throw conflict("A correction is already awaiting review.");
  validateSession(session,input.checkIn(),input.checkOut());
  var c=new AttendanceCorrection();c.setId(UUID.randomUUID().toString());c.setUserId(owner);c.setSessionId(session.getId());
  c.setOriginalIn(session.getCheckIn());c.setOriginalOut(session.getCheckOut());c.setProposedIn(input.checkIn());c.setProposedOut(input.checkOut());
  c.setReason(input.reason());c.setStatus("PENDING");c.setCreatedAt(settings.clock().instant());
  return AvailabilityMapper.correction(corrections.saveAndFlush(c));
 }
 private void validateSession(AttendanceSession session,Instant start,Instant end) {
  AvailabilityPolicy.correction(session.getWorkDate(),ZoneId.of(session.getZoneId()),settings.clock().instant(),start,end);
  for(var b:session.getBreaks()) if(b.getEndAt()==null||b.getStartAt().isBefore(start)||b.getEndAt().isAfter(end)) throw conflict("Existing breaks must remain inside corrected attendance times.");
  boolean overlap=attendance.findByUserIdAndWorkDateBetween(session.getUserId(),session.getWorkDate().minusDays(1),session.getWorkDate().plusDays(1)).stream()
    .anyMatch(s->!s.getId().equals(session.getId())&&s.getCheckIn().isBefore(end)&&(s.getCheckOut()==null||s.getCheckOut().isAfter(start)));
  if(overlap)throw conflict("Correction overlaps another attendance session.");
 }
 @Transactional(readOnly=true)
 public AvailabilityDtos.Corrections list(String owner,boolean pending,int page,int size) {
  if(page<0||size<1||size>100)throw new BadRequestException("Page must be nonnegative and size between 1 and 100.");
  var p=PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"),Sort.Order.desc("id")));
  var result=pending ? corrections.findByStatus("PENDING",p) : corrections.findByUserId(owner,p);
  return new AvailabilityDtos.Corrections(result.getContent().stream().map(AvailabilityMapper::correction).toList(),page,size,result.getTotalElements(),result.getTotalPages());
 }
 @Transactional
 public AvailabilityDtos.Correction review(String reviewer,String id,AvailabilityDtos.Decision input) {
  // All correction writes serialize on the attendance owner, including two concurrent reviewers.
  String owner=corrections.ownerOf(id).orElseThrow(this::missing);lock(owner);
  var c=corrections.lockCorrection(id).orElseThrow(this::missing);
  if(reviewer.equals(owner))throw new NexusException(HttpStatus.FORBIDDEN,"FORBIDDEN","You cannot review your own correction.");
  if(!c.getStatus().equals("PENDING"))throw conflict("This correction has already been reviewed.");
  var s=attendance.findById(c.getSessionId()).orElseThrow(this::missing);
  if(input.status().equals("APPROVED")) {
   if(!Objects.equals(s.getCheckIn(),c.getOriginalIn())||!Objects.equals(s.getCheckOut(),c.getOriginalOut()))throw conflict("Attendance changed since this request. Reject it and request a new correction.");
   validateSession(s,c.getProposedIn(),c.getProposedOut());s.setCheckIn(c.getProposedIn());s.setCheckOut(c.getProposedOut());attendance.saveAndFlush(s);
  }
  c.setStatus(input.status());c.setReviewerId(reviewer);c.setReviewedAt(settings.clock().instant());c.setDecisionNote(input.note());
  var ok=input.status().equals("APPROVED");
  notifications.notify(owner,com.vishal.nexus.notification.NotificationKind.ATTENDANCE,ok?"CORRECTION_APPROVED":"CORRECTION_REJECTED",ok?"Attendance correction approved":"Attendance correction rejected",
   (ok?"Your attendance times were updated.":"Your attendance times were not changed.")+(input.note()==null||input.note().isBlank()?"":" Note: "+input.note().trim()),"/time/my-time",null);
  return AvailabilityMapper.correction(corrections.saveAndFlush(c));
 }
}
