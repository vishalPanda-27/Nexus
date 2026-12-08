import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState, type ReactNode } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { workKey, workRequest } from "../api";
import type { ProjectDetail, ReviewDecision, WorkPerson, WorkTask } from "../contracts";
import { PeoplePicker } from "./PeoplePicker";
import { StarRating } from "./StarRating";

function useWorkMutation<T>(fn: () => Promise<T>, done: string, close: () => void) {
  const client = useQueryClient();
  const [error, setError] = useState<string | null>(null);
  const m = useMutation({
    retry: false,
    mutationFn: fn,
    onMutate: () => setError(null),
    onSuccess: () => {
      toast.success(done);
      void client.invalidateQueries({ queryKey: workKey() });
      close();
    },
    onError: (e) => setError(e.message),
  });
  return { ...m, error };
}
function Shell({
  title,
  trigger,
  open,
  setOpen,
  children,
}: {
  title: string;
  trigger: ReactNode;
  open: boolean;
  setOpen: (o: boolean) => void;
  children: ReactNode;
}) {
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>{trigger}</DialogTrigger>
      <DialogContent className="max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
        </DialogHeader>
        {children}
      </DialogContent>
    </Dialog>
  );
}
const Err = ({ e }: { e: string | null }) =>
  e ? (
    <p role="alert" className="text-sm text-destructive">
      {e}
    </p>
  ) : null;

export function CreateProjectDialog({ onCreated }: { onCreated: (id: string) => void }) {
  const [open, setOpen] = useState(false);
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [stages, setStages] = useState(["", ""]);
  const m = useWorkMutation(
    async () => {
      const d = await workRequest<ProjectDetail>("/projects", "POST", {
        title,
        description,
        stages: stages.filter((s) => s.trim()).map((name) => ({ name, description: "" })),
      });
      onCreated(d.project.id);
      return d;
    },
    "Project created.",
    () => {
      setOpen(false);
      setTitle("");
      setDescription("");
      setStages(["", ""]);
    },
  );
  return (
    <Shell title="New project" open={open} setOpen={setOpen} trigger={<Button>New project</Button>}>
      <form
        className="space-y-4"
        onSubmit={(e) => {
          e.preventDefault();
          m.mutate();
        }}
      >
        <div>
          <Label htmlFor="p-title">Title</Label>
          <Input
            id="p-title"
            required
            maxLength={160}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
        </div>
        <div>
          <Label htmlFor="p-desc">Description</Label>
          <Textarea
            id="p-desc"
            maxLength={4000}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
        </div>
        <fieldset className="space-y-2">
          <legend className="text-sm font-medium">Stages, in order</legend>
          {stages.map((s, i) => (
            <div key={i} className="flex gap-2">
              <span className="w-8 pt-2 font-mono text-xs text-muted-foreground">
                {String(i + 1).padStart(2, "0")}
              </span>
              <Input
                aria-label={`Stage ${i + 1} name`}
                required={i === 0}
                maxLength={120}
                value={s}
                onChange={(e) => setStages(stages.map((x, j) => (j === i ? e.target.value : x)))}
              />
              {stages.length > 1 && (
                <Button
                  type="button"
                  variant="ghost"
                  onClick={() => setStages(stages.filter((_, j) => j !== i))}
                >
                  Remove
                </Button>
              )}
            </div>
          ))}
          {stages.length < 20 && (
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => setStages([...stages, ""])}
            >
              Add stage
            </Button>
          )}
          <p className="text-xs text-muted-foreground">
            Only the first stage starts open. Each next stage unlocks when every task before it is
            approved.
          </p>
        </fieldset>
        <Err e={m.error} />
        <Button type="submit" disabled={m.isPending}>
          {m.isPending ? "Creating…" : "Create project"}
        </Button>
      </form>
    </Shell>
  );
}

