import { Outlet, createFileRoute } from "@tanstack/react-router";

import { AppShell } from "@/components/layout/AppShell";
import { requireSession, AuthGuard } from "@/features/auth/guards";

/**
 * Pathless layout for the authenticated workspace.
 * Phase 1 adds a beforeLoad session guard here (redirect to /login when signed out).
 */
export const Route = createFileRoute("/_workspace")({
  ssr: false,
  beforeLoad: () => requireSession(),
  component: WorkspaceLayout,
});

function WorkspaceLayout() {
  return (
    <AuthGuard><AppShell>
      <Outlet />
    </AppShell></AuthGuard>
  );
}
