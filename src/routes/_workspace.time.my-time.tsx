import { createFileRoute } from "@tanstack/react-router";
import { authHead } from "@/features/auth/metadata";
import { MyTimePage } from "@/features/time/pages/MyTimePage";

export const Route = createFileRoute("/_workspace/time/my-time")({
  head: () => authHead("My Time", "NEXUS personal attendance and availability calendar."),
  component: MyTimePage,
});
