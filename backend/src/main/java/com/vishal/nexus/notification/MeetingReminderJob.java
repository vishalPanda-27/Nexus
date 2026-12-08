package com.vishal.nexus.notification;
import com.vishal.nexus.attendance.AttendanceSettings;
import com.vishal.nexus.meeting.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
/** Sends one reminder per person per meeting start; the unique dedupe key keeps reruns and restarts idempotent. */
@Component
public class MeetingReminderJob {
 private final MeetingRepository meetings;private final MeetingParticipantRepository participants;private final NotificationService notifications;private final AttendanceSettings settings;private final long leadMinutes;
 public MeetingReminderJob(MeetingRepository meetings,MeetingParticipantRepository participants,NotificationService notifications,AttendanceSettings settings,@Value("${nexus.notifications.reminder-lead-minutes:15}") long leadMinutes){
  this.meetings=meetings;this.participants=participants;this.notifications=notifications;this.settings=settings;this.leadMinutes=leadMinutes;}
 @Scheduled(fixedDelayString="${nexus.notifications.reminder-interval-ms:60000}",initialDelay=30_000)
 @Transactional
 public int run(){
  var now=settings.clock().instant();var f=DateTimeFormatter.ofPattern("HH:mm").withZone(settings.zone());int sent=0;
  for(var m:meetings.startingBetween(now,now.plus(Duration.ofMinutes(leadMinutes)))){
   var people=new java.util.LinkedHashSet<String>();people.add(m.getOrganizerId());
   participants.findByMeetingId(m.getId()).stream().filter(p->!"DECLINED".equals(p.getResponse())).forEach(p->people.add(p.getUserId()));
   for(var u:people)if(notifications.notify(u,NotificationKind.REMINDER,"MEETING_REMINDER","Starting soon: "+m.getTitle(),"Begins at "+f.format(m.getStartsAt())+" · "+m.getLocation(),"/time/meetings","reminder:"+m.getId()+":"+u+":"+m.getStartsAt().toEpochMilli()))sent++;}
  return sent;}
}
