import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { meetingSummaryOptions } from "../api";
import { MeetingList } from "./MeetingList";

export function UpcomingMeetings() {
  const summary = useQuery(meetingSummaryOptions());
  if (summary.isPending)
    return (
      <p role="status" className="py-4 text-sm text-muted-foreground">
        Loading meetings…
      </p>
    );
  if (summary.isError)
    return (
      <p role="alert" className="py-4 text-sm text-destructive">
        {summary.error.message}
      </p>
    );
  return (
    <div>
      <MeetingList
        meetings={summary.data.next}
        timezone={summary.data.timezone}
        empty="No upcoming meetings."
      />
      <Link to="/time/meetings" className="text-xs text-primary underline-offset-4 hover:underline">
        Open meetings
      </Link>
    </div>
  );
}
