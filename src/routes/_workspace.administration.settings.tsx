import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { AdminSettingsPage } from "@/features/administration/pages/AdminSettingsPage";

export const Route = createFileRoute("/_workspace/administration/settings")({
  head: () =>
    authHead(
      "Organization settings",
      "NEXUS organization timezone, work policy and invitation defaults.",
    ),
  component: AdminSettingsPage,
});
