import { describe, expect, it } from "vitest";
import { validateInviteEmail } from "@/features/administration/contracts";

describe("manager invitation email", () => {
  it("requires an email", () => expect(validateInviteEmail("  ")).toBe("Email is required"));
  it("rejects malformed emails", () =>
    expect(validateInviteEmail("manager@")).toBe("Enter a valid email address"));
  it("accepts a valid email", () => expect(validateInviteEmail("lead@nexus.io")).toBeNull());
});
