import { Link } from "@tanstack/react-router";
import { FolderKanban, LayoutDashboard, ListChecks, UserRound } from "lucide-react";
import { Button } from "@/components/ui/button";

const items = [
  { to: "/work", label: "Overview", icon: LayoutDashboard },
  { to: "/work/my-work", label: "My Work", icon: UserRound },
  { to: "/work/tasks", label: "Tasks", icon: ListChecks },
  { to: "/work/projects", label: "Projects", icon: FolderKanban },
] as const;

export function WorkNavigation() {
  return (
    <nav
      aria-label="Work workspace"
      className="mb-8 grid grid-cols-2 gap-1 border-b border-border pb-3 sm:flex sm:flex-wrap"
    >
      {items.map(({ to, label, icon: Icon }) => (
        <Button key={to} asChild variant="ghost" className="justify-start px-3 sm:px-5">
          <Link
            to={to}
            activeOptions={{ exact: true }}
            activeProps={{ className: "bg-accent text-primary" }}
          >
            <Icon aria-hidden="true" />
            <span>{label}</span>
          </Link>
        </Button>
      ))}
    </nav>
  );
}
