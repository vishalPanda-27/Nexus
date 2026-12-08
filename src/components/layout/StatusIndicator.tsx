import { useQuery } from "@tanstack/react-query";

import { healthQueryOptions } from "@/api/health";
import { cn } from "@/lib/utils";

/** Live backend + database status from GET /api/v1/health. */
export function StatusIndicator({ className }: { className?: string }) {
  const { data, isPending, isError } = useQuery(healthQueryOptions);

  const state = isPending
    ? "checking"
    : isError
      ? "offline"
      : data.database === "UP"
        ? "online"
        : "degraded";
  const label = {
    checking: "Linking",
    online: "System online",
    degraded: "DB offline",
    offline: "API offline",
  }[state];

  return (
    <div
      role="status"
      aria-live="polite"
      className={cn(
        "label-tech inline-flex items-center gap-2 border border-border px-3 py-1.5 text-muted-foreground",
        className,
      )}
    >
      <span
        className={cn(
          "size-1.5 rounded-full",
          state === "online" && "animate-signal bg-primary glow-dot",
          state === "checking" && "animate-signal bg-muted-foreground",
          state === "degraded" && "bg-warning",
          state === "offline" && "bg-destructive",
        )}
      />
      {label}
    </div>
  );
}
