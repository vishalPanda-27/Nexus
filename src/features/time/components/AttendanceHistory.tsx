import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { historyOptions } from "../attendance/api";
import { duration, stateLabels, timestamp } from "../attendance/contracts";
import { AttendanceFeedback } from "./AttendanceFeedback";

export function AttendanceHistory({
  from = "",
  to = "",
  compact = false,
}: {
  from?: string;
  to?: string;
  compact?: boolean;
}) {
  const [page, setPage] = useState(0);
  const query = useQuery(historyOptions(from, to, page, compact ? 5 : 20));
  if (query.isError)
    return <AttendanceFeedback error={query.error} retry={() => void query.refetch()} />;
  if (!query.data) return <AttendanceFeedback />;
  const data = query.data;
  return (
    <div className="mt-4">
      <Table>
        <TableHeader>
          <TableRow>
            {["Date", "Check In", "Check Out", "Break", "Worked", "Status"].map((label) => (
              <TableHead key={label} className="whitespace-nowrap">
                {label}
              </TableHead>
            ))}
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.content.length === 0 ? (
            <TableRow>
              <TableCell colSpan={6} className="py-8 text-muted-foreground">
                No attendance records.
              </TableCell>
            </TableRow>
          ) : (
            data.content.map((r) => (
              <TableRow key={r.id}>
                <TableCell className="whitespace-nowrap">
                  {r.workDate}
                  <p className="text-xs text-muted-foreground">{r.timezone}</p>
                </TableCell>
                <TableCell>{timestamp(r.checkIn, r.timezone)}</TableCell>
                <TableCell>{timestamp(r.checkOut, r.timezone)}</TableCell>
                <TableCell>
                  <span className="whitespace-nowrap">{duration(r.breakSeconds)}</span>
                  {r.breaks.length > 0 && (
                    <details className="mt-2">
                      <summary className="cursor-pointer text-xs text-primary">
                        {r.breaks.length} breaks
                      </summary>
                      <ul className="mt-2 space-y-3">
                        {r.breaks.map((b) => (
                          <li key={b.id} className="text-xs">
                            {timestamp(b.startAt, r.timezone)} →{" "}
                            {b.endAt ? timestamp(b.endAt, r.timezone) : "Active"}
                            <p>{duration(b.seconds)}</p>
                          </li>
                        ))}
                      </ul>
                    </details>
                  )}
                </TableCell>
                <TableCell className="whitespace-nowrap">{duration(r.workedSeconds)}</TableCell>
                <TableCell className="whitespace-nowrap">{stateLabels[r.status]}</TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
      {!compact && (
        <div className="mt-5 flex items-center justify-between gap-3 text-xs text-muted-foreground">
          <span>
            {data.totalElements} records · Page {data.totalPages ? page + 1 : 0} of{" "}
            {data.totalPages}
          </span>
          <div className="flex gap-2">
            <Button
              variant="outline"
              size="icon"
              aria-label="Previous attendance page"
              disabled={page === 0 || query.isFetching}
              onClick={() => setPage((p) => p - 1)}
            >
              <ChevronLeft />
            </Button>
            <Button
              variant="outline"
              size="icon"
              aria-label="Next attendance page"
              disabled={page + 1 >= data.totalPages || query.isFetching}
              onClick={() => setPage((p) => p + 1)}
            >
              <ChevronRight />
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}
