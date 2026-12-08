import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { meetingHistoryOptions } from "../api";
import { label, zonedDate, zonedTime } from "../contracts";

export function MeetingHistory() {
  const [page, setPage] = useState(0);
  const query = useQuery(meetingHistoryOptions(page));
  const pages = query.data ? Math.max(1, Math.ceil(query.data.total / query.data.size)) : 1;
  return (
    <div className="space-y-4">
      <Table>
        <TableHeader>
          <TableRow>
            {["Meeting", "Date", "Time", "Organizer", "Response", "Status"].map((c) => (
              <TableHead key={c} className="whitespace-nowrap">
                {c}
              </TableHead>
            ))}
          </TableRow>
        </TableHeader>
        <TableBody>
          {query.isPending && (
            <TableRow>
              <TableCell colSpan={6} role="status">
                Loading meeting history…
              </TableCell>
            </TableRow>
          )}
          {query.isError && (
            <TableRow>
              <TableCell colSpan={6} role="alert" className="text-destructive">
                {query.error.message}
              </TableCell>
            </TableRow>
          )}
          {query.data?.items.length === 0 && (
            <TableRow>
              <TableCell colSpan={6} className="text-muted-foreground">
                No past meetings.
              </TableCell>
            </TableRow>
          )}
          {query.data?.items.map((m) => (
            <TableRow key={m.id}>
              <TableCell>{m.title}</TableCell>
              <TableCell className="font-mono text-xs">
                {zonedDate(m.startsAt, query.data.timezone)}
              </TableCell>
              <TableCell className="font-mono text-xs">
                {zonedTime(m.startsAt, query.data.timezone)}–
                {zonedTime(m.endsAt, query.data.timezone)}
              </TableCell>
              <TableCell>{m.organizer.name}</TableCell>
              <TableCell>{m.myResponse ? label(m.myResponse) : "—"}</TableCell>
              <TableCell>{label(m.status)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      {pages > 1 && (
        <div className="flex items-center gap-3">
          <Button variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>
            Previous
          </Button>
          <span>
            {page + 1} / {pages}
          </span>
          <Button variant="outline" disabled={page + 1 >= pages} onClick={() => setPage(page + 1)}>
            Next
          </Button>
        </div>
      )}
    </div>
  );
}
