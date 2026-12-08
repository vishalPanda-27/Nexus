import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { X } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { directoryOptions, meetingRequest, meetingsKey } from "../api";
import {
  label,
  meetingError,
  zonedTime,
  type Conflict,
  type MeetingDetail,
  type MeetingInput,
  type MeetingType,
  type Person,
} from "../contracts";

const types: MeetingType[] = ["IN_PERSON", "VIRTUAL", "HYBRID"];
export interface MeetingDraft {
  id: string | null;
  input: MeetingInput;
  people: Person[];
}
export function draftFromDetail(d: MeetingDetail, timezone: string): MeetingDraft {
  return {
    id: d.meeting.id,
    people: d.participants.map((p) => ({ id: p.id, name: p.name })),
    input: {
      title: d.meeting.title,
      agenda: d.agenda,
      date: new Intl.DateTimeFormat("en-CA", { timeZone: timezone }).format(
        new Date(d.meeting.startsAt),
      ),
      startTime: zonedTime(d.meeting.startsAt, timezone),
      endTime: zonedTime(d.meeting.endsAt, timezone),
      type: d.meeting.type,
      location: d.meeting.location,
      participantIds: d.participants.map((p) => p.id),
    },
  };
}

export function MeetingFormDialog({
  draft,
  today,
  timezone,
  onClose,
}: {
  draft: MeetingDraft | null;
  today: string;
  timezone: string;
  onClose: () => void;
}) {
  return (
    <Dialog open={!!draft} onOpenChange={(v) => !v && onClose()}>
      <DialogContent className="max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{draft?.id ? "Edit meeting" : "Create meeting"}</DialogTitle>
        </DialogHeader>
        {draft && (
          <MeetingForm
            key={draft.id ?? "new"}
            draft={draft}
            today={today}
            timezone={timezone}
            onDone={onClose}
          />
        )}
      </DialogContent>
    </Dialog>
  );
}

