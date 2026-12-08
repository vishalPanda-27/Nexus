import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Coffee, LogIn, LogOut, Play } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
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
import { attendanceKey, attendanceRequest, statusOptions } from "../attendance/api";
import {
  allowedActions,
  duration,
  stateLabels,
  timestamp,
  type AttendanceAction,
  type AttendanceStatus,
} from "../attendance/contracts";
import { AttendanceFeedback } from "./AttendanceFeedback";

const actions = [
  { action: "check-in", label: "Check In", Icon: LogIn },
  { action: "check-out", label: "Check Out", Icon: LogOut },
  { action: "breaks/start", label: "Start Break", Icon: Coffee },
  { action: "breaks/end", label: "End Break", Icon: Play },
] as const;

export function AttendancePanel() {
  const query = useQuery(statusOptions());
  const client = useQueryClient();
  const [confirm, setConfirm] = useState(false);
  const mutation = useMutation({
    mutationFn: (action: AttendanceAction) =>
      attendanceRequest<AttendanceStatus>(`/attendance/me/${action}`, action),
    onSuccess: (data) => {
      client.setQueryData(statusOptions().queryKey, data);
      void client.invalidateQueries({ queryKey: attendanceKey() });
      toast.success("Attendance saved.");
    },
    onError: (error) => {
      toast.error(error.message);
      void client.invalidateQueries({ queryKey: attendanceKey() });
    },
  });
  if (query.isError)
    return <AttendanceFeedback error={query.error} retry={() => void query.refetch()} />;
  if (!query.data) return <AttendanceFeedback />;
  const { data } = query;
  const record = data.session;
  const allowed = allowedActions(data.status);
  return (
    <section className="space-y-6" aria-label="Personal attendance">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="font-display text-2xl">{stateLabels[data.status]}</p>
          <p className="mt-2 text-xs text-muted-foreground">
            {data.date} · {data.timezone}
          </p>
          {record && record.workDate !== data.date && (
            <p className="mt-2 text-xs text-warning">Open session from {record.workDate}</p>
          )}
        </div>
        <span className="text-xs text-muted-foreground">
          Updated {timestamp(data.serverNow, data.timezone)}
        </span>
      </div>
      <dl className="grid grid-cols-2 gap-5 lg:grid-cols-3">
        {[
          ["Check-in time", timestamp(record?.checkIn ?? null, record?.timezone ?? data.timezone)],
          [
            "Check-out time",
            timestamp(record?.checkOut ?? null, record?.timezone ?? data.timezone),
          ],
          ["Worked", duration(record?.workedSeconds ?? 0)],
          ["Breaks", duration(record?.breakSeconds ?? 0)],
          ["Remaining", record ? duration(record.remainingSeconds) : "—"],
        ].map(([label, value]) => (
          <div key={label} className="border-l border-border pl-4">
            <dt className="text-xs text-muted-foreground">{label}</dt>
            <dd className="mt-2 break-words font-mono text-sm">{value}</dd>
          </div>
        ))}
      </dl>
      <div className="flex flex-wrap gap-2">
        {actions.map(({ action, label, Icon }) => (
          <Button
            key={action}
            variant={action === "check-in" ? "default" : "outline"}
            disabled={mutation.isPending || !allowed.includes(action)}
            onClick={() => (action === "check-out" ? setConfirm(true) : mutation.mutate(action))}
          >
            <Icon />
            {label}
          </Button>
        ))}
      </div>
      {mutation.isError && (
        <p role="alert" className="text-sm text-destructive">
          {mutation.error.message}
        </p>
      )}
      {record && record.breaks.length > 0 && (
        <div className="border-t border-border pt-4">
          <h3 className="mb-3 font-display text-lg">Break records</h3>
          <ul className="space-y-3">
            {record.breaks.map((b) => (
              <li key={b.id} className="text-sm">
                <p>
                  {timestamp(b.startAt, record.timezone)} →{" "}
                  {b.endAt ? timestamp(b.endAt, record.timezone) : "On Break"}
                </p>
                <p className="mt-1 font-mono text-xs text-muted-foreground">
                  {duration(b.seconds)}
                </p>
              </li>
            ))}
          </ul>
        </div>
      )}
      <AlertDialog open={confirm} onOpenChange={setConfirm}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Check out?</AlertDialogTitle>
            <AlertDialogDescription>
              Finish this attendance session? You cannot check in again for the same date.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Cancel</AlertDialogCancel>
            <AlertDialogAction onClick={() => mutation.mutate("check-out")}>
              Check Out
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </section>
  );
}
