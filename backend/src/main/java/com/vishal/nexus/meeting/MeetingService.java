package com.vishal.nexus.meeting;
import com.vishal.nexus.attendance.*;
import com.vishal.nexus.exceptions.*;
import com.vishal.nexus.notification.*;
import com.vishal.nexus.user.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class MeetingService {
 private final MeetingRepository meetings;private final MeetingParticipantRepository participants;private final MeetingHistoryRepository history;
 private final UserRepository users;private final AttendanceOwnerRepository owners;private final AttendanceSettings settings;private final NotificationService notifications;
 public MeetingService(MeetingRepository meetings,MeetingParticipantRepository participants,MeetingHistoryRepository history,UserRepository users,AttendanceOwnerRepository owners,AttendanceSettings settings,NotificationService notifications){
  this.notifications=notifications;this.meetings=meetings;this.participants=participants;this.history=history;this.users=users;this.owners=owners;this.settings=settings;}
 private Instant now(){return settings.clock().instant();}
 private ZoneId zone(){return settings.zone();}
 private NexusException missing(){return new NexusException(HttpStatus.NOT_FOUND,"NOT_FOUND","Meeting not found");}
 private NexusException state(String m){return new NexusException(HttpStatus.CONFLICT,"MEETING_STATE",m);}
 private Map<String,User> people(Collection<String> ids){return users.findAllById(new HashSet<>(ids)).stream().collect(Collectors.toMap(User::getId,Function.identity()));}
 private boolean isParticipant(Meeting m,String u){return participants.findByMeetingIdAndUserId(m.getId(),u).isPresent();}
 private Meeting readable(String id,String u,boolean admin){var m=meetings.findById(id).orElseThrow(this::missing);if(!admin&&!m.getOrganizerId().equals(u)&&!isParticipant(m,u))throw missing();return m;}
 private Meeting manageable(String id,String u,boolean admin){var m=meetings.lockById(id).orElseThrow(this::missing);
  if(!admin&&!m.getOrganizerId().equals(u)){if(isParticipant(m,u))throw new NexusException(HttpStatus.FORBIDDEN,"FORBIDDEN","Only the organizer or an administrator can manage this meeting.");throw missing();}
  if(!"SCHEDULED".equals(MeetingPolicy.status(m,now())))throw state("Only upcoming meetings can be changed.");return m;}
 private List<MeetingDtos.Item> items(List<Meeting> list,String u,boolean admin){
  if(list.isEmpty())return List.of();
  var parts=participants.findByMeetingIdIn(list.stream().map(Meeting::getId).toList()).stream().collect(Collectors.groupingBy(MeetingParticipant::getMeetingId));
  var names=people(list.stream().map(Meeting::getOrganizerId).toList());var t=now();
  return list.stream().map(m->{var ps=parts.getOrDefault(m.getId(),List.of());var c=new int[4];
   ps.forEach(p->c[List.of("PENDING","ACCEPTED","DECLINED","TENTATIVE").indexOf(p.getResponse())]++);
   String mine=m.getOrganizerId().equals(u)?"ORGANIZER":ps.stream().filter(p->p.getUserId().equals(u)).map(MeetingParticipant::getResponse).findFirst().orElse(null);
   var o=names.get(m.getOrganizerId());var status=MeetingPolicy.status(m,t);
   return new MeetingDtos.Item(m.getId(),m.getTitle(),m.getStartsAt(),m.getEndsAt(),m.getMeetingType(),m.getLocation(),status,
    new MeetingDtos.Person(m.getOrganizerId(),o==null?"Unknown":o.getDisplayName()),mine,
    "SCHEDULED".equals(status)&&(admin||m.getOrganizerId().equals(u)),new MeetingDtos.Counts(c[0],c[1],c[2],c[3]));}).toList();}
 private void record(String meeting,String actor,String action,String detail){var h=new MeetingHistory();h.setId(UUID.randomUUID().toString());h.setMeetingId(meeting);h.setActorId(actor);h.setAction(action);h.setDetail(detail.length()>1000?detail.substring(0,1000):detail);h.setCreatedAt(now());history.save(h);}

 @Transactional(readOnly=true)
 public MeetingDtos.Calendar calendar(String u,boolean admin,LocalDate from,LocalDate to){
  if(from.isAfter(to)||ChronoUnit.DAYS.between(from,to)>366)throw new BadRequestException("Use an ordered range of at most 366 days.");
  var list=meetings.visibleBetween(u,from.atStartOfDay(zone()).toInstant(),to.plusDays(1).atStartOfDay(zone()).toInstant());
  return new MeetingDtos.Calendar(now().atZone(zone()).toLocalDate(),zone().getId(),items(list,u,admin));}
 @Transactional(readOnly=true)
 public MeetingDtos.Summary summary(String u,boolean admin){
  var t=now();var today=t.atZone(zone()).toLocalDate();
  var all=items(meetings.visibleBetween(u,t.minus(Duration.ofDays(7)),t.plus(Duration.ofDays(366))),u,admin);
  var dayStart=today.atStartOfDay(zone()).toInstant();var dayEnd=today.plusDays(1).atStartOfDay(zone()).toInstant();
  var active=all.stream().filter(i->!"CANCELLED".equals(i.status())).toList();
  var upcoming=active.stream().filter(i->i.startsAt().isAfter(t)).toList();
  return new MeetingDtos.Summary(today,zone().getId(),
   (int)active.stream().filter(i->MeetingPolicy.overlaps(i.startsAt(),i.endsAt(),dayStart,dayEnd)).count(),upcoming.size(),
   (int)upcoming.stream().filter(i->"PENDING".equals(i.myResponse())).count(),
   (int)upcoming.stream().filter(i->"ORGANIZER".equals(i.myResponse())&&i.responses().pending()>0).count(),
   (int)active.stream().filter(i->"COMPLETED".equals(i.status())).count(),
   active.stream().filter(i->i.endsAt().isAfter(t)).limit(5).toList());}
 @Transactional(readOnly=true)
 public MeetingDtos.Page past(String u,boolean admin,int page,int size){
  if(page<0||size<1||size>100)throw new BadRequestException("Invalid page.");
  var p=meetings.visiblePast(u,now(),PageRequest.of(page,size));
  return new MeetingDtos.Page(items(p.getContent(),u,admin),page,size,p.getTotalElements(),zone().getId());}
 @Transactional(readOnly=true)
 public MeetingDtos.Detail detail(String u,boolean admin,String id){
  var m=readable(id,u,admin);var ps=participants.findByMeetingId(id);var hs=history.findByMeetingIdOrderByCreatedAtAsc(id);
  var ids=new ArrayList<String>();ps.forEach(p->ids.add(p.getUserId()));hs.forEach(h->ids.add(h.getActorId()));var names=people(ids);
  Function<String,String> name=x->Optional.ofNullable(names.get(x)).map(User::getDisplayName).orElse("Unknown");
  return new MeetingDtos.Detail(items(List.of(m),u,admin).get(0),m.getAgenda(),
   ps.stream().map(p->new MeetingDtos.Participant(p.getUserId(),name.apply(p.getUserId()),p.getResponse(),p.getRespondedAt())).toList(),
   hs.stream().map(h->new MeetingDtos.HistoryEntry(h.getAction(),name.apply(h.getActorId()),h.getDetail(),h.getCreatedAt())).toList());}
 @Transactional(readOnly=true)
 public List<MeetingDtos.Directory> directory(String u,String q){
  var term=q==null?"":q.trim().toLowerCase(Locale.ROOT);if(term.length()<2)return List.of();
  return users.findAll().stream().filter(x->x.isEnabled()&&x.isVerified()&&!x.getId().equals(u))
   .filter(x->x.getDisplayName().toLowerCase(Locale.ROOT).contains(term)||x.getEmail().toLowerCase(Locale.ROOT).contains(term))
   .sorted(Comparator.comparing(User::getDisplayName)).limit(20).map(x->new MeetingDtos.Directory(x.getId(),x.getDisplayName(),x.getEmail())).toList();}

 private List<String> invitees(String organizer,List<String> ids){
  var set=new LinkedHashSet<>(ids);set.remove(organizer);var found=people(set);
  for(var id:set){var x=found.get(id);if(x==null||!x.isEnabled()||!x.isVerified())throw new BadRequestException("One or more participants are not active accounts.");}
  return List.copyOf(set);}
 private List<MeetingDtos.Conflict> conflicts(String organizer,List<String> invitees,MeetingPolicy.Window w,String exclude){
  var involved=new LinkedHashSet<String>();involved.add(organizer);involved.addAll(invitees);
  var clashes=meetings.overlapping(involved,w.start(),w.end(),exclude==null?"":exclude);if(clashes.isEmpty())return List.of();
  var parts=participants.findByMeetingIdIn(clashes.stream().map(Meeting::getId).toList()).stream().collect(Collectors.groupingBy(MeetingParticipant::getMeetingId));
  var names=people(involved);var out=new ArrayList<MeetingDtos.Conflict>();
  for(var m:clashes){var busy=new LinkedHashSet<String>();if(involved.contains(m.getOrganizerId()))busy.add(m.getOrganizerId());
   parts.getOrDefault(m.getId(),List.of()).stream().filter(p->!"DECLINED".equals(p.getResponse())&&involved.contains(p.getUserId())).forEach(p->busy.add(p.getUserId()));
   busy.forEach(b->out.add(new MeetingDtos.Conflict(b,names.get(b).getDisplayName(),m.getStartsAt(),m.getEndsAt())));}
  return out;}
 /** Locks every involved account in a stable order so concurrent scheduling for shared people serializes.
  * Must run before any plain read in the transaction: InnoDB REPEATABLE READ fixes its snapshot at the first consistent read. */
 private void lockPeople(String organizer,List<String> invitees){var all=new TreeSet<String>(invitees);all.add(organizer);
  if(meetings.lockUsers(all).size()!=all.size())throw new BadRequestException("One or more participants are not active accounts.");}

 @Transactional(readOnly=true)
 public MeetingDtos.ConflictCheck check(String u,boolean admin,String meetingId,MeetingDtos.MeetingInput in){
  String organizer=u;if(meetingId!=null){var m=readable(meetingId,u,admin);organizer=m.getOrganizerId();}
  var w=MeetingPolicy.window(in,zone(),now());return new MeetingDtos.ConflictCheck(conflicts(organizer,invitees(organizer,in.participantIds()),w,meetingId));}
 private void rejectConflicts(List<MeetingDtos.Conflict> c){
  if(c.isEmpty())return;var f=java.time.format.DateTimeFormatter.ofPattern("d MMM HH:mm").withZone(zone());
  throw new NexusException(HttpStatus.CONFLICT,"MEETING_CONFLICT","Scheduling conflict: "+c.stream().map(x->x.name()+" ("+f.format(x.startsAt())+")").distinct().collect(Collectors.joining(", ")));}
 @Transactional
 public MeetingDtos.Detail create(String u,boolean admin,MeetingDtos.MeetingInput in){
  var w=MeetingPolicy.window(in,zone(),now());lockPeople(u,in.participantIds());var inv=invitees(u,in.participantIds());rejectConflicts(conflicts(u,inv,w,null));
  var m=new Meeting();m.setId(UUID.randomUUID().toString());m.setOrganizerId(u);apply(m,in,w);m.setStatus("SCHEDULED");m.setCreatedAt(now());meetings.saveAndFlush(m);
  for(var id:inv)participants.save(participant(m.getId(),id));
  record(m.getId(),u,"CREATED","Scheduled with "+inv.size()+" participant(s).");
  tell(inv,u,"MEETING_INVITED","Meeting invitation: "+m.getTitle(),when(m)+" · "+m.getLocation()+". Please respond.");participants.flush();return detail(u,admin,m.getId());}
 @Transactional
 public MeetingDtos.Detail update(String u,boolean admin,String id,MeetingDtos.MeetingInput in){
  var m=manageable(id,u,admin);var w=MeetingPolicy.window(in,zone(),now());lockPeople(m.getOrganizerId(),in.participantIds());
  var inv=invitees(m.getOrganizerId(),in.participantIds());rejectConflicts(conflicts(m.getOrganizerId(),inv,w,id));
  boolean moved=!m.getStartsAt().equals(w.start())||!m.getEndsAt().equals(w.end());
  var existing=participants.findByMeetingId(id).stream().collect(Collectors.toMap(MeetingParticipant::getUserId,Function.identity()));
  var removed=existing.keySet().stream().filter(x->!inv.contains(x)).toList();var added=inv.stream().filter(x->!existing.containsKey(x)).toList();
  existing.values().stream().filter(p->!inv.contains(p.getUserId())).forEach(participants::delete);
  for(var pid:inv){var p=existing.get(pid);if(p==null)participants.save(participant(id,pid));else if(moved){p.setResponse("PENDING");p.setRespondedAt(null);}}
  apply(m,in,w);meetings.save(m);
  record(id,u,moved?"RESCHEDULED":"UPDATED",moved?"Time changed; responses reset to pending.":"Details updated.");
  var kept=new ArrayList<String>(inv);kept.removeAll(added);if(!u.equals(m.getOrganizerId()))kept.add(m.getOrganizerId());
  tell(added,u,"MEETING_INVITED","Meeting invitation: "+m.getTitle(),when(m)+" · "+m.getLocation()+". Please respond.");
  tell(kept,u,moved?"MEETING_RESCHEDULED":"MEETING_UPDATED",(moved?"Meeting rescheduled: ":"Meeting updated: ")+m.getTitle(),moved?"Now "+when(m)+". Please confirm your response again.":"Details changed for "+when(m)+".");
  tell(removed,u,"MEETING_REMOVED","Removed from meeting: "+m.getTitle(),"You are no longer invited to "+when(m)+".");participants.flush();return detail(u,admin,id);}
 @Transactional
 public MeetingDtos.Detail cancel(String u,boolean admin,String id,MeetingDtos.CancelInput in){
  var m=manageable(id,u,admin);m.setStatus("CANCELLED");m.setCancelledAt(now());m.setUpdatedAt(now());meetings.save(m);
  var notify=new ArrayList<String>();participants.findByMeetingId(id).forEach(x->notify.add(x.getUserId()));notify.add(m.getOrganizerId());
  tell(notify,u,"MEETING_CANCELLED","Meeting cancelled: "+m.getTitle(),when(m)+" will not take place.");
  record(id,u,"CANCELLED",in==null||in.reason()==null||in.reason().isBlank()?"Meeting cancelled.":in.reason().trim());return detail(u,admin,id);}
 @Transactional
 public MeetingDtos.Detail respond(String u,boolean admin,String id,MeetingDtos.ResponseInput in){
  var m=meetings.lockById(id).orElseThrow(this::missing);var p=participants.findByMeetingIdAndUserId(id,u).orElseThrow(this::missing);
  if(!"SCHEDULED".equals(MeetingPolicy.status(m,now())))throw state("Responses are closed for this meeting.");
  if(!in.response().equals(p.getResponse())){p.setResponse(in.response());p.setRespondedAt(now());participants.save(p);record(id,u,"RESPONDED",in.response());
   var who=users.findById(u).map(User::getDisplayName).orElse("A participant");
   tell(List.of(m.getOrganizerId()),u,"MEETING_RESPONSE",who+" responded "+in.response().toLowerCase(Locale.ROOT),m.getTitle()+" · "+when(m));}
  return detail(u,admin,id);}
 private String when(Meeting m){return java.time.format.DateTimeFormatter.ofPattern("EEE d MMM, HH:mm").withZone(zone()).format(m.getStartsAt());}
 private void tell(Collection<String> to,String actor,String type,String title,String body){for(var r:to)if(!r.equals(actor))notifications.notify(r,NotificationKind.MEETING,type,title,body,"/time/meetings",null);}
 private MeetingParticipant participant(String meeting,String user){var p=new MeetingParticipant();p.setId(UUID.randomUUID().toString());p.setMeetingId(meeting);p.setUserId(user);p.setResponse("PENDING");return p;}
 private void apply(Meeting m,MeetingDtos.MeetingInput in,MeetingPolicy.Window w){m.setTitle(in.title().trim());m.setAgenda(in.agenda().trim());m.setStartsAt(w.start());m.setEndsAt(w.end());
  m.setMeetingType(in.type());m.setLocation(in.location().trim());m.setZoneId(zone().getId());m.setUpdatedAt(now());}
}
