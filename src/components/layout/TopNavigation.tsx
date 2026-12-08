import { SidebarTrigger } from "@/components/ui/sidebar";
import { env } from "@/lib/env";

import { NexusLogo } from "./NexusLogo";
import { NotificationBell } from "./NotificationBell";
import { StatusIndicator } from "./StatusIndicator";
import { UserMenu } from "./UserMenu";

export function TopNavigation() {
  return (
    <header className="sticky top-0 z-30 flex h-14 items-center gap-3 border-b border-border bg-background/85 px-3 backdrop-blur md:px-5">
      <SidebarTrigger className="size-9 rounded-sm text-muted-foreground hover:bg-surface hover:text-foreground" />
      <NexusLogo />
      <div className="mx-2 hidden h-5 w-px bg-border sm:block" />
      <span className="label-tech hidden text-muted-foreground sm:inline">
        Workspace <span className="text-foreground">{env.workspaceId}</span>
      </span>
      <div className="ml-auto flex items-center gap-2">
        <StatusIndicator className="hidden md:inline-flex" />
        <NotificationBell />
        <UserMenu />
      </div>
    </header>
  );
}
