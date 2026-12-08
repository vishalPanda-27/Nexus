package com.vishal.nexus.security;

/**
 * NEXUS role convention.
 * <ul>
 *   <li>Enum name is the canonical role (stored in DB and JWT "roles" claim).</li>
 *   <li>Spring authority is "ROLE_" + name, so hasRole("ADMIN") works.</li>
 *   <li>Hierarchy: ADMIN &gt; MANAGER &gt; EMPLOYEE (see SecurityConfig#roleHierarchy).</li>
 * </ul>
 */
public enum Role {
    EMPLOYEE,
    MANAGER,
    ADMIN;

    public static final String PREFIX = "ROLE_";

    public String authority() {
        return PREFIX + name();
    }
}
