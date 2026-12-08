import { useQuery } from "@tanstack/react-query";
import { summaryOptions } from "../attendance/api";
import { duration } from "../attendance/contracts";
import { AttendanceFeedback } from "./AttendanceFeedback";

export function AttendanceSummary({ period }: { period: string }) {
  const query = useQuery(summaryOptions(period));
  if (query.isError)
    return <AttendanceFeedback error={query.error} retry={() => void query.refetch()} />;
  if (!query.data) return <AttendanceFeedback />;
  const data = query.data;
  return (
    <div className="py-5">
      <p className="mb-5 text-xs text-muted-foreground">
        {data.from} — {data.to} · {data.timezone}
      </p>
      <dl className="grid grid-cols-2 gap-5 sm:grid-cols-3">
        {[
          ["Worked", duration(data.workedSeconds)],
          ["Breaks", duration(data.breakSeconds)],
          ["Recorded days", data.recordedDays],
        ].map(([label, value]) => (
          <div key={label}>
            <dt className="text-sm text-muted-foreground">{label}</dt>
            <dd className="mt-2 font-mono text-lg">{value}</dd>
          </div>
        ))}
      </dl>
      {data.recordedDays === 0 && (
        <p className="mt-5 text-sm text-muted-foreground">
          No attendance recorded for this period.
        </p>
      )}
      {data.records.length > 0 && (
        <ul className="mt-5 space-y-2 border-t border-border pt-4">
          {data.records.map((r) => (
            <li key={r.id} className="flex flex-wrap justify-between gap-2 text-sm">
              <span>{r.workDate}</span>
              <span className="font-mono">{duration(r.workedSeconds)}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
