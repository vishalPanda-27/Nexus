import { createFileRoute } from "@tanstack/react-router";
import { DashboardPage } from "@/features/dashboard/DashboardPage";
import { requireSession } from "@/features/auth/guards";
import { authHead } from "@/features/auth/metadata";
export const Route = createFileRoute("/_workspace/manager/dashboard")({
  beforeLoad: () => requireSession("MANAGER"),
  head: () => authHead("Manager dashboard", "NEXUS manager workforce command deck."),
  component: DashboardPage,
});
