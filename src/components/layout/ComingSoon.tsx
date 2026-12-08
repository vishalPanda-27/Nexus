interface ComingSoonProps {
  phase: string;
  capabilities: string[];
}

/** Standard empty state for modules not yet built. */
export function ComingSoon({ phase, capabilities }: ComingSoonProps) {
  return (
    <section className="corner-brackets border border-border bg-panel/80 p-8 md:p-12">
      <p className="label-tech text-muted-foreground">
        Status <span className="ml-2 text-primary">Standby · {phase}</span>
      </p>
      <h2 className="mt-4 font-display text-2xl font-semibold uppercase tracking-tight text-foreground">
        Module not yet online
      </h2>
      <p className="mt-2 max-w-xl text-sm text-muted-foreground">
        This workspace is reserved. Its functionality will be enabled once its phase is approved.
      </p>
      <ul className="mt-8 grid gap-px bg-border sm:grid-cols-2">
        {capabilities.map((c, i) => (
          <li key={c} className="flex items-baseline gap-4 bg-panel px-4 py-3">
            <span className="font-mono text-[11px] text-muted-foreground/60">
              {String(i + 1).padStart(2, "0")}
            </span>
            <span className="text-sm text-foreground/90">{c}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}
