import { createFileRoute, Outlet } from "@tanstack/react-router";

import { PageContainer } from "@/components/layout/PageContainer";
import { WorkspaceHeader } from "@/components/layout/WorkspaceHeader";
import { administrationModule } from "@/features/administration/module";
import { AdminNavigation } from "@/features/administration/components/AdminNavigation";
import { requireSession } from "@/features/auth/guards";

export const Route = createFileRoute("/_workspace/administration")({
  beforeLoad: () => requireSession("ADMIN"),
  head: () => ({
    meta: [
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
      { title: "Administration — NEXUS" },
      { name: "description", content: administrationModule.description },
      { property: "og:title", content: "Administration — NEXUS" },
      { property: "og:description", content: administrationModule.description },
    ],
  }),
  component: AdministrationLayout,
});

function AdministrationLayout() {
  return (
    <PageContainer>
      <WorkspaceHeader
        eyebrow="Module 04 / Administration"
        title="Administration"
        description={administrationModule.description}
        breadcrumbs={[{ label: "Nexus", to: "/dashboard" }, { label: "Administration" }]}
      />
      <AdminNavigation />
      <Outlet />
    </PageContainer>
  );
}
