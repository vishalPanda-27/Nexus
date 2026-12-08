import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { format } from "date-fns";
import { CalendarDays, List, Plus, RefreshCw } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { TimeCalendar } from "@/features/time/components/TimeCalendar";
import { meetingCalendarOptions, meetingSummaryOptions } from "../api";
import { zonedDate, zonedTime } from "../contracts";
import { MeetingList } from "../components/MeetingList";
import { MeetingDetailDialog } from "../components/MeetingDetailDialog";
import {
  draftFromDetail,
  MeetingFormDialog,
  type MeetingDraft,
} from "../components/MeetingFormDialog";

export function MeetingsPage() {
  const summary = useQuery(meetingSummaryOptions());
  const [range, setRange] = useState<{ from: string; to: string } | null>(null);
  const [selected, setSelected] = useState<string | null>(null);
  const [draft, setDraft] = useState<MeetingDraft | null>(null);
  const from = range?.from ?? summary.data?.today ?? format(new Date(), "yyyy-MM-dd");
  const to = range?.to ?? from;
  const calendar = useQuery({ ...meetingCalendarOptions(from, to), enabled: !!summary.data });
  const timezone = summary.data?.timezone ?? "UTC";
  const today = summary.data?.today ?? "";
  const stats = summary.data
    ? [
        ["Today’s meetings", summary.data.todayCount],
        ["Upcoming", summary.data.upcoming],
        ["Pending invitations", summary.data.pendingInvitations],
        ["Awaiting confirmation", summary.data.awaitingConfirmation],
        ["Recently completed", summary.data.recentlyCompleted],
      ]
    : null;
  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h2 className="font-display text-2xl font-semibold">Meetings</h2>
        <Button
          disabled={!summary.data}
          onClick={() =>
            setDraft({
              id: null,
              people: [],
              input: {
                title: "",
                agenda: "",
                date: today,
                startTime: "",
                endTime: "",
                type: "IN_PERSON",
                location: "",
                participantIds: [],
              },
            })
          }
        >
          <Plus />
          Create Meeting
        </Button>
      </div>
      {summary.isError && (
        <div role="alert" className="text-sm text-destructive">
          {summary.error.message}
          <Button variant="outline" className="ml-3" onClick={() => void summary.refetch()}>
            <RefreshCw />
            Retry
          </Button>
        </div>
      )}
      <dl className="grid grid-cols-2 gap-5 lg:grid-cols-5">
        {(
          stats ??
          [
            "Today’s meetings",
            "Upcoming",
            "Pending invitations",
            "Awaiting confirmation",
            "Recently completed",
          ].map((l) => [l, null])
        ).map(([l, v]) => (
          <div key={String(l)} className="border-l border-border pl-3">
            <dt className="text-xs text-muted-foreground">{l}</dt>
            <dd className="mt-3 font-mono text-2xl">
              {v ?? <span className="text-muted-foreground">—</span>}
            </dd>
          </div>
        ))}
      </dl>
      <Tabs defaultValue="calendar">
        <TabsList aria-label="Meeting view">
          <TabsTrigger value="calendar">
            <CalendarDays className="mr-2 size-4" />
            Calendar View
          </TabsTrigger>
          <TabsTrigger value="list">
            <List className="mr-2 size-4" />
            List View
          </TabsTrigger>
        </TabsList>
        {calendar.isError && (
          <p role="alert" className="mt-4 text-sm text-destructive">
            {calendar.error.message}
          </p>
        )}
        <TabsContent value="calendar" className="mt-6">
          <TimeCalendar
            subject="Meetings"
            todayDate={summary.data?.today}
            timezone={summary.data?.timezone}
            onRangeChange={(a, b) => setRange({ from: a, to: b })}
            connected={!!calendar.data}
            loading={calendar.isFetching}
            entries={(calendar.data?.meetings ?? []).map((m) => ({
              id: m.id,
              date: zonedDate(m.startsAt, timezone),
              label: `${zonedTime(m.startsAt, timezone)} ${m.title}${m.status === "CANCELLED" ? " (cancelled)" : ""}`,
              onSelect: () => setSelected(m.id),
            }))}
          />
        </TabsContent>
        <TabsContent value="list" className="mt-6">
          {calendar.isFetching && !calendar.data && (
            <p role="status" className="text-sm text-muted-foreground">
              Loading meetings…
            </p>
          )}
          {calendar.data && (
            <MeetingList
              meetings={calendar.data.meetings}
              timezone={timezone}
              onSelect={setSelected}
              empty="No meetings in this period. Change the period in Calendar View."
            />
          )}
        </TabsContent>
      </Tabs>
      <MeetingDetailDialog
        id={selected}
        timezone={timezone}
        onClose={() => setSelected(null)}
        onEdit={(d) => {
          setSelected(null);
          setDraft(draftFromDetail(d, timezone));
        }}
      />
      <MeetingFormDialog
        draft={draft}
        today={today}
        timezone={timezone}
        onClose={() => setDraft(null)}
      />
    </div>
  );
}
