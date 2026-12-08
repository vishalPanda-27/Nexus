import { useQuery } from "@tanstack/react-query";
import { Link, useNavigate } from "@tanstack/react-router";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/contexts/session-context";
import { hasRole } from "@/types/auth";
import { projectsOptions } from "../api";
import { CreateProjectDialog } from "../components/WorkDialogs";
import { WorkState } from "../components/WorkState";

export function WorkProjectsPage() {
  const { user } = useSession();
  const navigate = useNavigate();
  const q = useQuery(projectsOptions());
  const canCreate = !!user && hasRole(user.roles, "MANAGER");
  return (
    <section className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="font-mono text-xs uppercase tracking-widest text-primary">Projects</p>
          <h2 className="font-display text-lg font-semibold text-foreground">
            {canCreate ? "Projects you run or work on" : "Projects you are tagged in"}
          </h2>
        </div>
        {canCreate && (
          <CreateProjectDialog
            onCreated={(id) =>
              void navigate({ to: "/work/projects/$projectId", params: { projectId: id } })
            }
          />
        )}
      </div>
      {q.isLoading && <Skeleton className="h-32" />}
      {q.isError && <WorkState title="Projects could not load">{q.error.message}</WorkState>}
      {q.data?.length === 0 && (
        <WorkState title="No projects yet">
          {canCreate
            ? "Create a project and design its stages."
            : "You will see projects here once a manager tags you on a task."}
        </WorkState>
      )}
      <div className="grid gap-4 md:grid-cols-2">
        {q.data?.map((p) => (
          <Link
            key={p.id}
            to="/work/projects/$projectId"
            params={{ projectId: p.id }}
            className="block border border-border bg-card p-5 hover:border-primary"
          >
            <div className="flex items-center justify-between font-mono text-[10px] uppercase tracking-widest">
              <span className="text-muted-foreground">Lead · {p.manager.name}</span>
              <span className={p.status === "COMPLETED" ? "text-foreground" : "text-primary"}>
                {p.status === "COMPLETED" ? "Complete" : (p.currentStage ?? "Active")}
              </span>
            </div>
            <h3 className="mt-2 font-display text-lg font-semibold text-foreground">{p.title}</h3>
            {p.description && (
              <p className="mt-1 line-clamp-2 text-sm text-muted-foreground">{p.description}</p>
            )}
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
            <p className="mt-2 text-xs text-muted-foreground">
              {p.completedStages}/{p.totalStages} stages · {p.completedTasks}/{p.totalTasks} tasks
              approved
            </p>
          </Link>
        ))}
      </div>
    </section>
  );
}
