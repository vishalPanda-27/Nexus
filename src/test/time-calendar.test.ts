import { describe, expect, it } from "vitest";
import { format } from "date-fns";
import { calendarDays, moveCalendar } from "@/features/time/utils/calendar";

describe("Time calendar date navigation", () => {
  it("shows exactly the selected day in day view", () => {
    expect(
      calendarDays(new Date(2026, 10, 14), "day").map((date) => format(date, "yyyy-MM-dd")),
    ).toEqual(["2026-11-14"]);
  });
  it("shows a full Monday-to-Sunday week", () => {
    const days = calendarDays(new Date(2026, 10, 14), "week");
    expect(days).toHaveLength(7);
    expect(format(days[0] ?? new Date(0), "yyyy-MM-dd")).toBe("2026-11-09");
    expect(format(days[6] ?? new Date(0), "yyyy-MM-dd")).toBe("2026-11-15");
  });
  it("includes every November day and complete boundary weeks", () => {
    const days = calendarDays(new Date(2026, 10, 14), "month");
    expect(days).toHaveLength(42);
    expect(days.filter((date) => date.getMonth() === 10)).toHaveLength(30);
    expect(format(days[0] ?? new Date(0), "yyyy-MM-dd")).toBe("2026-10-26");
    expect(format(days.at(-1) ?? new Date(0), "yyyy-MM-dd")).toBe("2026-12-06");
  });
  it.each([
    ["day", "2026-11-15"],
    ["week", "2026-11-21"],
    ["month", "2026-12-14"],
  ] as const)("moves %s forward", (view, expected) => {
    expect(format(moveCalendar(new Date(2026, 10, 14), view, 1), "yyyy-MM-dd")).toBe(expected);
  });
  it("moves January back across the year boundary", () => {
    expect(format(moveCalendar(new Date(2027, 0, 14), "month", -1), "yyyy-MM-dd")).toBe(
      "2026-12-14",
    );
  });
});
