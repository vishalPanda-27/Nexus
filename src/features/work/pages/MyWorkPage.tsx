import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { Skeleton } from "@/components/ui/skeleton";
import { myTasksOptions } from "../api";
import { TaskCard } from "../components/TaskCard";
import { WorkState } from "../components/WorkState";

export function MyWorkPage() {
  const q = useQuery(myTasksOptions());
  const open = q.data?.filter((t) => t.task.status !== "COMPLETED") ?? [];
  const done = q.data?.filter((t) => t.task.status === "COMPLETED") ?? [];
  return (
    <section className="space-y-4">
      <div>
        <p className="font-mono text-xs uppercase tracking-widest text-primary">Assignments</p>
        <h2 className="font-display text-lg font-semibold text-foreground">
          Tasks you are tagged on
        </h2>
      </div>
      {q.isLoading && <Skeleton className="h-32" />}
      {q.isError && <WorkState title="Tasks could not load">{q.error.message}</WorkState>}
      {q.data?.length === 0 && (
        <WorkState title="No assignments yet">A manager will tag you on project tasks.</WorkState>
      )}
      <div className="grid gap-3 md:grid-cols-2">
        {open.map((t) => (
          <div key={t.task.id} className="space-y-1">
            <TaskCard
              task={t.task}
              context={`${t.projectTitle} · ${t.stageName}${t.stageStatus === "LOCKED" ? " · Locked" : ""}`}
            />
            <Link
              to="/work/projects/$projectId"
              params={{ projectId: t.projectId }}
              className="text-xs text-primary hover:underline"
            >
              View project flow
            </Link>
          </div>
        ))}
      </div>
      {done.length > 0 && (
        <>
          <h3 className="pt-2 font-display font-semibold text-foreground">Approved</h3>
          <div className="grid gap-3 md:grid-cols-2">
            {done.map((t) => (
              <TaskCard
                key={t.task.id}
                task={t.task}
                context={`${t.projectTitle} · ${t.stageName}`}
              />
            ))}
          </div>
        </>
      )}
    </section>
  );
}
