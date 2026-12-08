import { z } from "zod";
import type { Role } from "@/types/auth";

export const emailSchema = z.string().trim().email("Enter a valid email address.").max(254);
export const passwordSchema = z.string().min(12, "Use at least 12 characters.").max(72, "Use no more than 72 characters.");
export const loginSchema = z.object({ email: emailSchema, password: z.string().min(1, "Enter your password.").max(72), rememberMe: z.boolean() });
export const signupSchema = z.object({
  fullName: z.string().trim().min(2, "Enter your full name.").max(100),
  email: emailSchema,
  password: passwordSchema,
  confirmPassword: z.string(),
  role: z.enum(["EMPLOYEE", "MANAGER"]),
  invitationCode: z.string().trim().max(128),
  terms: z.boolean().refine(Boolean, "Accept the terms to continue."),
}).superRefine((data, ctx) => {
  if (data.password !== data.confirmPassword) ctx.addIssue({ code: "custom", path: ["confirmPassword"], message: "Passwords do not match." });
  if (data.role === "MANAGER" && !data.invitationCode) ctx.addIssue({ code: "custom", path: ["invitationCode"], message: "A manager invitation code is required." });
});
export type LoginRequest = z.infer<typeof loginSchema>;
export type SignupValues = z.infer<typeof signupSchema>;
export type RegisterRequest = Omit<SignupValues, "confirmPassword" | "terms"> & { termsAccepted: true };
export const sessionSchema = z.object({
  accessToken: z.string().min(1),
  expiresAt: z.string().datetime(),
  user: z.object({ id: z.string().min(1), displayName: z.string(), email: emailSchema, roles: z.array(z.enum(["EMPLOYEE", "MANAGER", "ADMIN"])).min(1), verified: z.literal(true), enabled: z.literal(true) }),
});
export type AuthSession = z.infer<typeof sessionSchema>;
export const DASHBOARDS = { EMPLOYEE: "/employee/dashboard", MANAGER: "/manager/dashboard", ADMIN: "/admin/dashboard" } as const;
export function primaryRole(roles: readonly Role[]): Role {
  if (roles.includes("ADMIN")) return "ADMIN";
  if (roles.includes("MANAGER")) return "MANAGER";
  return "EMPLOYEE";
}
export function dashboardFor(roles: readonly Role[]) { return DASHBOARDS[primaryRole(roles)]; }
export function canAccessRole(roles: readonly Role[], role: Role) { return primaryRole(roles) === role; }