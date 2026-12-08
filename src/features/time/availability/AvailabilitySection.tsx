import { useState } from "react";
import { addDays, format, parseISO } from "date-fns";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Pencil, Plus, RefreshCw } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { TimeCalendar } from "../components/TimeCalendar";
import { statusOptions, attendanceKey } from "../attendance/api";
import { authService } from "@/features/auth/service";
import { availabilityKey, availabilityRequest, calendarOptions, correctionOptions } from "./api";
import {
  availabilityError,
  type AvailabilityInput,
  type AvailabilityEntry,
  type AvailabilityStatus,
  type Correction,
} from "./contracts";

const statuses: AvailabilityStatus[] = ["AVAILABLE", "UNAVAILABLE", "REMOTE", "LEAVE"];
export function AvailabilitySection() {
  const status = useQuery(statusOptions());
  const [range, setRange] = useState<{ from: string; to: string } | null>(null);
  const [editing, setEditing] = useState<AvailabilityEntry | null>(null);
  const [input, setInput] = useState<AvailabilityInput | null>(null);
  const [correction, setCorrection] = useState(false);
  const [checkIn, setCheckIn] = useState("");
  const [checkOut, setCheckOut] = useState("");
  const [reason, setReason] = useState("");
  const [error, setError] = useState<string | null>(null);
  const client = useQueryClient();
  const from = range?.from ?? status.data?.date ?? format(new Date(), "yyyy-MM-dd");
  const to = range?.to ?? from;
  const calendar = useQuery({ ...calendarOptions(from, to), enabled: !!status.data });
  const save = useMutation({
    retry: false,
    mutationFn: async (value: AvailabilityInput) => {
      if (!status.data) throw new Error("Organization date unavailable.");
      const issue = availabilityError(value, status.data.date, !!editing);
      if (issue) throw new Error(issue);
      return availabilityRequest(
        editing ? `/availability/me/${editing.id}` : "/availability/me",
        editing ? "PUT" : "POST",
        value,
      );
    },
    onSuccess: () => {
      setInput(null);
      toast.success("Availability saved.");
      void client.invalidateQueries({ queryKey: availabilityKey() });
    },
    onError: (e) => setError(e.message),
  });
  const submit = useMutation({
    retry: false,
    mutationFn: () =>
      availabilityRequest("/attendance/corrections", "POST", { checkIn, checkOut, reason }),
    onSuccess: () => {
      setCorrection(false);
      toast.success("Correction submitted for review.");
      void client.invalidateQueries({ queryKey: availabilityKey() });
    },
    onError: (e) => setError(e.message),
  });
  const open = (date: string, entry?: AvailabilityEntry) => {
    setError(null);
    setEditing(entry ?? null);
    setInput(entry ?? { date, startTime: "", endTime: "", status: "AVAILABLE", remarks: "" });
  };
  return (
    <section className="space-y-5" aria-label="Availability">
      <h3 className="font-display text-lg">Availability</h3>
      <div className="flex flex-wrap gap-2">
        <Button
          variant="outline"
          disabled={!status.data}
          onClick={() => {
            setError(null);
            setCheckIn("");
            setCheckOut("");
            setReason("");
            setCorrection(true);
          }}
        >
          <Pencil />
          Yesterday’s correction
        </Button>
        <Button
          variant="outline"
          disabled={!status.data}
          onClick={() => status.data && open(status.data.date)}
        >
          Today’s availability
        </Button>
        <Button
          variant="outline"
          disabled={!status.data}
          onClick={() =>
            status.data && open(format(addDays(parseISO(status.data.date), 1), "yyyy-MM-dd"))
          }
        >
          Tomorrow’s availability
        </Button>
        <Button
          variant="outline"
          disabled={!status.data}
          onClick={() =>
            status.data && open(format(addDays(parseISO(status.data.date), 2), "yyyy-MM-dd"))
          }
        >
          <Plus />
          Future availability
        </Button>
      </div>
      {status.isError && (
        <p role="alert" className="text-sm text-destructive">
          {status.error.message}
        </p>
      )}
      {calendar.isError && (
        <div role="alert" className="text-sm text-destructive">
          {calendar.error.message}
          <Button variant="outline" className="ml-3" onClick={() => void calendar.refetch()}>
            <RefreshCw />
            Retry
          </Button>
        </div>
      )}
      <TimeCalendar
        subject="Availability"
        todayDate={status.data?.date}
        timezone={status.data?.timezone}
        onRangeChange={(a, b) => setRange({ from: a, to: b })}
        connected={!!calendar.data}
        loading={calendar.isFetching}
        entries={(calendar.data?.entries ?? []).map((e) => ({
          id: e.id,
          date: e.date,
          label: `${e.startTime.slice(0, 5)}–${e.endTime.slice(0, 5)} ${e.status.toLowerCase()}`,
          onSelect: () => open(e.date, e),
        }))}
      />
      <CorrectionList />
      <Dialog
        open={input !== null}
        onOpenChange={(value) => {
          if (!value && !save.isPending) setInput(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{editing ? "Edit availability" : "Add availability"}</DialogTitle>
          </DialogHeader>
          {input && (
            <form
              className="space-y-4"
              onSubmit={(e) => {
                e.preventDefault();
                setError(null);
                save.mutate(input);
              }}
            >
              <Label htmlFor="availability-date">Date</Label>
              <Input
                id="availability-date"
                type="date"
                required
                min={status.data?.date}
                value={input.date}
                onChange={(e) => setInput({ ...input, date: e.target.value })}
              />
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <Label htmlFor="availability-start">Start time</Label>
                  <Input
                    id="availability-start"
                    type="time"
                    required
                    value={input.startTime}
                    onChange={(e) => setInput({ ...input, startTime: e.target.value })}
                  />
                </div>
                <div>
                  <Label htmlFor="availability-end">End time</Label>
                  <Input
                    id="availability-end"
                    type="time"
                    required
                    value={input.endTime}
                    onChange={(e) => setInput({ ...input, endTime: e.target.value })}
                  />
                </div>
              </div>
              <Label>Status</Label>
              <Select
                value={input.status}
                onValueChange={(v) => {
                  if (statuses.includes(v as AvailabilityStatus))
                    setInput({ ...input, status: v as AvailabilityStatus });
                }}
              >
                <SelectTrigger aria-label="Availability status">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {statuses.map((s) => (
                    <SelectItem key={s} value={s}>
                      {s.toLowerCase()}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
              <Label htmlFor="availability-remarks">Remarks</Label>
              <Textarea
                id="availability-remarks"
                maxLength={1000}
                value={input.remarks}
                onChange={(e) => setInput({ ...input, remarks: e.target.value })}
              />
              {error && (
                <p role="alert" className="text-sm text-destructive">
                  {error}
                </p>
              )}
              <Button
                type="submit"
                disabled={
                  save.isPending || !!(editing && status.data && editing.date <= status.data.date)
                }
              >
                {save.isPending ? "Saving…" : "Save availability"}
              </Button>
            </form>
          )}
        </DialogContent>
      </Dialog>
      <Dialog
        open={correction}
        onOpenChange={(v) => {
          if (!submit.isPending) setCorrection(v);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Yesterday’s attendance correction</DialogTitle>
          </DialogHeader>
          <p className="text-xs text-muted-foreground">
            {status.data?.timezone} · Original attendance remains unchanged until approval.
          </p>
          <form
            className="space-y-4"
            onSubmit={(e) => {
              e.preventDefault();
              setError(null);
              submit.mutate();
            }}
          >
            <Label htmlFor="correction-in">Proposed check-in (ISO timestamp with offset)</Label>
            <Input
              id="correction-in"
              required
              placeholder="YYYY-MM-DDTHH:mm:ss+05:30"
              value={checkIn}
              onChange={(e) => setCheckIn(e.target.value)}
            />
            <Label htmlFor="correction-out">Proposed check-out (ISO timestamp with offset)</Label>
            <Input
              id="correction-out"
              required
              placeholder="YYYY-MM-DDTHH:mm:ss+05:30"
              value={checkOut}
              onChange={(e) => setCheckOut(e.target.value)}
            />
            <Label htmlFor="correction-reason">Reason</Label>
            <Textarea
              id="correction-reason"
              required
              maxLength={1000}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
            {error && (
              <p role="alert" className="text-sm text-destructive">
                {error}
              </p>
            )}
            <Button type="submit" disabled={submit.isPending}>
              {submit.isPending ? "Submitting…" : "Submit correction"}
            </Button>
          </form>
        </DialogContent>
      </Dialog>
    </section>
  );
}
function CorrectionList() {
  const admin = authService.getSession()?.user.roles.includes("ADMIN") ?? false;
  const [pending, setPending] = useState(false);
  const [page, setPage] = useState(0);
  const [review, setReview] = useState<Correction | null>(null);
  const [decision, setDecision] = useState<"APPROVED" | "REJECTED">("APPROVED");
  const [note, setNote] = useState("");
  const query = useQuery(correctionOptions(pending, page));
  const client = useQueryClient();
  const mutation = useMutation({
    retry: false,
    mutationFn: () => {
      if (!review) throw new Error("Select a correction.");
      return availabilityRequest(`/attendance/corrections/${review.id}/review`, "POST", {
        status: decision,
        note,
      });
    },
    onSuccess: () => {
      setReview(null);
      toast.success("Decision saved.");
      void client.invalidateQueries({ queryKey: availabilityKey() });
      void client.invalidateQueries({ queryKey: attendanceKey() });
    },
  });
  return (
    <div className="space-y-4 border-t border-border pt-5">
      <div className="flex flex-wrap items-center gap-3">
        <h4 className="font-display">Correction requests</h4>
        {admin && (
          <Button
            variant="outline"
            onClick={() => {
              setPending(!pending);
              setPage(0);
            }}
          >
            {pending ? "My requests" : "Pending review"}
          </Button>
        )}
      </div>
      {query.isError && (
        <p role="alert" className="text-sm text-destructive">
          {query.error.message}
        </p>
      )}
      {query.isPending && (
        <p role="status" className="text-sm text-muted-foreground">
          Loading corrections…
        </p>
      )}
      {query.data?.content.length === 0 && (
        <p className="text-sm text-muted-foreground">No correction requests.</p>
      )}
      {query.data?.content.map((c) => (
        <article key={c.id} className="border-b border-border py-3 text-sm">
          <div className="flex flex-wrap justify-between gap-3">
            <span className="font-mono text-xs">
              {c.checkIn} → {c.checkOut}
            </span>
            <span>{c.status.toLowerCase()}</span>
          </div>
          <p className="mt-2 break-words">{c.reason}</p>
          {c.decisionNote && <p className="mt-2 text-muted-foreground">{c.decisionNote}</p>}
          {pending && c.userId !== authService.getSession()?.user.id && (
            <Button
              variant="outline"
              className="mt-3"
              onClick={() => {
                setReview(c);
                setNote("");
              }}
            >
              Review correction
            </Button>
          )}
        </article>
      ))}
      {query.data && query.data.totalPages > 1 && (
        <div className="flex items-center gap-3">
          <Button variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>
            Previous
          </Button>
          <span>
            {page + 1} / {query.data.totalPages}
          </span>
          <Button
            variant="outline"
            disabled={page + 1 >= query.data.totalPages}
            onClick={() => setPage(page + 1)}
          >
            Next
          </Button>
        </div>
      )}
      <Dialog
        open={!!review}
        onOpenChange={(v) => {
          if (!v && !mutation.isPending) setReview(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Review correction</DialogTitle>
          </DialogHeader>
          <form
            className="space-y-4"
            onSubmit={(e) => {
              e.preventDefault();
              mutation.mutate();
            }}
          >
            <Select
              value={decision}
              onValueChange={(v) => {
                if (v === "APPROVED" || v === "REJECTED") setDecision(v);
              }}
            >
              <SelectTrigger aria-label="Correction decision">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="APPROVED">Approve</SelectItem>
                <SelectItem value="REJECTED">Reject</SelectItem>
              </SelectContent>
            </Select>
            <Label htmlFor="decision-note">Decision reason</Label>
            <Textarea
              id="decision-note"
              required
              maxLength={1000}
              value={note}
              onChange={(e) => setNote(e.target.value)}
            />
            {mutation.isError && (
              <p role="alert" className="text-sm text-destructive">
                {mutation.error.message}
              </p>
            )}
            <Button type="submit" disabled={mutation.isPending}>
              Confirm decision
            </Button>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
