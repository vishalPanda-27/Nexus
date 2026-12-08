import type { ModuleDefinition } from "@/features/module-placeholder";

export const timeModule: ModuleDefinition = {
  code: "01",
  title: "Time",
  description: "Personal availability, schedules, team availability windows and meetings.",
  phase: "Phase 1",
  capabilities: [
    "Personal availability",
    "Working hours",
    "Team availability view",
    "Time-off windows",
    "Schedule meetings",
    "Availability matching",
    "Team meetings",
    "Invitations",
  ],
};
