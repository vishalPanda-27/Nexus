import { describe, expect, it, vi } from "vitest";
import { signupSchema, sessionSchema, dashboardFor, canAccessRole } from "@/features/auth/contracts";
import type { Role } from "@/types/auth";
import { authService } from "@/features/auth/service";
import { guestOnly, requireSession } from "@/features/auth/guards";

const signup = { fullName: "Test User", email: "test@example.com", password: "SecurePassword123", confirmPassword: "SecurePassword123", role: "EMPLOYEE", invitationCode: "", terms: true };
describe("NEXUS registration policy", () => {
  it("permits employee signup", () => expect(signupSchema.safeParse(signup).success).toBe(true));
  it("rejects public ADMIN signup", () => expect(signupSchema.safeParse({ ...signup, role: "ADMIN" }).success).toBe(false));
  it("requires a manager invitation", () => expect(signupSchema.safeParse({ ...signup, role: "MANAGER" }).success).toBe(false));
  it("accepts a manager invitation for server validation", () => expect(signupSchema.safeParse({ ...signup, role: "MANAGER", invitationCode: "valid-invitation" }).success).toBe(true));
  it("requires terms acceptance", () => expect(signupSchema.safeParse({ ...signup, terms: false }).success).toBe(false));
  it("requires matching passwords", () => expect(signupSchema.safeParse({ ...signup, confirmPassword: "different" }).success).toBe(false));
});
const session = { accessToken: "unit-test-token", expiresAt: "2026-11-12T00:00:00.000Z", user: { id: "test-user", displayName: "Test", email: "test@example.com", roles: ["EMPLOYEE"], verified: true, enabled: true } };
describe("NEXUS session policies", () => {
  it("rejects unverified sessions", () => expect(sessionSchema.safeParse({ ...session, user: { ...session.user, verified: false } }).success).toBe(false));
  it("rejects disabled sessions", () => expect(sessionSchema.safeParse({ ...session, user: { ...session.user, enabled: false } }).success).toBe(false));
  it.each([["EMPLOYEE", "/employee/dashboard"], ["MANAGER", "/manager/dashboard"], ["ADMIN", "/admin/dashboard"]] as const)("redirects %s to %s", (role, path) => expect(dashboardFor([role])).toBe(path));
  it.each(["EMPLOYEE", "MANAGER", "ADMIN"] as Role[])("limits %s to its exact role dashboard", (role) => {
    for (const target of ["EMPLOYEE", "MANAGER", "ADMIN"] as Role[]) expect(canAccessRole([role], target)).toBe(role === target);
  });
  it("sends unauthenticated users to login", async () => { const spy = vi.spyOn(authService, "ensureSession").mockResolvedValue(null); await expect(requireSession()).rejects.toMatchObject({ options: { to: "/login" } }); spy.mockRestore(); });
  it("sends an employee away from an admin dashboard", async () => { const spy = vi.spyOn(authService, "ensureSession").mockResolvedValue(sessionSchema.parse(session)); await expect(requireSession("ADMIN")).rejects.toMatchObject({ options: { to: "/employee/dashboard" } }); spy.mockRestore(); });
  it("sends authenticated users away from login", async () => { const spy = vi.spyOn(authService, "ensureSession").mockResolvedValue(sessionSchema.parse(session)); await expect(guestOnly()).rejects.toMatchObject({ options: { to: "/employee/dashboard" } }); spy.mockRestore(); });
});