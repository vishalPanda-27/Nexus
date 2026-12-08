import { createFileRoute } from "@tanstack/react-router";
import { z } from "zod";
import { AuthLayout } from "@/features/auth/AuthLayout";
import { VerifyEmailPage } from "@/features/auth/EmailPages";
import { authHead } from "@/features/auth/metadata";
const searchSchema = z.object({ token: z.string().min(1).max(2048).optional() });
export const Route = createFileRoute("/verify-email")({
  validateSearch: (search): { token?: string | undefined } => searchSchema.parse(search),
  head: () => authHead("Email verification", "Securely manage your NEXUS account."),
  component: Page,
});
function Page() { const { token } = Route.useSearch(); return <AuthLayout><VerifyEmailPage token={token} /></AuthLayout>; }
