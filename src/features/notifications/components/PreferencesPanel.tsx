import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Switch } from "@/components/ui/switch";
import { preferencesOptions, savePreferences } from "../api";
import type { NotificationPreferences } from "../contracts";

const rows: { key: keyof NotificationPreferences; label: string; hint: string }[] = [
  { key: "work", label: "Work", hint: "Assignments, submissions, reviews and project stages" },
  { key: "meetings", label: "Meetings", hint: "Invitations, changes, cancellations and responses" },
  { key: "reminders", label: "Meeting reminders", hint: "Shortly before a meeting starts" },
  { key: "attendance", label: "Attendance", hint: "Correction decisions" },
  { key: "system", label: "System announcements", hint: "General updates from administrators" },
];

export function PreferencesPanel() {
  const client = useQueryClient();
  const prefs = useQuery(preferencesOptions());
  const save = useMutation({
    mutationFn: savePreferences,
    onSuccess: (data) => {
      client.setQueryData(preferencesOptions().queryKey, data);
      toast.success("Preferences saved.");
    },
    onError: (e) => toast.error(e.message),
    retry: false,
  });
  return (
    <section className="border border-border bg-surface p-5" aria-labelledby="prefs-title">
      <h3 id="prefs-title" className="font-display text-lg font-semibold">
        Preferences
      </h3>
      <p className="mt-1 text-sm text-muted-foreground">
        Security and critical administrator notices are always delivered.
      </p>
      {prefs.isPending ? (
        <p className="mt-4 text-sm text-muted-foreground" role="status">
          Loading preferences…
        </p>
      ) : prefs.error ? (
        <p className="mt-4 text-sm text-destructive" role="alert">
          {prefs.error.message}
        </p>
      ) : (
        <ul className="mt-4 space-y-4">
          {rows.map((r) => (
            <li key={r.key} className="flex items-start justify-between gap-4">
              <label htmlFor={`pref-${r.key}`} className="text-sm">
                <span className="font-medium text-foreground">{r.label}</span>
                <span className="block text-muted-foreground">{r.hint}</span>
              </label>
              <Switch
                id={`pref-${r.key}`}
                checked={prefs.data[r.key]}
                disabled={save.isPending}
                onCheckedChange={(v) => save.mutate({ ...prefs.data, [r.key]: v })}
              />
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
