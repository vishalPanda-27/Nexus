import type { Role } from "@/types/auth";

export type InvitationStatus = "PENDING" | "CONSUMED" | "EXPIRED" | "REVOKED";
export type AccountStatus = "ACTIVE" | "PENDING_VERIFICATION" | "DISABLED";

/** Planned Stage 2 contract: GET/POST /api/v1/admin/invitations. */
export interface ManagerInvitationSummary {
  id: string;
  email: string;
  status: InvitationStatus;
  issuedBy: string;
  createdAt: string;
  expiresAt: string;
  consumedAt: string | null;
}

/** Planned Stage 2 contract: GET /api/v1/admin/users. */
export interface AdminUserSummary {
  id: string;
  name: string;
  email: string;
  roles: Role[];
  status: AccountStatus;
  createdAt: string;
}

export const INVITATION_LABEL: Record<InvitationStatus, string> = {
  PENDING: "Pending",
  CONSUMED: "Accepted",
  EXPIRED: "Expired",
  REVOKED: "Revoked",
};
export const ACCOUNT_LABEL: Record<AccountStatus, string> = {
  ACTIVE: "Active",
  PENDING_VERIFICATION: "Awaiting verification",
  DISABLED: "Disabled",
};
export const INVITATION_FILTERS = ["ALL", "PENDING", "CONSUMED", "EXPIRED", "REVOKED"] as const;
export const ROLE_FILTERS = ["ALL", "EMPLOYEE", "MANAGER", "ADMIN"] as const;
export const EXPIRY_OPTIONS = [24, 72, 168] as const;

export function validateInviteEmail(value: string): string | null {
  const email = value.trim();
  if (!email) return "Email is required";
  if (email.length > 254 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email))
    return "Enter a valid email address";
  return null;
}
