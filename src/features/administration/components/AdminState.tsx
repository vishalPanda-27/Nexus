import type { ReactNode } from "react";
export function AdminState({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="border border-dashed border-border p-8 text-center">
      <p className="font-mono text-xs uppercase tracking-widest text-primary">
        Awaiting backend integration
      </p>
      <p className="mt-2 font-display text-foreground">{title}</p>
      {children && <div className="mt-1 text-sm text-muted-foreground">{children}</div>}
    </div>
  );
}
