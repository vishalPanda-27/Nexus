import { Link } from "@tanstack/react-router";
import { MailPlus, Settings2, Users } from "lucide-react";
import { Button } from "@/components/ui/button";

const items = [
  { to: "/administration", label: "Invitations", icon: MailPlus },
  { to: "/administration/users", label: "User Directory", icon: Users },
  { to: "/administration/settings", label: "Settings", icon: Settings2 },
] as const;

export function AdminNavigation() {
  return (
    <nav
      aria-label="Administration workspace"
      className="mb-8 grid grid-cols-1 gap-1 border-b border-border pb-3 sm:flex sm:flex-wrap"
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