function MeetingForm({
  draft,
  today,
  timezone,
  onDone,
}: {
  draft: MeetingDraft;
  today: string;
  timezone: string;
  onDone: () => void;
}) {
  const [input, setInput] = useState(draft.input);
  const [people, setPeople] = useState(draft.people);
  const [search, setSearch] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [conflicts, setConflicts] = useState<Conflict[]>([]);
  const directory = useQuery(directoryOptions(search));
  const client = useQueryClient();
  const query = draft.id ? `?meetingId=${encodeURIComponent(draft.id)}` : "";
  const save = useMutation({
    retry: false,
    mutationFn: async () => {
      const issue = meetingError(input, today);
      if (issue) throw new Error(issue);
      const check = await meetingRequest<{ conflicts: Conflict[] }>(
        `/conflicts${query}`,
        "POST",
        input,
      );
      setConflicts(check.conflicts);
      if (check.conflicts.length)
        throw new Error("Resolve the scheduling conflicts before saving.");
      return meetingRequest(draft.id ? `/${draft.id}` : "", draft.id ? "PUT" : "POST", input);
    },
    onSuccess: () => {
      toast.success(draft.id ? "Meeting updated." : "Meeting scheduled.");
      void client.invalidateQueries({ queryKey: meetingsKey() });
      onDone();
    },
    onError: (e) => setError(e.message),
  });
  const set = (patch: Partial<MeetingInput>) => {
    setConflicts([]);
    setInput({ ...input, ...patch });
  };
  const addPerson = (p: Person) => {
    if (input.participantIds.includes(p.id)) return;
    setPeople([...people, p]);
    set({ participantIds: [...input.participantIds, p.id] });
    setSearch("");
  };
  const removePerson = (id: string) => {
    setPeople(people.filter((p) => p.id !== id));
    set({ participantIds: input.participantIds.filter((x) => x !== id) });
  };
  return (
    <form
      className="space-y-4"
      onSubmit={(e) => {
        e.preventDefault();
        setError(null);
        save.mutate();
      }}
    >
      <Label htmlFor="meeting-title">Title</Label>
      <Input
        id="meeting-title"
        required
        maxLength={160}
        value={input.title}
        onChange={(e) => set({ title: e.target.value })}
      />
      <Label htmlFor="meeting-agenda">Agenda</Label>
      <Textarea
        id="meeting-agenda"
        maxLength={4000}
        value={input.agenda}
        onChange={(e) => set({ agenda: e.target.value })}
      />
      <div className="grid gap-4 sm:grid-cols-3">
        <div>
          <Label htmlFor="meeting-date">Date</Label>
          <Input
            id="meeting-date"
            type="date"
            required
            min={today}
            value={input.date}
            onChange={(e) => set({ date: e.target.value })}
          />
        </div>
        <div>
          <Label htmlFor="meeting-start">Start</Label>
          <Input
            id="meeting-start"
            type="time"
            required
            value={input.startTime}
            onChange={(e) => set({ startTime: e.target.value })}
          />
        </div>
        <div>
          <Label htmlFor="meeting-end">End</Label>
          <Input
            id="meeting-end"
            type="time"
            required
            value={input.endTime}
            onChange={(e) => set({ endTime: e.target.value })}
          />
        </div>
      </div>
      <p className="font-mono text-xs text-muted-foreground">Times in {timezone}</p>
      <Label>Type</Label>
      <Select
        value={input.type}
        onValueChange={(v) => types.includes(v as MeetingType) && set({ type: v as MeetingType })}
      >
        <SelectTrigger aria-label="Meeting type">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          {types.map((t) => (
            <SelectItem key={t} value={t}>
              {label(t)}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
      <Label htmlFor="meeting-location">
        {input.type === "IN_PERSON" ? "Location" : "Meeting link"}
      </Label>
      <Input
        id="meeting-location"
        maxLength={500}
        value={input.location}
        onChange={(e) => set({ location: e.target.value })}
      />
      <Label htmlFor="meeting-people">Participants</Label>
      <div className="flex flex-wrap gap-2">
        {people.map((p) => (
          <span
            key={p.id}
            className="inline-flex items-center gap-1 border border-border px-2 py-1 text-xs"
          >
            {p.name}
            <button
              type="button"
              aria-label={`Remove ${p.name}`}
              onClick={() => removePerson(p.id)}
            >
              <X className="size-3" />
            </button>
          </span>
        ))}
      </div>
      <Input
        id="meeting-people"
        placeholder="Search by name or email"
        value={search}
        onChange={(e) => setSearch(e.target.value)}
      />
      {directory.data && search.trim().length >= 2 && (
        <ul
          className="max-h-40 overflow-y-auto border border-border text-sm"
          aria-label="Participant results"
        >
          {directory.data.length === 0 && (
            <li className="p-2 text-muted-foreground">No matching people.</li>
          )}
          {directory.data.map((p) => (
            <li key={p.id}>
              <button
                type="button"
                className="w-full p-2 text-left hover:bg-muted/40"
                onClick={() => addPerson(p)}
              >
                {p.name} <span className="text-xs text-muted-foreground">{p.email}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
      <p className="text-xs text-muted-foreground">
        Attachments are unavailable until secure file storage is configured.
      </p>
      {conflicts.length > 0 && (
        <div role="alert" className="border border-destructive p-3 text-sm text-destructive">
          <p className="font-medium">Scheduling conflicts</p>
          <ul>
            {conflicts.map((c, i) => (
              <li key={i}>
                {c.name}: {zonedTime(c.startsAt, timezone)}–{zonedTime(c.endsAt, timezone)}
              </li>
            ))}
          </ul>
        </div>
      )}
      {error && (
        <p role="alert" className="text-sm text-destructive">
          {error}
        </p>
      )}
      <Button type="submit" disabled={save.isPending}>
        {save.isPending ? "Saving…" : draft.id ? "Save changes" : "Schedule meeting"}
      </Button>
    </form>
  );
}
