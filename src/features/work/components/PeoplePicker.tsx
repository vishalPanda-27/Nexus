import { useQuery } from "@tanstack/react-query";
import { X } from "lucide-react";
import { useState } from "react";
import { Input } from "@/components/ui/input";
import { directoryOptions } from "@/features/meetings/api";
import type { WorkPerson } from "../contracts";

/** Searches active accounts and keeps a list of tagged people. */
export function PeoplePicker({
  value,
  onChange,
  id,
}: {
  value: WorkPerson[];
  onChange: (p: WorkPerson[]) => void;
  id: string;
}) {
  const [q, setQ] = useState("");
  const directory = useQuery(directoryOptions(q));
  const results = (directory.data ?? []).filter((p) => !value.some((v) => v.id === p.id));
  return (
    <div className="space-y-2">
      <div className="flex flex-wrap gap-1.5">
        {value.map((p) => (
          <span
            key={p.id}
            className="inline-flex items-center gap-1 border border-border bg-secondary px-2 py-0.5 text-xs text-foreground"
          >
            {p.name}
            <button
              type="button"
              aria-label={`Remove ${p.name}`}
              onClick={() => onChange(value.filter((v) => v.id !== p.id))}
            >
              <X className="h-3 w-3" />
            </button>
          </span>
        ))}
      </div>
      <Input
        id={id}
        placeholder="Search employees by name or email"
        value={q}
        onChange={(e) => setQ(e.target.value)}
      />
      {q.trim().length >= 2 && (
        <ul className="max-h-40 overflow-auto border border-border">
          {directory.isLoading && (
            <li className="px-3 py-2 text-xs text-muted-foreground">Searching…</li>
          )}
          {!directory.isLoading && results.length === 0 && (
            <li className="px-3 py-2 text-xs text-muted-foreground">No matches.</li>
          )}
          {results.map((p) => (
            <li key={p.id}>
              <button
                type="button"
                className="w-full px-3 py-2 text-left text-sm hover:bg-secondary"
                onClick={() => {
                  onChange([...value, { id: p.id, name: p.name }]);
                  setQ("");
                }}
              >
                {p.name} <span className="text-xs text-muted-foreground">{p.email}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
