/**
 * Role convention shared with backend enum com.vishal.nexus.security.Role.
 * Frontend checks are for display only; the backend enforces authorization.
 */
export const ROLES = ["EMPLOYEE", "MANAGER", "ADMIN"] as const;
export type Role = (typeof ROLES)[number];

/** ADMIN > MANAGER > EMPLOYEE, matching SecurityConfig#roleHierarchy. */
const RANK: Record<Role, number> = { EMPLOYEE: 0, MANAGER: 1, ADMIN: 2 };

export function hasRole(userRoles: readonly Role[], required: Role): boolean {
  return userRoles.some((r) => RANK[r] >= RANK[required]);
}

export interface SessionUser {
  id: string;
  displayName: string;
  email: string;
  roles: Role[];
}
