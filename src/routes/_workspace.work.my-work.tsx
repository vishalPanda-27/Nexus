import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { MyWorkPage } from "@/features/work/pages/MyWorkPage";

export const Route = createFileRoute("/_workspace/work/my-work")({
  head: () => authHead("My work", "NEXUS personal work profile, skills and current assignments."),
  component: MyWorkPage,
});
