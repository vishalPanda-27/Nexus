import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { WorkProjectsPage } from "@/features/work/pages/WorkProjectsPage";

export const Route = createFileRoute("/_workspace/work/projects")({
  head: () => authHead("Work projects", "NEXUS active projects and team work overview."),
  component: WorkProjectsPage,
});
