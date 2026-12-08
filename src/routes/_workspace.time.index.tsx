import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { TimeOverviewPage } from "@/features/time/pages/TimeOverviewPage";

export const Route = createFileRoute("/_workspace/time/")({
  head: () =>
    authHead("Time overview", "NEXUS personal attendance, working hours and upcoming meetings."),
  component: TimeOverviewPage,
});
