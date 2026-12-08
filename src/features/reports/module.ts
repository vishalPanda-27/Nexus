import type { ModuleDefinition } from "@/features/module-placeholder";

export const reportsModule: ModuleDefinition = {
  code: "03",
  title: "Reports",
  description: "Team and administrative reporting. Manager access and above.",
  phase: "Phase 5",
  capabilities: ["Team availability reports", "Meeting load", "Administrative reports", "Exports"],
};