export function AddStageDialog({ projectId }: { projectId: string }) {
  const [open, setOpen] = useState(false);
  const [name, setName] = useState("");
  const m = useWorkMutation(
    () => workRequest(`/projects/${projectId}/stages`, "POST", { name, description: "" }),
    "Stage added.",
    () => {
      setOpen(false);
      setName("");
    },
  );
  return (
    <Shell
      title="Add stage"
      open={open}
      setOpen={setOpen}
      trigger={<Button variant="outline">Add stage</Button>}
    >
      <form
        className="space-y-4"
        onSubmit={(e) => {
          e.preventDefault();
          m.mutate();
        }}
      >
        <div>
          <Label htmlFor="s-name">Stage name</Label>
          <Input
            id="s-name"
            required
            maxLength={120}
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
        </div>
        <Err e={m.error} />
        <Button type="submit" disabled={m.isPending}>
          Add stage
        </Button>
      </form>
    </Shell>
  );
}

export function AddTaskDialog({
  projectId,
  stageId,
  stageName,
}: {
  projectId: string;
  stageId: string;
  stageName: string;
}) {
  const [open, setOpen] = useState(false);
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [dueDate, setDueDate] = useState("");
  const [people, setPeople] = useState<WorkPerson[]>([]);
  const m = useWorkMutation(
    () => {
      if (!people.length) throw new Error("Tag at least one employee.");
      return workRequest(`/projects/${projectId}/tasks`, "POST", {
        stageId,
        title,
        description,
        dueDate: dueDate || null,
        assigneeIds: people.map((p) => p.id),
      });
    },
    "Task added.",
    () => {
      setOpen(false);
      setTitle("");
      setDescription("");
      setDueDate("");
      setPeople([]);
    },
  );
  return (
    <Shell
      title={`New task · ${stageName}`}
      open={open}
      setOpen={setOpen}
      trigger={<Button size="sm">Add task</Button>}
    >
      <form
        className="space-y-4"
        onSubmit={(e) => {
          e.preventDefault();
          m.mutate();
        }}
      >
        <div>
          <Label htmlFor="t-title">Title</Label>
          <Input
            id="t-title"
            required
            maxLength={160}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
        </div>
        <div>
          <Label htmlFor="t-desc">Instructions</Label>
          <Textarea
            id="t-desc"
            maxLength={4000}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
        </div>
        <div>
          <Label htmlFor="t-due">Due date (optional)</Label>
          <Input
            id="t-due"
            type="date"
            value={dueDate}
            onChange={(e) => setDueDate(e.target.value)}
          />
        </div>
        <div>
          <Label htmlFor="t-people">Tag employees</Label>
          <PeoplePicker id="t-people" value={people} onChange={setPeople} />
        </div>
        <Err e={m.error} />
        <Button type="submit" disabled={m.isPending}>
          Add task
        </Button>
      </form>
    </Shell>
  );
}

export function AssignDialog({ task }: { task: WorkTask }) {
  const [open, setOpen] = useState(false);
  const [people, setPeople] = useState<WorkPerson[]>(task.assignees);
  const m = useWorkMutation(
    () => {
      if (!people.length) throw new Error("Tag at least one employee.");
      return workRequest(`/tasks/${task.id}/assignees`, "PUT", {
        assigneeIds: people.map((p) => p.id),
      });
    },
    "Assignees updated.",
    () => setOpen(false),
  );
  return (
    <Shell
      title={`Tag employees · ${task.title}`}
      open={open}
      setOpen={(o) => {
        setOpen(o);
        if (o) setPeople(task.assignees);
      }}
      trigger={
        <Button size="sm" variant="ghost">
          Reassign
        </Button>
      }
    >
      <div className="space-y-4">
        <PeoplePicker id={`a-${task.id}`} value={people} onChange={setPeople} />
        <Err e={m.error} />
        <Button onClick={() => m.mutate()} disabled={m.isPending}>
          Save
        </Button>
      </div>
    </Shell>
  );
}

