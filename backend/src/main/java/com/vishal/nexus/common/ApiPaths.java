package com.vishal.nexus.common;

/** Central API path constants. Every controller maps under {@link #API_V1}. */
public final class ApiPaths {

    public static final String API_V1 = "/api/v1";
    public static final String HEALTH = API_V1 + "/health";
    public static final String AUTH = API_V1 + "/auth";
    public static final String ADMIN = API_V1 + "/admin";
    public static final String REPORTS = API_V1 + "/reports";

    private ApiPaths() {
    }
}
