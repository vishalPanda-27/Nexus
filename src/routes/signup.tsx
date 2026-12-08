import { createFileRoute } from "@tanstack/react-router";
import { AuthLayout } from "@/features/auth/AuthLayout";
import { SignupForm } from "@/features/auth/SignupForm";
import { guestOnly } from "@/features/auth/guards";
import { authHead } from "@/features/auth/metadata";
export const Route = createFileRoute("/signup")({
  ssr: false, beforeLoad: guestOnly,
  head: () => authHead("Create account", "Create an employee account or join NEXUS through a manager invitation."),
  component: () => <AuthLayout><SignupForm /></AuthLayout>,
});
