import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { WorkOverviewPage } from "@/features/work/pages/WorkOverviewPage";

export const Route = createFileRoute("/_workspace/work/")({
  head: () => authHead("Work overview", "NEXUS assignments, deadlines and approved project progress."),
  component: WorkOverviewPage,
});
