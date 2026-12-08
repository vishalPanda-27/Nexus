import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { meetingDetailOptions, meetingRequest, meetingsKey } from "../api";
import {
  label,
  zonedDate,
  zonedTime,
  type MeetingDetail,
  type MeetingResponse,
} from "../contracts";

export function MeetingDetailDialog({
  id,
  timezone,
  onClose,
  onEdit,
}: {
  id: string | null;
  timezone: string;
  onClose: () => void;
  onEdit: (detail: MeetingDetail) => void;
}) {
  const detail = useQuery({ ...meetingDetailOptions(id ?? ""), enabled: !!id });
  const client = useQueryClient();
  const [confirmCancel, setConfirmCancel] = useState(false);
  const refresh = () => void client.invalidateQueries({ queryKey: meetingsKey() });
  const respond = useMutation({
    retry: false,
    mutationFn: (response: MeetingResponse) =>
      meetingRequest(`/${id}/response`, "POST", { response }),
    onSuccess: () => {
      toast.success("Response saved.");
      refresh();
    },
    onError: (e) => toast.error(e.message),
  });
  const cancel = useMutation({
    retry: false,
    mutationFn: () => meetingRequest(`/${id}/cancel`, "POST", { reason: "" }),
    onSuccess: () => {
      toast.success("Meeting cancelled.");
      setConfirmCancel(false);
      refresh();
    },
    onError: (e) => toast.error(e.message),
  });
  const d = detail.data;
  const open = d?.meeting.status === "SCHEDULED";
  return (
    <Dialog open={!!id} onOpenChange={(v) => !v && onClose()}>
      <DialogContent className="max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{d?.meeting.title ?? "Meeting"}</DialogTitle>
        </DialogHeader>
        {detail.isPending && (
          <p role="status" className="text-sm text-muted-foreground">
            Loading meeting…
          </p>
        )}
        {detail.isError && (
          <p role="alert" className="text-sm text-destructive">
            {detail.error.message}
          </p>
        )}
        {d && (
          <div className="space-y-5 text-sm">
            <div className="flex flex-wrap gap-2">
              <Badge variant={d.meeting.status === "CANCELLED" ? "destructive" : "secondary"}>
                {label(d.meeting.status)}
              </Badge>
              <Badge variant="outline">{label(d.meeting.type)}</Badge>
            </div>
            <dl className="grid gap-2 font-mono text-xs">
              <div>
                <dt className="inline text-muted-foreground">When · </dt>
                <dd className="inline">
                  {zonedDate(d.meeting.startsAt, timezone)}{" "}
                  {zonedTime(d.meeting.startsAt, timezone)}–{zonedTime(d.meeting.endsAt, timezone)}{" "}
                  ({timezone})
                </dd>
              </div>
              <div>
                <dt className="inline text-muted-foreground">Organizer · </dt>
                <dd className="inline">{d.meeting.organizer.name}</dd>
              </div>
              {d.meeting.location && (
                <div>
                  <dt className="inline text-muted-foreground">Location · </dt>
                  <dd className="inline break-all">{d.meeting.location}</dd>
                </div>
              )}
            </dl>
            {d.agenda && <p className="whitespace-pre-wrap break-words">{d.agenda}</p>}
            <section>
              <h4 className="mb-2 font-display">Participants</h4>
              {d.participants.length === 0 && <p className="text-muted-foreground">No invitees.</p>}
              <ul className="space-y-1">
                {d.participants.map((p) => (
                  <li key={p.id} className="flex justify-between gap-3">
                    <span>{p.name}</span>
                    <span className="font-mono text-xs text-muted-foreground">
                      {label(p.response)}
                    </span>
                  </li>
                ))}
              </ul>
            </section>
            {open && d.meeting.myResponse && d.meeting.myResponse !== "ORGANIZER" && (
              <div className="flex flex-wrap gap-2" aria-label="Your response">
                {(["ACCEPTED", "TENTATIVE", "DECLINED"] as const).map((r) => (
                  <Button
                    key={r}
                    size="sm"
                    variant={d.meeting.myResponse === r ? "default" : "outline"}
                    disabled={respond.isPending}
                    onClick={() => respond.mutate(r)}
                  >
                    {r === "ACCEPTED" ? "Accept" : r === "DECLINED" ? "Decline" : "Tentative"}
                  </Button>
                ))}
              </div>
            )}
            {d.meeting.canManage && (
              <div className="flex flex-wrap gap-2">
                <Button size="sm" variant="outline" onClick={() => onEdit(d)}>
                  Edit / reschedule
                </Button>
                <Button size="sm" variant="destructive" onClick={() => setConfirmCancel(true)}>
                  Cancel meeting
                </Button>
              </div>
            )}
            <section>
              <h4 className="mb-2 font-display">History</h4>
              <ol className="space-y-1 font-mono text-xs text-muted-foreground">
                {d.history.map((h, i) => (
                  <li key={i}>
                    {zonedDate(h.at, timezone)} {zonedTime(h.at, timezone)} · {h.actor} ·{" "}
                    {label(h.action)} · {h.detail}
                  </li>
                ))}
              </ol>
            </section>
          </div>
        )}
        <AlertDialog open={confirmCancel} onOpenChange={setConfirmCancel}>
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>Cancel this meeting?</AlertDialogTitle>
              <AlertDialogDescription>
                Participants will see it as cancelled. This cannot be undone.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel disabled={cancel.isPending}>Keep meeting</AlertDialogCancel>
              <AlertDialogAction
                disabled={cancel.isPending}
                onClick={(e) => {
                  e.preventDefault();
                  cancel.mutate();
                }}
              >
                {cancel.isPending ? "Cancelling…" : "Cancel meeting"}
              </AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
      </DialogContent>
    </Dialog>
  );
}
