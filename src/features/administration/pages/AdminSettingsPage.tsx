import { AdminState } from "../components/AdminState";

const settings = [
  ["Organization timezone", "Used for attendance days and meeting reminders."],
  ["Standard daily work", "Target minutes used for attendance summaries."],
  ["Invitation expiry default", "Default lifetime of new manager invitations."],
] as const;

export function AdminSettingsPage() {
  return (
    <div className="space-y-6">
      <div>
        <h2 className="font-display text-lg font-semibold">Organization settings</h2>
        <p className="text-sm text-muted-foreground">
          Current values are configured on the server and shown here once connected.
        </p>
      </div>
      <dl className="divide-y divide-border border border-border">
        {settings.map(([label, hint]) => (
          <div
            key={label}
            className="flex flex-col gap-1 p-4 sm:flex-row sm:items-center sm:justify-between"
          >
            <div>
              <dt className="font-medium text-foreground">{label}</dt>
              <p className="text-sm text-muted-foreground">{hint}</p>
            </div>
            <dd className="font-mono text-sm text-muted-foreground">Not connected</dd>
          </div>
        ))}
      </dl>
      <AdminState title="Settings are read-only for now" />
    </div>
  );
}
