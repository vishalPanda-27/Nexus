import { createFileRoute } from "@tanstack/react-router";
import { AuthLayout } from "@/features/auth/AuthLayout";
import { EmailRequestPage } from "@/features/auth/EmailPages";
import { authHead } from "@/features/auth/metadata";
export const Route = createFileRoute("/forgot-password")({
  head: () => authHead("Forgot password", "Request a secure password reset for your NEXUS account."),
  component: () => <AuthLayout><EmailRequestPage mode="forgot" /></AuthLayout>,
});
