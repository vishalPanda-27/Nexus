import { redirect } from "@tanstack/react-router";
import type { ReactNode } from "react";
import type { Role } from "@/types/auth";
import { authService } from "./service";
import { dashboardFor, canAccessRole } from "./contracts";
import { useSession } from "@/contexts/session-context";

export async function requireSession(role?: Role) {
  const session = await authService.ensureSession();
  if (!session) throw redirect({ to: "/login" });
  if (role && !canAccessRole(session.user.roles, role)) throw redirect({ to: dashboardFor(session.user.roles) });
  return { user: session.user };
}
export async function guestOnly() {
  const session = await authService.ensureSession();
  if (session) throw redirect({ to: dashboardFor(session.user.roles) });
}
export function AuthGuard({ children }: { children: ReactNode }) {
  const { status } = useSession();
  return status === "authenticated" ? children : null;
}
export function ProtectedRoute({ role, children }: { role?: Role; children: ReactNode }) {
  const { user } = useSession();
  return user && (!role || canAccessRole(user.roles, role)) ? <AuthGuard>{children}</AuthGuard> : null;
}