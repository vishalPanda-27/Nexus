import { createFileRoute } from "@tanstack/react-router";
import { AuthLayout } from "@/features/auth/AuthLayout";
import { LoginForm } from "@/features/auth/LoginForm";
import { guestOnly } from "@/features/auth/guards";
import { authHead } from "@/features/auth/metadata";
export const Route = createFileRoute("/login")({
  ssr: false, beforeLoad: guestOnly,
  head: () => authHead("Sign in", "Sign in to your NEXUS workforce account."),
  component: () => <AuthLayout><LoginForm /></AuthLayout>,
});
