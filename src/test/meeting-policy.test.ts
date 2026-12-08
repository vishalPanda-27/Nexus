import { describe, expect, it } from "vitest";
import {
  meetingError,
  zonedDate,
  zonedTime,
  type MeetingInput,
} from "@/features/meetings/contracts";

const base: MeetingInput = {
  title: "Sync",
  agenda: "",
  date: "2026-11-17",
  startTime: "10:00",
  endTime: "11:00",
  type: "IN_PERSON",
  location: "",
  participantIds: [],
};
describe("meeting scheduling rules", () => {
  it("accepts a valid future meeting", () => expect(meetingError(base, "2026-11-16")).toBeNull());
  it("rejects end before start", () =>
    expect(meetingError({ ...base, endTime: "09:00" }, "2026-11-16")).toMatch(/after start/));
  it("rejects meetings over 12 hours", () =>
    expect(meetingError({ ...base, startTime: "06:00", endTime: "18:30" }, "2026-11-16")).toMatch(
      /12 hours/,
    ));
  it("rejects past dates", () => expect(meetingError(base, "2026-11-18")).toMatch(/future/));
  it("requires a link for virtual meetings", () =>
    expect(meetingError({ ...base, type: "VIRTUAL" }, "2026-11-16")).toMatch(/link/));
  it("limits participants to 50", () =>
    expect(
      meetingError(
        { ...base, participantIds: Array.from({ length: 51 }, (_, i) => String(i)) },
        "2026-11-16",
      ),
    ).toMatch(/50/));
  it("formats instants in the organization timezone", () => {
    expect(zonedDate("2026-11-16T20:00:00Z", "Asia/Kolkata")).toBe("2026-11-17");
    expect(zonedTime("2026-11-16T04:30:00Z", "Asia/Kolkata")).toBe("10:00");
  });
});
