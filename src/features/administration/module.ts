import type { ModuleDefinition } from "@/features/module-placeholder";

export const administrationModule: ModuleDefinition = {
  code: "04",
  title: "Administration",
  description: "Accounts, departments, roles and system policies. Admin access only.",
  phase: "Phase 4",
  capabilities: ["Employee accounts", "Departments", "Roles and permissions", "System policies"],
};
