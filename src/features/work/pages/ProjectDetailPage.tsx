import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { Lock } from "lucide-react";
import { useState } from "react";
import { Skeleton } from "@/components/ui/skeleton";
import { projectOptions } from "../api";
import { StageFlow } from "../components/StageFlow";
import { TaskCard } from "../components/TaskCard";
import { AddStageDialog, AddTaskDialog } from "../components/WorkDialogs";
import { WorkState } from "../components/WorkState";

export function ProjectDetailPage({ projectId }: { projectId: string }) {
  const q = useQuery(projectOptions(projectId));
  const [picked, setPicked] = useState<string>();
  if (q.isLoading) return <Skeleton className="h-64" />;
  if (q.isError || !q.data)
    return (
      <WorkState title="Project not available">
        {q.error?.message ?? "It may not exist, or you are not part of it."}
      </WorkState>
    );
  const { project, stages } = q.data;
  const stage =
    stages.find((s) => s.id === picked) ??
    stages.find((s) => s.status === "ACTIVE") ??
    stages[stages.length - 1];
  return (
    <section className="space-y-5">
      <Link
        to="/work/projects"
        className="font-mono text-xs uppercase tracking-widest text-muted-foreground hover:text-primary"
      >
        ← All projects
      </Link>
      <header className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="font-mono text-xs uppercase tracking-widest text-primary">
            Project · {project.status === "COMPLETED" ? "Complete" : "Active"}
          </p>
          <h2 className="font-display text-2xl font-semibold text-foreground">{project.title}</h2>
          {project.description && (
            <p className="mt-1 max-w-2xl text-sm text-muted-foreground">{project.description}</p>
          )}
          <p className="mt-1 text-xs text-muted-foreground">Lead: {project.manager.name}</p>
        </div>
        {project.canManage && <AddStageDialog projectId={project.id} />}
      </header>
      <div className="border border-border bg-card p-4">
        <StageFlow stages={stages} selected={stage?.id} onSelect={setPicked} />
      </div>
      {stage && (
        <div className="border border-border bg-card p-5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="font-mono text-xs uppercase tracking-widest text-primary">
                Stage {stage.position + 1}
              </p>
              <h3 className="font-display text-lg font-semibold text-foreground">{stage.name}</h3>
            </div>
            {project.canManage && stage.status !== "COMPLETED" && (
              <AddTaskDialog projectId={project.id} stageId={stage.id} stageName={stage.name} />
            )}
          </div>
          {stage.status === "LOCKED" && (
            <p className="mt-3 flex items-center gap-2 text-sm text-muted-foreground">
              <Lock className="h-4 w-4" /> Locked until every task in the previous stage is
              approved. Tasks can be planned now.
            </p>
          )}
          <div className="mt-4 grid gap-3 md:grid-cols-2">
            {stage.tasks.length === 0 && (
              <WorkState title="No tasks in this stage">
                {project.canManage
                  ? "Add a task and tag employees. A stage completes only once it has approved tasks."
                  : undefined}
              </WorkState>
            )}
            {stage.tasks.map((t) => (
              <TaskCard key={t.id} task={t} manage={project.canManage} />
            ))}
          </div>
        </div>
      )}
    </section>
  );
}
