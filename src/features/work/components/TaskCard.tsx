import { cn } from "@/lib/utils";
import { TASK_LABEL, type WorkTask } from "../contracts";
import { StarRating } from "./StarRating";
import { AssignDialog, ReviewDialog, StartButton, SubmitDialog } from "./WorkDialogs";

export function TaskCard({
  task,
  manage,
  context,
}: {
  task: WorkTask;
  manage?: boolean;
  context?: string;
}) {
  const r = task.latestReview;
  return (
    <article className="border border-border bg-background p-4">
      {context && (
        <p className="font-mono text-[10px] uppercase tracking-widest text-muted-foreground">
          {context}
        </p>
      )}
      <div className="flex flex-wrap items-start justify-between gap-2">
        <h4 className="font-display font-semibold text-foreground">{task.title}</h4>
        <span
          className={cn(
            "border px-2 py-0.5 font-mono text-[10px] uppercase tracking-widest",
            task.status === "COMPLETED"
              ? "border-accent text-foreground"
              : task.status === "SUBMITTED"
                ? "border-primary text-primary"
                : "border-border text-muted-foreground",
          )}
        >
          {TASK_LABEL[task.status]}
        </span>
      </div>
      {task.description && (
        <p className="mt-1 whitespace-pre-wrap text-sm text-muted-foreground">{task.description}</p>
      )}
      <p className="mt-2 text-xs text-muted-foreground">
        Tagged: {task.assignees.map((a) => a.name).join(", ") || "nobody"}
        {task.dueDate && ` · Due ${task.dueDate}`}
      </p>
      {r && (
        <div className="mt-2 flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
          <StarRating value={r.rating} size={12} />{" "}
          {r.decision === "APPROVED" ? "Approved" : "Revision requested"} by {r.reviewer.name}
          {r.feedback && <span className="w-full text-foreground">“{r.feedback}”</span>}
        </div>
      )}
      <div className="mt-3 flex flex-wrap gap-2">
        {task.canWork && (task.status === "TODO" || task.status === "REVISION") && (
          <StartButton task={task} />
        )}
        {task.canWork && <SubmitDialog task={task} />}
        {task.canReview && <ReviewDialog task={task} />}
        {manage && task.status !== "COMPLETED" && <AssignDialog task={task} />}
      </div>
    </article>
  );
}
