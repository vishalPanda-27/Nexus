import { createFileRoute, Outlet } from "@tanstack/react-router";

import { PageContainer } from "@/components/layout/PageContainer";
import { WorkspaceHeader } from "@/components/layout/WorkspaceHeader";
import { TimeNavigation } from "@/features/time/components/TimeNavigation";
import { timeModule } from "@/features/time/module";

export const Route = createFileRoute("/_workspace/time")({
  head: () => ({
    meta: [
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
      { title: "Time — NEXUS" },
      { name: "description", content: timeModule.description },
      { property: "og:title", content: "Time — NEXUS" },
      { property: "og:description", content: timeModule.description },
    ],
  }),
  component: TimeLayout,
});

function TimeLayout() {
  return (
    <PageContainer>
      <WorkspaceHeader
        eyebrow="Module 01 / Time"
        title="Time Workspace"
        breadcrumbs={[{ label: "Nexus", to: "/dashboard" }, { label: "Time" }]}
      />
      <TimeNavigation />
      <Outlet />
    </PageContainer>
  );
}
