import { createFileRoute, redirect } from "@tanstack/react-router";
import { authService } from "@/features/auth/service";
import { dashboardFor } from "@/features/auth/contracts";

export const Route = createFileRoute("/")({
  ssr: false,
  head: () => ({
    meta: [
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
      { title: "NEXUS — Workforce Coordination" },
      {
        name: "description",
        content: "NEXUS: workforce coordination and employee availability management.",
      },
      { property: "og:title", content: "NEXUS — Workforce Coordination" },
      {
        property: "og:description",
        content: "Workforce coordination and employee availability management.",
      },
    ],
  }),
  beforeLoad: async () => {
    const session = await authService.ensureSession();
    throw redirect({ to: session ? dashboardFor(session.user.roles) : "/login" });
  },
});
