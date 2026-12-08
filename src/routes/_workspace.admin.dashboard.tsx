import { createFileRoute } from "@tanstack/react-router";
import { DashboardPage } from "@/features/dashboard/DashboardPage";
import { requireSession } from "@/features/auth/guards";
import { authHead } from "@/features/auth/metadata";
export const Route = createFileRoute("/_workspace/admin/dashboard")({
  beforeLoad: () => requireSession("ADMIN"),
  head: () => authHead("Admin dashboard", "NEXUS admin workforce command deck."),
  component: DashboardPage,
});
