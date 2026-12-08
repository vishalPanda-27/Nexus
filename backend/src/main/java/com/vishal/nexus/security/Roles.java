package com.vishal.nexus.security;

/**
 * Compile-time constants for @PreAuthorize expressions, e.g.
 * {@code @PreAuthorize(Roles.MANAGER)}. Hierarchy applies, so ADMIN passes MANAGER checks.
 */
public final class Roles {

    public static final String EMPLOYEE = "hasRole('EMPLOYEE')";
    public static final String MANAGER = "hasRole('MANAGER')";
    public static final String ADMIN = "hasRole('ADMIN')";

    private Roles() {
    }
}
