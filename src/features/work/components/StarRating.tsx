import { Star } from "lucide-react";
import { cn } from "@/lib/utils";

/** 1–5 star display; becomes a radio-style picker when onChange is supplied. */
export function StarRating({
  value,
  onChange,
  size = 16,
}: {
  value: number;
  onChange?: (v: number) => void;
  size?: number;
}) {
  return (
    <div
      className="flex items-center gap-0.5"
      role={onChange ? "radiogroup" : "img"}
      aria-label={`${value} of 5 stars`}
    >
      {[1, 2, 3, 4, 5].map((n) => {
        const icon = (
          <Star
            width={size}
            height={size}
            className={cn(n <= value ? "fill-primary text-primary" : "text-muted-foreground")}
          />
        );
        return onChange ? (
          <button
            key={n}
            type="button"
            role="radio"
            aria-checked={n === value}
            aria-label={`${n} star${n > 1 ? "s" : ""}`}
            onClick={() => onChange(n)}
            className="rounded-sm p-0.5 focus-visible:outline focus-visible:outline-2 focus-visible:outline-primary"
          >
            {icon}
          </button>
        ) : (
          <span key={n}>{icon}</span>
        );
      })}
    </div>
  );
}
