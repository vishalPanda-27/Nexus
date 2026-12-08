export type AvailabilityStatus = "AVAILABLE" | "UNAVAILABLE" | "REMOTE" | "LEAVE";
export interface AvailabilityInput {
  date: string;
  startTime: string;
  endTime: string;
  status: AvailabilityStatus;
  remarks: string;
}
export interface AvailabilityEntry extends AvailabilityInput {
  id: string;
  timezone: string;
  updatedAt: string;
}
export interface AvailabilityCalendar {
  today: string;
  timezone: string;
  entries: AvailabilityEntry[];
}
export interface Correction {
  id: string;
  userId: string;
  sessionId: string;
  checkIn: string;
  checkOut: string;
  originalIn: string;
  originalOut: string;
  reason: string;
  status: "PENDING" | "APPROVED" | "REJECTED";
  createdAt: string;
  reviewedAt: string | null;
  reviewerId: string | null;
  decisionNote: string | null;
}
export interface CorrectionPage {
  content: Correction[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export function availabilityError(
  input: AvailabilityInput,
  today: string,
  editing: boolean,
): string | null {
  if (input.date < today || (editing && input.date === today))
    return editing
      ? "Only future entries can be edited."
      : "Past availability cannot be submitted.";
  if (input.endTime <= input.startTime) return "End time must follow start time.";
  if (input.remarks.length > 1000) return "Remarks must not exceed 1000 characters.";
  return null;
}
