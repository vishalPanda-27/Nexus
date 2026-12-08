export type AttendanceState = "NOT_STARTED" | "WORKING" | "ON_BREAK" | "COMPLETED";
export type AttendanceAction = "check-in" | "check-out" | "breaks/start" | "breaks/end";
export interface BreakRecord {
  id: string;
  startAt: string;
  endAt: string | null;
  seconds: number;
}
export interface AttendanceRecord {
  id: string;
  userId: string;
  workDate: string;
  timezone: string;
  status: AttendanceState;
  checkIn: string;
  checkOut: string | null;
  workedSeconds: number;
  breakSeconds: number;
  remainingSeconds: number;
  breaks: BreakRecord[];
}
export interface AttendanceStatus {
  date: string;
  timezone: string;
  serverNow: string;
  status: AttendanceState;
  session: AttendanceRecord | null;
}
export interface AttendanceHistory {
  content: AttendanceRecord[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export interface AttendanceSummary {
  period: string;
  from: string;
  to: string;
  timezone: string;
  workedSeconds: number;
  breakSeconds: number;
  recordedDays: number;
  records: AttendanceRecord[];
}
export const stateLabels: Record<AttendanceState, string> = {
  NOT_STARTED: "Not Started",
  WORKING: "Working",
  ON_BREAK: "On Break",
  COMPLETED: "Completed",
};
export function allowedActions(state: AttendanceState): AttendanceAction[] {
  switch (state) {
    case "NOT_STARTED":
      return ["check-in"];
    case "WORKING":
      return ["breaks/start", "check-out"];
    case "ON_BREAK":
      return ["breaks/end"];
    case "COMPLETED":
      return [];
  }
}
export function duration(seconds: number) {
  const total = Math.max(0, Math.floor(seconds));
  return `${Math.floor(total / 3600)}h ${Math.floor((total % 3600) / 60)}m ${total % 60}s`;
}
export function timestamp(value: string | null, timezone: string) {
  return value
    ? new Intl.DateTimeFormat("en-GB", {
        timeZone: timezone,
        dateStyle: "medium",
        timeStyle: "medium",
      }).format(new Date(value))
    : "—";
}
