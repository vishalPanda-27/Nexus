import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { InvitationsPage } from "@/features/administration/pages/InvitationsPage";

export const Route = createFileRoute("/_workspace/administration/")({
  head: () => authHead("Manager invitations", "Issue and track NEXUS manager account invitations."),
  component: InvitationsPage,
});