export function ReviewDialog({ task }: { task: WorkTask }) {
  const [open, setOpen] = useState(false);
  const [rating, setRating] = useState(0);
  const [feedback, setFeedback] = useState("");
  const client = useQueryClient();
  const [error, setError] = useState<string | null>(null);
  const review = useMutation({
    retry: false,
    mutationFn: (decision: ReviewDecision) => {
      if (rating < 1) throw new Error("Give a rating from 1 to 5 stars.");
      if (decision === "REVISION" && !feedback.trim())
        throw new Error("Explain what needs to change.");
      return workRequest(`/tasks/${task.id}/review`, "POST", { rating, decision, feedback });
    },
    onMutate: () => setError(null),
    onSuccess: (_d, decision) => {
      toast.success(decision === "APPROVED" ? "Work approved." : "Revision requested.");
      void client.invalidateQueries({ queryKey: workKey() });
      setOpen(false);
      setRating(0);
      setFeedback("");
    },
    onError: (e) => setError(e.message),
  });
  const s = task.latestSubmission;
  return (
    <Shell
      title={`Review · ${task.title}`}
      open={open}
      setOpen={setOpen}
      trigger={<Button size="sm">Review & rate</Button>}
    >
      <div className="space-y-4">
        {s && (
          <div className="border border-border bg-background p-3 text-sm">
            <p className="font-mono text-[10px] uppercase tracking-widest text-muted-foreground">
              Submitted by {s.submitter.name} · {new Date(s.submittedAt).toLocaleString()}
            </p>
            <p className="mt-2 whitespace-pre-wrap text-foreground">{s.notes}</p>
            {s.link && (
              <a
                className="mt-2 block break-all text-primary underline"
                href={s.link}
                target="_blank"
                rel="noreferrer noopener"
              >
                {s.link}
              </a>
            )}
          </div>
        )}
        <div>
          <Label>Rating</Label>
          <StarRating value={rating} onChange={setRating} size={24} />
        </div>
        <div>
          <Label htmlFor={`fb-${task.id}`}>Feedback</Label>
          <Textarea
            id={`fb-${task.id}`}
            maxLength={2000}
            value={feedback}
            onChange={(e) => setFeedback(e.target.value)}
          />
        </div>
        <Err e={error} />
        <div className="flex flex-wrap gap-2">
          <Button onClick={() => review.mutate("APPROVED")} disabled={review.isPending}>
            Approve
          </Button>
          <Button
            variant="outline"
            onClick={() => review.mutate("REVISION")}
            disabled={review.isPending}
          >
            Request revision
          </Button>
        </div>
      </div>
    </Shell>
  );
}

export function SubmitDialog({ task }: { task: WorkTask }) {
  const [open, setOpen] = useState(false);
  const [notes, setNotes] = useState("");
  const [link, setLink] = useState("");
  const m = useWorkMutation(
    () => workRequest(`/tasks/${task.id}/submit`, "POST", { notes, link }),
    "Work submitted for review.",
    () => {
      setOpen(false);
      setNotes("");
      setLink("");
    },
  );
  return (
    <Shell
      title={`Submit · ${task.title}`}
      open={open}
      setOpen={setOpen}
      trigger={<Button size="sm">Submit work</Button>}
    >
      <form
        className="space-y-4"
        onSubmit={(e) => {
          e.preventDefault();
          m.mutate();
        }}
      >
        {task.latestReview?.decision === "REVISION" && (
          <p className="border border-border p-3 text-sm text-muted-foreground">
            Manager feedback: {task.latestReview.feedback}
          </p>
        )}
        <div>
          <Label htmlFor={`n-${task.id}`}>What did you deliver?</Label>
          <Textarea
            id={`n-${task.id}`}
            required
            maxLength={4000}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
          />
        </div>
        <div>
          <Label htmlFor={`l-${task.id}`}>Link (optional)</Label>
          <Input
            id={`l-${task.id}`}
            type="url"
            maxLength={500}
            value={link}
            onChange={(e) => setLink(e.target.value)}
          />
        </div>
        <Err e={m.error} />
        <Button type="submit" disabled={m.isPending}>
          Submit for review
        </Button>
      </form>
    </Shell>
  );
}

export function StartButton({ task }: { task: WorkTask }) {
  const m = useWorkMutation(
    () => workRequest(`/tasks/${task.id}/start`, "POST"),
    "Task started.",
    () => {},
  );
  return (
    <Button size="sm" variant="outline" onClick={() => m.mutate()} disabled={m.isPending}>
      Start
    </Button>
  );
}
