import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { WorkTasksPage } from "@/features/work/pages/WorkTasksPage";

export const Route = createFileRoute("/_workspace/work/tasks")({
  head: () => authHead("Work tasks", "NEXUS task board grouped by status."),
  component: WorkTasksPage,
});
