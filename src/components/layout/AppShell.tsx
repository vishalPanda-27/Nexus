import type { ReactNode } from "react";

import { SidebarInset, SidebarProvider } from "@/components/ui/sidebar";

import { AppSidebar } from "./AppSidebar";
import { TopNavigation } from "./TopNavigation";

/** Common authenticated layout: top navigation, collapsible sidebar, workspace area. */
export function AppShell({ children }: { children: ReactNode }) {
  return (
    <SidebarProvider className="flex min-h-svh w-full flex-col">
      <TopNavigation />
      <div className="flex w-full flex-1">
        <AppSidebar />
        <SidebarInset className="bg-tech-grid min-w-0 bg-background">{children}</SidebarInset>
      </div>
    </SidebarProvider>
  );
}
