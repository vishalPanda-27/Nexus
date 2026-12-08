package com.vishal.nexus.notification;
import com.vishal.nexus.attendance.AttendanceSettings;
import com.vishal.nexus.exceptions.*;
import com.vishal.nexus.user.*;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.*;
/** Recipient-scoped notifications. Every read/write is keyed by the JWT subject passed in by controllers. */
@Service
public class NotificationService {
 private final NotificationRepository repo;private final NotificationPreferenceRepository prefs;private final NotificationStreams streams;private final UserRepository users;private final AttendanceSettings settings;
 public NotificationService(NotificationRepository repo,NotificationPreferenceRepository prefs,NotificationStreams streams,UserRepository users,AttendanceSettings settings){
  this.repo=repo;this.prefs=prefs;this.streams=streams;this.users=users;this.settings=settings;}
 private NexusException missing(){return new NexusException(HttpStatus.NOT_FOUND,"NOT_FOUND","Notification not found");}
 private NotificationPreference defaults(String u){var p=new NotificationPreference();p.setUserId(u);p.setUpdatedAt(settings.clock().instant());return p;}

 /** Records a notification inside the caller's transaction and pushes it to open streams after commit. Returns false when preferences suppress it or it was already delivered. */
 @Transactional(propagation=Propagation.MANDATORY)
 public boolean notify(String recipient,NotificationKind kind,String type,String title,String body,String link,String dedupeKey){
  if(kind!=NotificationKind.SECURITY&&!kind.enabledBy(prefs.findById(recipient).orElseGet(()->defaults(recipient))))return false;
  if(dedupeKey!=null&&repo.existsByDedupeKey(dedupeKey))return false;
  var n=new Notification();n.setId(UUID.randomUUID().toString());n.setRecipientId(recipient);n.setCategory(kind.category);n.setKind(type);
  n.setCritical(kind==NotificationKind.SECURITY);n.setTitle(cut(title,160));n.setBody(cut(body,1000));n.setLink(link);n.setDedupeKey(dedupeKey);n.setCreatedAt(settings.clock().instant());
  repo.save(n);var item=NotificationDtos.Item.of(n);
  if(TransactionSynchronizationManager.isSynchronizationActive())
   TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){streams.publish(recipient,item);}});
  return true;}
 private static String cut(String s,int n){return s.length()>n?s.substring(0,n):s;}

 @Transactional(readOnly=true)
 public NotificationDtos.Page list(String u,String filter,int page,int size){
  if(page<0||size<1||size>100)throw new BadRequestException("Invalid page.");
  var f=filter==null?"ALL":filter.toUpperCase(Locale.ROOT);
  if(!List.of("ALL","UNREAD","MEETING","ATTENDANCE","SYSTEM","WORK").contains(f))throw new BadRequestException("Unknown filter.");
  var p=repo.search(u,List.of("MEETING","ATTENDANCE","SYSTEM","WORK").contains(f)?f:null,"UNREAD".equals(f),PageRequest.of(page,size));
  return new NotificationDtos.Page(p.getContent().stream().map(NotificationDtos.Item::of).toList(),page,size,p.getTotalElements(),repo.countByRecipientIdAndReadAtIsNull(u));}
 @Transactional(readOnly=true) public NotificationDtos.UnreadCount unread(String u){return new NotificationDtos.UnreadCount(repo.countByRecipientIdAndReadAtIsNull(u));}
 @Transactional public NotificationDtos.Item markRead(String u,String id){var n=repo.findByIdAndRecipientId(id,u).orElseThrow(this::missing);if(n.getReadAt()==null)n.setReadAt(settings.clock().instant());return NotificationDtos.Item.of(repo.save(n));}
 @Transactional public NotificationDtos.UnreadCount markAllRead(String u){repo.markAllRead(u,settings.clock().instant());return new NotificationDtos.UnreadCount(0);}
 @Transactional public void delete(String u,String id){repo.delete(repo.findByIdAndRecipientId(id,u).orElseThrow(this::missing));}
 @Transactional(readOnly=true) public NotificationDtos.Preferences preferences(String u){return dto(prefs.findById(u).orElseGet(()->defaults(u)));}
 @Transactional public NotificationDtos.Preferences save(String u,NotificationDtos.Preferences in){
  var p=prefs.findById(u).orElseGet(()->defaults(u));if(in.work()!=null)p.setWork(in.work());p.setMeetings(in.meetings());p.setAttendance(in.attendance());p.setReminders(in.reminders());p.setSystemUpdates(in.system());
  p.setUpdatedAt(settings.clock().instant());return dto(prefs.save(p));}
 private static NotificationDtos.Preferences dto(NotificationPreference p){return new NotificationDtos.Preferences(p.isMeetings(),p.isAttendance(),p.isReminders(),p.isSystemUpdates(),p.isWork());}
 @Transactional
 public NotificationDtos.Sent announce(String admin,NotificationDtos.Announcement in){
  var id=UUID.randomUUID().toString();int sent=0;
  for(var u:users.findAll())if(u.isEnabled()&&u.isVerified()&&notify(u.getId(),in.critical()?NotificationKind.SECURITY:NotificationKind.SYSTEM,"ANNOUNCEMENT",in.title().trim(),in.body().trim(),"/notifications","announce:"+id+":"+u.getId()))sent++;
  return new NotificationDtos.Sent(sent);}
}
