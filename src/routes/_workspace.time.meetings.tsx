import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { MeetingsPage } from "@/features/meetings/pages/MeetingsPage";

export const Route = createFileRoute("/_workspace/time/meetings")({
  head: () =>
    authHead("Time meetings", "NEXUS meeting calendar, invitations and meeting schedules."),
  component: MeetingsPage,
});
