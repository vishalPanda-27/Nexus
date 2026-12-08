import { UserRound } from "lucide-react";

import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { useSession } from "@/contexts/session-context";
import { useNavigate } from "@tanstack/react-router";
import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { authService } from "@/features/auth/service";

function initials(name: string) {
  return name
    .split(/\s+/)
    .map((p) => p[0])
    .join("")
    .slice(0, 2)
    .toUpperCase();
}

export function UserMenu() {
  const { user } = useSession();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [signingOut, setSigningOut] = useState(false);

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        aria-label="Profile menu"
        className="flex items-center gap-2 border border-transparent p-1 transition-colors hover:border-border"
      >
        <Avatar className="size-7 rounded-sm">
          <AvatarFallback className="rounded-sm bg-surface font-mono text-[11px] text-primary">
            {user ? initials(user.displayName) : <UserRound className="size-4" />}
          </AvatarFallback>
        </Avatar>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-60 rounded-sm border-border bg-surface">
        <DropdownMenuLabel className="space-y-1">
          <p className="label-tech text-primary">Operator</p>
          <p className="text-sm font-medium text-foreground">
            {user?.displayName ?? "Not signed in"}
          </p>
          <p className="font-mono text-[11px] text-muted-foreground">
            {user ? user.roles.join(" / ") : "Sign-in arrives in Phase 1"}
          </p>
        </DropdownMenuLabel>
        <DropdownMenuSeparator />
        <DropdownMenuItem disabled>Profile</DropdownMenuItem>
        <DropdownMenuItem disabled>Preferences</DropdownMenuItem>
        <DropdownMenuItem disabled={signingOut} onSelect={() => {
          setSigningOut(true);
          void (async () => {
            await queryClient.cancelQueries(); queryClient.clear();
            try { await authService.logout(); } catch { toast.error("Signed out locally. The server could not confirm session revocation."); }
            await navigate({ to: "/login", replace: true });
            setSigningOut(false);
          })();
        }}>{signingOut ? "Signing out…" : "Sign out"}</DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
