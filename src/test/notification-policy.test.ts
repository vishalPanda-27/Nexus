import { describe, expect, it } from "vitest";
import { pollInterval, safeLink, notificationFilters } from "@/features/notifications/contracts";

describe("notification rules", () => {
  it("polls every 30 seconds only while the live stream is down", () => {
    expect(pollInterval(false)).toBe(30_000);
    expect(pollInterval(true)).toBe(false);
  });
  it("follows only in-app links", () => {
    expect(safeLink("/time/meetings")).toBe("/time/meetings");
    expect(safeLink("https://evil.example")).toBeNull();
    expect(safeLink("//evil.example")).toBeNull();
    expect(safeLink("javascript:alert(1)")).toBeNull();
  });
  it("includes work alongside existing notification filters", () => {
    expect(notificationFilters.map((f) => f.value)).toEqual([
      "ALL",
      "UNREAD",
      "MEETING",
      "ATTENDANCE",
      "WORK",
      "SYSTEM",
    ]);
  });
});
