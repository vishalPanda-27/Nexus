import { Link, useRouterState } from "@tanstack/react-router";

import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarGroup,
  SidebarGroupContent,
  SidebarGroupLabel,
  SidebarMenu,
  SidebarMenuButton,
  SidebarMenuItem,
  useSidebar,
} from "@/components/ui/sidebar";
import { NAV_ITEMS } from "@/lib/navigation";
import { cn } from "@/lib/utils";

export function AppSidebar() {
  const { state } = useSidebar();
  const collapsed = state === "collapsed";
  const pathname = useRouterState({ select: (s) => s.location.pathname });

  return (
    <Sidebar
      collapsible="icon"
      className="top-14 h-[calc(100svh-3.5rem)] border-r border-sidebar-border"
    >
      <SidebarContent className="pt-4">
        <SidebarGroup>
          <SidebarGroupLabel className="label-tech text-[10px] text-muted-foreground/70">
            Modules
          </SidebarGroupLabel>
          <SidebarGroupContent>
            <SidebarMenu className="gap-0.5">
              {NAV_ITEMS.map((item) => {
                const active = pathname.startsWith(item.to);
                return (
                  <SidebarMenuItem key={item.to}>
                    <SidebarMenuButton
                      asChild
                      isActive={active}
                      tooltip={item.title}
                      className={cn(
                        "h-10 rounded-none border-l border-transparent font-display text-[13px] font-medium uppercase tracking-[0.14em] transition-colors",
                        "hover:border-border hover:bg-sidebar-accent hover:text-foreground",
                        "data-[active=true]:border-primary data-[active=true]:bg-sidebar-accent data-[active=true]:text-primary",
                      )}
                    >
                      <Link to={item.to}>
                        <item.icon className="size-4" />
                        <span className="flex-1">{item.title}</span>
                        {!collapsed && (
                          <span className="font-mono text-[10px] text-muted-foreground/60">
                            {item.code}
                          </span>
                        )}
                      </Link>
                    </SidebarMenuButton>
                  </SidebarMenuItem>
                );
              })}
            </SidebarMenu>
          </SidebarGroupContent>
        </SidebarGroup>
      </SidebarContent>
      {!collapsed && (
        <SidebarFooter className="border-t border-sidebar-border p-4">
          <p className="label-tech text-[10px] text-muted-foreground/70">Build · Phase 0</p>
        </SidebarFooter>
      )}
    </Sidebar>
  );
}
