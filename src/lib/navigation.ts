import {
  BriefcaseBusiness,
  ChartNoAxesColumn,
  Clock,
  ShieldCheck,
  type LucideIcon,
} from "lucide-react";

import type { Role } from "@/types/auth";

export interface NavItem {
  code: string;
  title: string;
  to: "/time" | "/work" | "/reports" | "/administration";
  icon: LucideIcon;
  /** Minimum role to display the item. Display hint only — the API enforces access. */
  minRole: Role;
}

export const NAV_ITEMS: NavItem[] = [
  { code: "01", title: "Time", to: "/time", icon: Clock, minRole: "EMPLOYEE" },
  { code: "02", title: "Work", to: "/work", icon: BriefcaseBusiness, minRole: "EMPLOYEE" },
  { code: "03", title: "Reports", to: "/reports", icon: ChartNoAxesColumn, minRole: "MANAGER" },
  {
    code: "04",
    title: "Administration",
    to: "/administration",
    icon: ShieldCheck,
    minRole: "ADMIN",
  },
];
