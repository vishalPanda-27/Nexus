import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

export function FilterBar<T extends string>({
  label,
  search,
  onSearch,
  filters,
  value,
  onChange,
  labels,
}: {
  label: string;
  search: string;
  onSearch: (v: string) => void;
  filters: readonly T[];
  value: T;
  onChange: (v: T) => void;
  labels: (v: T) => string;
}) {
  return (
    <div className="flex flex-col gap-3 md:flex-row md:items-center">
      <Input
        aria-label={`Search ${label}`}
        placeholder={`Search ${label}`}
        value={search}
        onChange={(e) => onSearch(e.target.value)}
        className="md:max-w-xs"
      />
      <div role="group" aria-label={`Filter ${label}`} className="flex flex-wrap gap-1">
        {filters.map((f) => (
          <Button
            key={f}
            size="sm"
            variant={value === f ? "secondary" : "ghost"}
            aria-pressed={value === f}
            onClick={() => onChange(f)}
          >
            {labels(f)}
          </Button>
        ))}
      </div>
    </div>
  );
}
