import { createFileRoute } from "@tanstack/react-router";
import { PageContainer } from "@/components/layout/PageContainer";
import { WorkspaceHeader } from "@/components/layout/WorkspaceHeader";
import { NotificationsPage } from "@/features/notifications/components/NotificationsPage";

const description =
  "Your NEXUS notifications for work, meetings, attendance and system announcements, with delivery preferences.";
export const Route = createFileRoute("/_workspace/notifications")({
  head: () => ({
    meta: [
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
      { title: "Notifications — NEXUS" },
      { name: "description", content: description },
      { property: "og:title", content: "Notifications — NEXUS" },
      { property: "og:description", content: description },
    ],
  }),
  component: () => (
    <PageContainer>
      <WorkspaceHeader
        eyebrow="Signal feed"
        title="Notifications"
        breadcrumbs={[{ label: "Nexus", to: "/dashboard" }, { label: "Notifications" }]}
      />
      <NotificationsPage />
    </PageContainer>
  ),
});
