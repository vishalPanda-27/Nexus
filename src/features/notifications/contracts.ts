export type NotificationCategory = "MEETING" | "ATTENDANCE" | "SYSTEM" | "WORK";
export type NotificationFilter = "ALL" | "UNREAD" | NotificationCategory;
export const notificationFilters: { value: NotificationFilter; label: string }[] = [
  { value: "ALL", label: "All" },
  { value: "UNREAD", label: "Unread" },
  { value: "MEETING", label: "Meetings" },
  { value: "ATTENDANCE", label: "Attendance" },
  { value: "WORK", label: "Work" },
  { value: "SYSTEM", label: "System" },
];
export interface NotificationItem {
  id: string;
  category: NotificationCategory;
  kind: string;
  critical: boolean;
  title: string;
  body: string;
  link: string | null;
  read: boolean;
  createdAt: string;
}
export interface NotificationPage {
  items: NotificationItem[];
  page: number;
  size: number;
  totalElements: number;
  unread: number;
}
export interface NotificationPreferences {
  work: boolean;
  meetings: boolean;
  attendance: boolean;
  reminders: boolean;
  system: boolean;
}
/** Only in-app paths from the server are followed; anything else is ignored. */
export function safeLink(link: string | null): string | null {
  return link && /^\/(?!\/)[\w\-/]*$/.test(link) ? link : null;
}
/** Polling interval used only while the live stream is disconnected. */
export function pollInterval(streamConnected: boolean): number | false {
  return streamConnected ? false : 30_000;
}
