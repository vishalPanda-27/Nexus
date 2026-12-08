import { describe, expect, it } from "vitest";
import { allowedActions, duration } from "@/features/time/attendance/contracts";

describe("attendance action policy", () => {
  it("permits only check in before a session", () =>
    expect(allowedActions("NOT_STARTED")).toEqual(["check-in"]));
  it("permits break start and checkout only while working", () =>
    expect(allowedActions("WORKING")).toEqual(["breaks/start", "check-out"]));
  it("requires ending a break before checkout", () =>
    expect(allowedActions("ON_BREAK")).toEqual(["breaks/end"]));
  it("prevents a second check in on a completed day", () =>
    expect(allowedActions("COMPLETED")).toEqual([]));
  it("preserves server duration seconds", () => expect(duration(3661)).toBe("1h 1m 1s"));
});
