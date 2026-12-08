import {
  addDays,
  addMonths,
  addWeeks,
  endOfMonth,
  endOfWeek,
  startOfMonth,
  startOfWeek,
} from "date-fns";

export type CalendarView = "day" | "week" | "month";

/** Display dates only. Organization timestamps must come from the backend later. */
export function calendarDays(date: Date, view: CalendarView): Date[] {
  if (view === "day") return [date];
  const first = startOfWeek(view === "month" ? startOfMonth(date) : date, { weekStartsOn: 1 });
  const last = endOfWeek(view === "month" ? endOfMonth(date) : date, { weekStartsOn: 1 });
  const days: Date[] = [];
  for (let day = first; day <= last; day = addDays(day, 1)) days.push(day);
  return days;
}

export function moveCalendar(date: Date, view: CalendarView, direction: -1 | 1): Date {
  if (view === "month") return addMonths(date, direction);
  if (view === "week") return addWeeks(date, direction);
  return addDays(date, direction);
}
