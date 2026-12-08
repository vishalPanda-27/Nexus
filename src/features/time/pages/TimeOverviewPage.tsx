import { CalendarClock } from "lucide-react";
import { UpcomingMeetings } from "@/features/meetings/components/UpcomingMeetings";
import { AttendancePanel } from "../components/AttendancePanel";
import { AttendanceSummary } from "../components/AttendanceSummary";
import { AttendanceHistory } from "../components/AttendanceHistory";

export function TimeOverviewPage() {
  return (
    <div className="space-y-10">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="font-mono text-xs uppercase text-primary">Daily overview</p>
          <h2 className="mt-2 font-display text-2xl font-semibold">Overview</h2>
        </div>
      </div>
      <div className="border-y border-border py-6">
        <AttendancePanel />
      </div>
      <section>
        <h3 className="font-display text-lg font-medium">Weekly working hours</h3>
        <AttendanceSummary period="weekly" />
      </section>
      <div className="grid gap-8 lg:grid-cols-2">
        <section className="border-t border-border pt-5">
          <h3 className="flex items-center gap-2 font-display text-lg">
            <CalendarClock className="size-4 text-primary" />
            Upcoming meetings
          </h3>
          <UpcomingMeetings />
        </section>
        <section className="border-t border-border pt-5">
          <h3 className="font-display text-lg">Recent attendance activity</h3>
          <AttendanceHistory compact />
        </section>
      </div>
    </div>
  );
}
