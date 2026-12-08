import { describe, expect, it } from "vitest";
import { availabilityError, type AvailabilityInput } from "@/features/time/availability/contracts";
const input: AvailabilityInput = {
  date: "2026-11-15",
  startTime: "09:00",
  endTime: "17:00",
  status: "AVAILABLE",
  remarks: "",
};
describe("availability policy", () => {
  it("permits today submission", () =>
    expect(availabilityError(input, "2026-11-15", false)).toBeNull());
  it("rejects yesterday direct submission", () =>
    expect(
      availabilityError({ ...input, date: "2026-11-14" }, "2026-11-15", false),
    ).not.toBeNull());
  it("rejects today edits", () =>
    expect(availabilityError(input, "2026-11-15", true)).not.toBeNull());
  it("permits tomorrow edits", () =>
    expect(availabilityError({ ...input, date: "2026-11-16" }, "2026-11-15", true)).toBeNull());
  it("rejects unordered times", () =>
    expect(availabilityError({ ...input, endTime: "08:00" }, "2026-11-15", false)).not.toBeNull());
});
