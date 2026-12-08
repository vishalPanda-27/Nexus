package com.vishal.nexus.notification;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class NotificationKindTest {
 @Test void preferencesControlOptionalKindsOnly(){
  var p=new NotificationPreference();p.setMeetings(false);p.setAttendance(false);p.setReminders(false);p.setSystemUpdates(false);
  assertFalse(NotificationKind.MEETING.enabledBy(p));assertFalse(NotificationKind.REMINDER.enabledBy(p));
  assertFalse(NotificationKind.ATTENDANCE.enabledBy(p));assertFalse(NotificationKind.SYSTEM.enabledBy(p));
  assertTrue(NotificationKind.SECURITY.enabledBy(p));}
 @Test void remindersFileUnderMeetingsAndSecurityUnderSystem(){
  assertEquals("MEETING",NotificationKind.REMINDER.category);assertEquals("SYSTEM",NotificationKind.SECURITY.category);}
}
