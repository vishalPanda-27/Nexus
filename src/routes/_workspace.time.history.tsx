import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { TimeHistoryPage } from "@/features/time/pages/TimeHistoryPage";

export const Route = createFileRoute("/_workspace/time/history")({
  head: () => authHead("Time history", "NEXUS personal attendance records and meeting history."),
  component: TimeHistoryPage,
});
