import { createFileRoute } from "@tanstack/react-router";

import { ModulePlaceholderPage } from "@/features/module-placeholder";
import { reportsModule } from "@/features/reports/module";
import { requireSession } from "@/features/auth/guards";

export const Route = createFileRoute("/_workspace/reports")({
  beforeLoad: async () => { const { user } = await requireSession(); if (!user.roles.includes("ADMIN")) return requireSession("MANAGER"); return { user }; },
  head: () => ({
    meta: [
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
      { title: "Reports — NEXUS" },
      { name: "description", content: reportsModule.description },
      { property: "og:title", content: "Reports — NEXUS" },
      { property: "og:description", content: reportsModule.description },
    ],
  }),
  component: () => <ModulePlaceholderPage module={reportsModule} />,
});
