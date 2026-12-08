import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { UsersPage } from "@/features/administration/pages/UsersPage";

export const Route = createFileRoute("/_workspace/administration/users")({
  head: () => authHead("User directory", "NEXUS accounts, roles and account status."),
  component: UsersPage,
});
