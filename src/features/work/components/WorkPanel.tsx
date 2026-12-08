import type { ReactNode } from "react";
import { TimeDataUnavailable } from "@/features/time/components/TimeDataUnavailable";

/** Section panel; shows an explicit unavailable state until the backend exists. */
export function WorkPanel({
  label,
  title,
  subject,
  children,
}: {
  label: string;
  title: string;
  subject: string;
  children?: ReactNode;
}) {
  return (
    <section className="border border-border bg-card p-5">
      <p className="font-mono text-xs uppercase tracking-widest text-primary">{label}</p>
      <h2 className="mt-1 font-display text-lg font-semibold text-foreground">{title}</h2>
      {children}
      <TimeDataUnavailable subject={subject} compact />
    </section>
  );
}
