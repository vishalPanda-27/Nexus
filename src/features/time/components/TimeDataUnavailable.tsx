import { Unplug } from "lucide-react";

export function TimeDataUnavailable({
  subject,
  compact = false,
}: {
  subject: string;
  compact?: boolean;
}) {
  return (
    <div
      role="status"
      className={`flex flex-col items-center justify-center gap-3 text-center ${compact ? "min-h-28 py-5" : "min-h-44 py-8"}`}
    >
      <Unplug aria-hidden="true" className="size-5 text-muted-foreground" />
      <p className="text-sm text-muted-foreground">{subject} unavailable</p>
      <p className="max-w-sm text-xs text-muted-foreground">Awaiting backend integration.</p>
    </div>
  );
}
