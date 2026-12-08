import { useState } from "react";
import { Table, TableBody, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { AdminState } from "../components/AdminState";
import { FilterBar } from "../components/FilterBar";
import { ROLE_FILTERS } from "../contracts";

const ROLE_LABEL = {
  ALL: "All roles",
  EMPLOYEE: "Employees",
  MANAGER: "Managers",
  ADMIN: "Admins",
} as const;

export function UsersPage() {
  const [search, setSearch] = useState("");
  const [role, setRole] = useState<(typeof ROLE_FILTERS)[number]>("ALL");
  return (
    <div className="space-y-6">
      <dl className="grid grid-cols-2 gap-5 border-b border-border pb-6 lg:grid-cols-4">
        {["Total accounts", "Active", "Awaiting verification", "Disabled"].map((label) => (
          <div key={label}>
            <dt className="font-mono text-xs uppercase text-muted-foreground">{label}</dt>
            <dd
              className="mt-2 font-display text-3xl font-semibold text-muted-foreground"
              aria-label={`${label} unavailable`}
            >
              —
            </dd>
          </div>
        ))}
      </dl>
      <FilterBar
        label="users"
        search={search}
        onSearch={setSearch}
        filters={ROLE_FILTERS}
        value={role}
        onChange={setRole}
        labels={(f) => ROLE_LABEL[f]}
      />
      <div className="overflow-x-auto border border-border">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Name</TableHead>
              <TableHead>Email</TableHead>
              <TableHead>Role</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Joined</TableHead>
              <TableHead className="text-right">Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody />
        </Table>
      </div>
      <AdminState title="User directory unavailable">
        Accounts, roles and enable/disable controls arrive with the administration service.
      </AdminState>
    </div>
  );
}
