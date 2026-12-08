import { useEffect, useRef, useState } from "react";
import { format, isSameDay, isSameMonth, parseISO } from "date-fns";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { cn } from "@/lib/utils";
import { calendarDays, moveCalendar, type CalendarView } from "../utils/calendar";

export function TimeCalendar({
  subject,
  initialView = "month",
  todayDate,
  timezone,
  entries = [],
  onRangeChange,
  connected = false,
  loading = false,
}: {
  subject: string;
  initialView?: CalendarView;
  todayDate?: string | undefined;
  timezone?: string | undefined;
  entries?: { id: string; date: string; label: string; onSelect?: () => void }[];
  onRangeChange?: (from: string, to: string) => void;
  connected?: boolean;
  loading?: boolean;
}) {
  const [date, setDate] = useState(() => new Date());
  const [view, setView] = useState<CalendarView>(initialView);
  const days = calendarDays(date, view);
  const today = todayDate ? parseISO(todayDate) : new Date();
  useEffect(() => {
    if (todayDate) setDate(parseISO(todayDate));
  }, [todayDate]);
  const first = days[0];
  const last = days.at(-1);
  const from = first ? format(first, "yyyy-MM-dd") : "";
  const to = last ? format(last, "yyyy-MM-dd") : "";
  const rangeCallback = useRef(onRangeChange);
  rangeCallback.current = onRangeChange;
  useEffect(() => {
    if (from && to) rangeCallback.current?.(from, to);
  }, [from, to]);
  return (
    <section aria-label={`${subject} calendar`}>
      <div className="flex flex-wrap items-center justify-between gap-4 pb-4">
        <div className="flex items-center gap-2">
          <Button
            size="icon"
            variant="outline"
            aria-label="Previous period"
            title="Previous period"
            onClick={() => setDate(moveCalendar(date, view, -1))}
          >
            <ChevronLeft />
          </Button>
          <h3
            aria-live="polite"
            className="min-w-36 text-center font-display text-base font-medium"
          >
            {format(date, view === "day" ? "d MMM yyyy" : "MMMM yyyy")}
          </h3>
          <Button
            size="icon"
            variant="outline"
            aria-label="Next period"
            title="Next period"
            onClick={() => setDate(moveCalendar(date, view, 1))}
          >
            <ChevronRight />
          </Button>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" size="sm" onClick={() => setDate(today)}>
            Today
          </Button>
          <Tabs
            value={view}
            onValueChange={(value) => {
              if (value === "day" || value === "week" || value === "month") setView(value);
            }}
          >
            <TabsList aria-label="Calendar period">
              {(["day", "week", "month"] as const).map((value) => (
                <TabsTrigger key={value} value={value} className="capitalize">
                  {value}
                </TabsTrigger>
              ))}
            </TabsList>
          </Tabs>
        </div>
      </div>
      <p className="mb-4 text-xs text-muted-foreground">
        {timezone ?? "Device-local dates · Organization timezone pending"}
      </p>
      <div className="overflow-x-auto border border-border">
        <div className={cn(view !== "day" && "min-w-[560px]")}>
          {view !== "day" && (
            <div className="grid grid-cols-7 border-b border-border bg-panel">
              {["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].map((day) => (
                <span
                  key={day}
                  className="py-3 text-center font-mono text-xs text-muted-foreground"
                >
                  {day}
                </span>
              ))}
            </div>
          )}
          <div className={cn("grid", view !== "day" && "grid-cols-7")}>
            {days.map((day) => (
              <div
                key={format(day, "yyyy-MM-dd")}
                className={cn(
                  "border-b border-r border-border p-3",
                  view === "month" ? "min-h-24" : "min-h-64",
                  !isSameMonth(day, date) && view === "month" && "bg-panel text-muted-foreground",
                )}
              >
                <time
                  dateTime={format(day, "yyyy-MM-dd")}
                  className={cn(
                    "inline-flex size-7 items-center justify-center font-mono text-xs",
                    isSameDay(day, today) && "bg-primary text-primary-foreground",
                  )}
                >
                  {format(day, "d")}
                </time>
                <div className="mt-2 space-y-1">
                  {entries
                    .filter((entry) => entry.date === format(day, "yyyy-MM-dd"))
                    .map((entry) => (
                      <Button
                        key={entry.id}
                        variant="ghost"
                        size="sm"
                        className="h-auto w-full justify-start whitespace-normal break-words px-1 py-1 text-left text-xs"
                        onClick={entry.onSelect}
                      >
                        {entry.label}
                      </Button>
                    ))}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
      <p role="status" className="mt-4 flex items-center gap-2 text-xs text-muted-foreground">
        <span className={cn("size-1.5", connected ? "bg-primary" : "bg-warning")} />
        {loading
          ? `Loading ${subject.toLowerCase()}…`
          : connected
            ? `${entries.length} saved entries`
            : `${subject} unavailable · Awaiting backend integration`}
      </p>
    </section>
  );
}
