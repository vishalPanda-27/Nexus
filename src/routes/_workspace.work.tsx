import { createFileRoute, Outlet } from "@tanstack/react-router";

import { PageContainer } from "@/components/layout/PageContainer";
import { WorkspaceHeader } from "@/components/layout/WorkspaceHeader";
import { WorkNavigation } from "@/features/work/components/WorkNavigation";
import { workModule } from "@/features/work/module";

export const Route = createFileRoute("/_workspace/work")({
  head: () => ({
    meta: [
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
      { title: "Work — NEXUS" },
      { name: "description", content: workModule.description },
      { property: "og:title", content: "Work — NEXUS" },
      { property: "og:description", content: workModule.description },
    ],
  }),
  component: WorkLayout,
});

function WorkLayout() {
  return (
    <PageContainer>
      <WorkspaceHeader
        eyebrow="Module 02 / Work"
        title="Work Workspace"
        breadcrumbs={[{ label: "Nexus", to: "/dashboard" }, { label: "Work" }]}
      />
      <WorkNavigation />
      <Outlet />
    </PageContainer>
  );
}
