export type MeetingType = "IN_PERSON" | "VIRTUAL" | "HYBRID";
export type MeetingResponse = "PENDING" | "ACCEPTED" | "DECLINED" | "TENTATIVE";
export type MeetingStatus = "SCHEDULED" | "IN_PROGRESS" | "COMPLETED" | "CANCELLED";
export interface Person {
  id: string;
  name: string;
}
export interface MeetingItem {
  id: string;
  title: string;
  startsAt: string;
  endsAt: string;
  type: MeetingType;
  location: string;
  status: MeetingStatus;
  organizer: Person;
  myResponse: MeetingResponse | "ORGANIZER" | null;
  canManage: boolean;
  responses: { pending: number; accepted: number; declined: number; tentative: number };
}
export interface MeetingDetail {
  meeting: MeetingItem;
  agenda: string;
  participants: {
    id: string;
    name: string;
    response: MeetingResponse;
    respondedAt: string | null;
  }[];
  history: { action: string; actor: string; detail: string; at: string }[];
}
export interface MeetingCalendar {
  today: string;
  timezone: string;
  meetings: MeetingItem[];
}
export interface MeetingSummary {
  today: string;
  timezone: string;
  todayCount: number;
  upcoming: number;
  pendingInvitations: number;
  awaitingConfirmation: number;
  recentlyCompleted: number;
  next: MeetingItem[];
}
export interface MeetingPage {
  items: MeetingItem[];
  page: number;
  size: number;
  total: number;
  timezone: string;
}
export interface Conflict {
  userId: string;
  name: string;
  startsAt: string;
  endsAt: string;
}
export interface DirectoryPerson extends Person {
  email: string;
}
export interface MeetingInput {
  title: string;
  agenda: string;
  date: string;
  startTime: string;
  endTime: string;
  type: MeetingType;
  location: string;
  participantIds: string[];
}

/** Client-side mirror of the server scheduling rules; the server remains authoritative. */
export function meetingError(input: MeetingInput, today: string, nowTime?: string): string | null {
  if (!input.title.trim()) return "Enter a meeting title.";
  if (input.title.length > 160) return "Titles can be at most 160 characters.";
  if (!input.date || !input.startTime || !input.endTime)
    return "Choose a date, start and end time.";
  if (input.endTime <= input.startTime) return "End time must be after start time.";
  const minutes = (t: string) => Number(t.slice(0, 2)) * 60 + Number(t.slice(3, 5));
  if (minutes(input.endTime) - minutes(input.startTime) > 720)
    return "Meetings can last at most 12 hours.";
  if (input.date < today || (input.date === today && nowTime && input.startTime <= nowTime))
    return "Meetings must start in the future.";
  if (input.type !== "IN_PERSON" && !input.location.trim())
    return "Virtual and hybrid meetings need a meeting link.";
  if (input.participantIds.length > 50) return "Invite at most 50 participants.";
  return null;
}

export function zonedDate(instant: string, timezone: string) {
  return new Intl.DateTimeFormat("en-CA", { timeZone: timezone }).format(new Date(instant));
}
export function zonedTime(instant: string, timezone: string) {
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: timezone,
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
  }).format(new Date(instant));
}
export const label = (value: string) => value.toLowerCase().replace("_", " ");
