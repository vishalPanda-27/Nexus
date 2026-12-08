import { createFileRoute } from "@tanstack/react-router";
import { DashboardPage } from "@/features/dashboard/DashboardPage";
import { requireSession } from "@/features/auth/guards";
import { authHead } from "@/features/auth/metadata";
export const Route = createFileRoute("/_workspace/employee/dashboard")({
  beforeLoad: () => requireSession("EMPLOYEE"),
  head: () => authHead("Employee dashboard", "NEXUS employee workforce command deck."),
  component: DashboardPage,
});
