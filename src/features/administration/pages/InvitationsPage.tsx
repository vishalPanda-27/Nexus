import { useState } from "react";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { AdminState } from "../components/AdminState";
import { FilterBar } from "../components/FilterBar";
import { InviteManagerDialog } from "../components/InviteManagerDialog";
import { INVITATION_FILTERS, INVITATION_LABEL } from "../contracts";

export function InvitationsPage() {
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState<(typeof INVITATION_FILTERS)[number]>("ALL");
  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h2 className="font-display text-lg font-semibold">Manager invitations</h2>
          <p className="text-sm text-muted-foreground">
            Issue, track and revoke single-use manager sign-up codes.
          </p>
        </div>
        <InviteManagerDialog />
      </div>
      <FilterBar
        label="invitations"
        search={search}
        onSearch={setSearch}
        filters={INVITATION_FILTERS}
        value={filter}
        onChange={setFilter}
        labels={(f) => (f === "ALL" ? "All" : INVITATION_LABEL[f])}
      />
      <div className="overflow-x-auto border border-border">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Email</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Issued by</TableHead>
              <TableHead>Expires</TableHead>
              <TableHead className="text-right">Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody />
        </Table>
      </div>
      <AdminState title="Invitations unavailable">
        Saved invitations will appear here once the administration service is connected.
      </AdminState>
    </div>
  );
}
