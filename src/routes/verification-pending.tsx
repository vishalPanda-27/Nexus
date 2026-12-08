import { createFileRoute } from "@tanstack/react-router";
import { AuthLayout } from "@/features/auth/AuthLayout";
import { EmailRequestPage } from "@/features/auth/EmailPages";
import { authHead } from "@/features/auth/metadata";
export const Route = createFileRoute("/verification-pending")({
  head: () => authHead("Verify your account", "Confirm your NEXUS email before accessing your workspace."),
  component: () => <AuthLayout><EmailRequestPage mode="pending" /></AuthLayout>,
});
