import { CheckCircle2, ChevronRight, Lock, Zap } from "lucide-react";
import { cn } from "@/lib/utils";
import type { WorkStage } from "../contracts";
import { StarRating } from "./StarRating";

/** Flowchart of project stages; later stages stay locked until earlier ones are fully approved. */
export function StageFlow({
  stages,
  selected,
  onSelect,
}: {
  stages: WorkStage[];
  selected?: string | undefined;
  onSelect: (id: string) => void;
}) {
  return (
    <ol
      className="flex flex-col items-stretch gap-2 lg:flex-row lg:items-center lg:overflow-x-auto lg:pb-2"
      aria-label="Project stages"
    >
      {stages.map((s, i) => {
        const pct = s.totalTasks ? Math.round((s.completedTasks / s.totalTasks) * 100) : 0;
        return (
          <li key={s.id} className="flex flex-col items-center gap-2 lg:flex-row">
            <button
              type="button"
              onClick={() => onSelect(s.id)}
              aria-pressed={selected === s.id}
              className={cn(
                "w-full min-w-52 border p-4 text-left transition-colors lg:w-56",
                s.status === "LOCKED" && "border-dashed border-border bg-background opacity-70",
                s.status === "ACTIVE" &&
                  "border-primary bg-card shadow-[0_0_24px_-8px_hsl(var(--primary))]",
                s.status === "COMPLETED" && "border-accent bg-card",
                selected === s.id && "ring-1 ring-primary",
              )}
            >
              <div className="flex items-center justify-between font-mono text-[10px] uppercase tracking-widest">
                <span className="text-muted-foreground">
                  Stage {String(i + 1).padStart(2, "0")}
                </span>
                <span
                  className={cn(
                    "inline-flex items-center gap-1",
                    s.status === "ACTIVE"
                      ? "text-primary"
                      : s.status === "COMPLETED"
                        ? "text-accent-foreground"
                        : "text-muted-foreground",
                  )}
                >
                  {s.status === "LOCKED" ? (
                    <Lock className="h-3 w-3" />
                  ) : s.status === "ACTIVE" ? (
                    <Zap className="h-3 w-3" />
                  ) : (
                    <CheckCircle2 className="h-3 w-3" />
                  )}
                  {s.status === "LOCKED" ? "Locked" : s.status === "ACTIVE" ? "Active" : "Complete"}
                </span>
              </div>
              <p className="mt-2 font-display font-semibold text-foreground">{s.name}</p>
              <p className="mt-1 text-xs text-muted-foreground">
                {s.completedTasks}/{s.totalTasks} tasks approved
              </p>
              <div className="mt-2 h-1 bg-secondary">
                <div className="h-1 bg-primary" style={{ width: `${pct}%` }} />
              </div>
              {s.averageRating != null && (
                <div className="mt-2 flex items-center gap-2 text-xs text-muted-foreground">
                  <StarRating value={Math.round(s.averageRating)} size={12} />
                  {s.averageRating.toFixed(1)}
                </div>
              )}
            </button>
            {i < stages.length - 1 && (
              <ChevronRight
                className="h-5 w-5 rotate-90 text-muted-foreground lg:rotate-0"
                aria-hidden
              />
            )}
          </li>
        );
      })}
    </ol>
  );
}
