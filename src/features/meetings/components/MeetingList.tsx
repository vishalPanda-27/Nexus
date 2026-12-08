import { Badge } from "@/components/ui/badge";
import { label, zonedDate, zonedTime, type MeetingItem } from "../contracts";

export function MeetingList({
  meetings,
  timezone,
  onSelect,
  empty = "No meetings.",
}: {
  meetings: MeetingItem[];
  timezone: string;
  onSelect?: (id: string) => void;
  empty?: string;
}) {
  if (meetings.length === 0) return <p className="py-4 text-sm text-muted-foreground">{empty}</p>;
  return (
    <ul className="divide-y divide-border">
      {meetings.map((m) => (
        <li key={m.id}>
          <button
            type="button"
            onClick={() => onSelect?.(m.id)}
            className="flex w-full flex-wrap items-center justify-between gap-3 py-3 text-left hover:bg-muted/40 focus-visible:outline focus-visible:outline-2 focus-visible:outline-ring"
          >
            <span className="min-w-0">
              <span className="block truncate font-medium">{m.title}</span>
              <span className="font-mono text-xs text-muted-foreground">
                {zonedDate(m.startsAt, timezone)} · {zonedTime(m.startsAt, timezone)}–
                {zonedTime(m.endsAt, timezone)} · {m.organizer.name}
              </span>
            </span>
            <span className="flex gap-2">
              {m.myResponse && m.myResponse !== "ORGANIZER" && (
                <Badge variant="outline">{label(m.myResponse)}</Badge>
              )}
              <Badge variant={m.status === "CANCELLED" ? "destructive" : "secondary"}>
                {label(m.status)}
              </Badge>
            </span>
          </button>
        </li>
      ))}
    </ul>
  );
}
