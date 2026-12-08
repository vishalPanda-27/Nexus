import { Link } from "@tanstack/react-router";
import { ArrowRight } from "lucide-react";

import { PageContainer } from "@/components/layout/PageContainer";
import { StatusIndicator } from "@/components/layout/StatusIndicator";
import { WorkspaceHeader } from "@/components/layout/WorkspaceHeader";
import { NAV_ITEMS } from "@/lib/navigation";

export function DashboardPage() {
  return (
    <PageContainer>
      <WorkspaceHeader
        eyebrow="Nexus / Workforce coordination"
        title="Command Deck"
        description="Coordinate availability, work and meetings across your organisation. Modules come online phase by phase."
        actions={<StatusIndicator />}
      />
      <div className="grid gap-px border border-border bg-border sm:grid-cols-2 lg:grid-cols-3">
        {NAV_ITEMS.map((item) => (
          <Link
            key={item.to}
            to={item.to}
            className="group relative flex min-h-44 flex-col justify-between bg-panel p-6 transition-colors hover:bg-surface focus-visible:bg-surface"
          >
            <div className="flex items-start justify-between">
              <item.icon className="size-5 text-muted-foreground transition-colors group-hover:text-primary" />
              <span className="font-mono text-[11px] text-muted-foreground/60">{item.code}</span>
            </div>
            <div>
              <p className="label-tech text-[10px] text-muted-foreground">
                {item.minRole === "EMPLOYEE" ? "All roles" : `${item.minRole} +`}
              </p>
              <p className="mt-2 flex items-center justify-between font-display text-2xl font-bold uppercase tracking-tight text-foreground">
                {item.title}
                <ArrowRight className="size-4 -translate-x-2 text-primary opacity-0 transition-all group-hover:translate-x-0 group-hover:opacity-100" />
              </p>
            </div>
            <span className="absolute inset-x-0 bottom-0 h-px origin-left scale-x-0 bg-primary transition-transform duration-300 group-hover:scale-x-100" />
          </Link>
        ))}
      </div>
    </PageContainer>
  );
}
