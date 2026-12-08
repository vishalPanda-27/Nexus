import type { ReactNode } from "react";
export function WorkState({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="border border-dashed border-border p-6 text-center">
      <p className="font-display text-foreground">{title}</p>
      {children && <div className="mt-1 text-sm text-muted-foreground">{children}</div>}
    </div>
  );
}
