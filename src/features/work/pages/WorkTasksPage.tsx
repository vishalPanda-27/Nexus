import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { RefreshCw, Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Switch } from "@/components/ui/switch";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/contexts/session-context";
import { tasksOptions } from "../api";
import { BOARD_COLUMNS, filterTasks } from "../board";
import { TASK_LABEL } from "../contracts";
import { TaskCard } from "../components/TaskCard";
import { WorkState } from "../components/WorkState";

export function WorkTasksPage() {
  const { user } = useSession();
  const query = useQuery(tasksOptions());
  const [search, setSearch] = useState("");
  const [project, setProject] = useState("all");
  const [mine, setMine] = useState(false);
  const tasks = query.data ?? [];
  const projects = [...new Map(tasks.map((t) => [t.projectId, t.projectTitle])).entries()];
  const filtered = filterTasks(tasks, search, project === "all" ? "" : project, mine, user?.id);
  return (
    <section className="min-w-0 space-y-5">
      <div className="flex flex-wrap items-center gap-3">
        <h2 className="mr-auto font-display text-lg font-semibold">Task board</h2>
        <Button
          variant="outline"
          size="icon"
          aria-label="Refresh tasks"
          disabled={query.isFetching}
          onClick={() => void query.refetch()}
        >
          <RefreshCw className="size-4" />
        </Button>
      </div>
      <div className="flex flex-wrap items-center gap-3">
        <div className="relative min-w-0 flex-1 basis-56">
          <Search className="absolute left-3 top-3 size-4 text-muted-foreground" />
          <Input
            aria-label="Search tasks"
            placeholder="Search tasks or people"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-9"
          />
        </div>
        <Select value={project} onValueChange={setProject}>
          <SelectTrigger className="w-full sm:w-56" aria-label="Filter project">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="all">All projects</SelectItem>
            {projects.map(([id, name]) => (
              <SelectItem key={id} value={id}>
                {name}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <div className="flex items-center gap-2">
          <Switch id="work-mine" checked={mine} onCheckedChange={setMine} />
          <Label htmlFor="work-mine">Assigned to me</Label>
        </div>
      </div>
      {query.isPending ? (
        <Skeleton className="h-48" />
      ) : query.error ? (
        <WorkState title="Tasks could not load">{query.error.message}</WorkState>
      ) : filtered.length === 0 ? (
        <WorkState title={tasks.length ? "No matching tasks" : "No tasks yet"} />
      ) : (
        <div className="grid min-w-0 gap-5 md:grid-cols-2 xl:grid-cols-3">
          {BOARD_COLUMNS.map((status) => {
            const items = filtered.filter((t) => t.task.status === status);
            return (
              <section key={status} className="min-w-0 space-y-3" aria-label={TASK_LABEL[status]}>
                <div className="flex items-center justify-between border-b border-border pb-2">
                  <h3 className="font-display font-semibold">{TASK_LABEL[status]}</h3>
                  <span className="font-mono text-xs text-muted-foreground">{items.length}</span>
                </div>
                {items.length === 0 && (
                  <p className="py-5 text-center text-xs text-muted-foreground">No tasks</p>
                )}
                {items.map((t) => (
                  <div key={t.task.id} className="min-w-0 space-y-1 break-words">
                    <TaskCard
                      task={t.task}
                      manage={t.canManage}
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
              </section>
            );
          })}
        </div>
      )}
    </section>
  );
}
