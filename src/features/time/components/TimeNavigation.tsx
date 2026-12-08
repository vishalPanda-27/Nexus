import { Link } from "@tanstack/react-router";
import { Clock3, History, LayoutDashboard, Users } from "lucide-react";
import { Button } from "@/components/ui/button";

const items = [
  { to: "/time", label: "Overview", icon: LayoutDashboard },
  { to: "/time/my-time", label: "My Time", icon: Clock3 },
  { to: "/time/meetings", label: "Meetings", icon: Users },
  { to: "/time/history", label: "History", icon: History },
] as const;

export function TimeNavigation() {
  return (
    <nav
      aria-label="Time workspace"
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
