import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { Skeleton } from "@/components/ui/skeleton";
import { projectsOptions, tasksOptions } from "../api";
import { workMetrics } from "../board";
import { TASK_LABEL } from "../contracts";
import { WorkState } from "../components/WorkState";

export function WorkOverviewPage() {
  const tasks = useQuery(tasksOptions());
  const projects = useQuery(projectsOptions());
  if (tasks.isPending || projects.isPending) return <Skeleton className="h-48" />;
  if (tasks.error || projects.error)
    return (
      <WorkState title="Work could not load">
        {tasks.error?.message ?? projects.error?.message}
      </WorkState>
    );
  const data = tasks.data ?? [];
  const metrics = workMetrics(data);
  const deadlines = data
    .filter((t) => t.task.dueDate && t.task.status !== "COMPLETED")
    .sort((a, b) => (a.task.dueDate ?? "").localeCompare(b.task.dueDate ?? ""))
    .slice(0, 6);
  const recent = [...data]
    .sort((a, b) => b.task.updatedAt.localeCompare(a.task.updatedAt))
    .slice(0, 6);
  return (
    <div className="space-y-7">
      <dl className="grid grid-cols-2 gap-5 border-b border-border pb-6 lg:grid-cols-4">
        {[
          ["Open tasks", metrics.open],
          ["Awaiting review", metrics.review],
          ["Approved", metrics.approved],
          ["In locked stages", metrics.locked],
        ].map(([label, value]) => (
          <div key={label}>
            <dt className="font-mono text-xs uppercase text-muted-foreground">{label}</dt>
            <dd className="mt-2 font-display text-3xl font-semibold text-foreground">{value}</dd>
          </div>
        ))}
      </dl>
      <section className="space-y-3">
        <div className="flex justify-between">
          <h2 className="font-display text-lg font-semibold">Project progress</h2>
          <Link to="/work/projects" className="text-sm text-primary hover:underline">
            All projects
          </Link>
        </div>
        {!projects.data?.length ? (
          <WorkState title="No projects yet" />
        ) : (
          <div className="grid gap-3 md:grid-cols-2">
            {projects.data.slice(0, 6).map((p) => (
              <Link
                key={p.id}
                to="/work/projects/$projectId"
                params={{ projectId: p.id }}
                className="min-w-0 border border-border bg-card p-4 hover:border-primary"
              >
                <h3 className="break-words font-display font-semibold">{p.title}</h3>
                <p className="mt-1 text-sm text-muted-foreground">
                  {p.currentStage ?? (p.status === "COMPLETED" ? "Complete" : "No active stage")} ·{" "}
                  {p.completedTasks}/{p.totalTasks} approved
                </p>
                <div
                  className="mt-3 flex gap-1"
                  aria-label={`${p.completedStages} of ${p.totalStages} stages complete`}
                >
                  {Array.from({ length: p.totalStages }, (_, i) => (
                    <span
                      key={i}
                      className={`h-1 flex-1 ${i < p.completedStages ? "bg-primary" : "bg-secondary"}`}
                    />
                  ))}
                </div>
              </Link>
            ))}
          </div>
        )}
      </section>
      <div className="grid gap-7 lg:grid-cols-2">
        <section>
          <h2 className="mb-3 font-display text-lg font-semibold">Upcoming deadlines</h2>
          {!deadlines.length ? (
            <WorkState title="No open deadlines" />
          ) : (
            <ul>
              {deadlines.map((t) => (
                <li
                  key={t.task.id}
                  className="flex flex-wrap justify-between gap-2 border-b border-border py-3"
                >
                  <Link
                    to="/work/projects/$projectId"
                    params={{ projectId: t.projectId }}
                    className="min-w-0 break-words text-sm hover:text-primary"
                  >
                    {t.task.title}
                    <span className="block text-xs text-muted-foreground">
                      {t.projectTitle} · {t.stageName}
                    </span>
                  </Link>
                  <span className="font-mono text-xs text-primary">{t.task.dueDate}</span>
                </li>
              ))}
            </ul>
          )}
        </section>
        <section>
          <h2 className="mb-3 font-display text-lg font-semibold">Recently updated tasks</h2>
          {!recent.length ? (
            <WorkState title="No task activity yet" />
          ) : (
            <ul>
              {recent.map((t) => (
                <li
                  key={t.task.id}
                  className="flex flex-wrap justify-between gap-2 border-b border-border py-3"
                >
                  <Link
                    to="/work/projects/$projectId"
                    params={{ projectId: t.projectId }}
                    className="min-w-0 break-words text-sm hover:text-primary"
                  >
                    {t.task.title}
                    <span className="block text-xs text-muted-foreground">
                      {t.projectTitle} · {new Date(t.task.updatedAt).toLocaleString()}
                    </span>
                  </Link>
                  <span className="text-xs text-muted-foreground">{TASK_LABEL[t.task.status]}</span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </div>
  );
}
