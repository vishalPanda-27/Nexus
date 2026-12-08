import { createFileRoute, redirect } from "@tanstack/react-router";
import { requireSession } from "@/features/auth/guards";
import { dashboardFor } from "@/features/auth/contracts";

import { DashboardPage } from "@/features/dashboard/DashboardPage";

export const Route = createFileRoute("/_workspace/dashboard")({
  beforeLoad: async () => { const { user } = await requireSession(); throw redirect({ to: dashboardFor(user.roles) }); },
  head: () => ({
    meta: [
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
      { title: "Command Deck — NEXUS" },
      { name: "description", content: "NEXUS workforce coordination command deck." },
      { property: "og:title", content: "Command Deck — NEXUS" },
      { property: "og:description", content: "NEXUS workforce coordination command deck." },
    ],
  }),
  component: DashboardPage,
});
