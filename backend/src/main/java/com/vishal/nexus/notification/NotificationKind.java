package com.vishal.nexus.notification;
/** Preference group a notification belongs to; SECURITY/ADMIN notices are always delivered. */
public enum NotificationKind {
 WORK("WORK"),MEETING("MEETING"),REMINDER("MEETING"),ATTENDANCE("ATTENDANCE"),SYSTEM("SYSTEM"),SECURITY("SYSTEM");
 public final String category;
 NotificationKind(String category){this.category=category;}
 public boolean enabledBy(NotificationPreference p){
  return switch(this){case WORK->p.isWork();case MEETING->p.isMeetings();case REMINDER->p.isReminders();case ATTENDANCE->p.isAttendance();case SYSTEM->p.isSystemUpdates();case SECURITY->true;};}
}
