package com.vishal.nexus.health;

import java.time.Instant;

public record HealthResponse(String status, String application, String database, Instant time) {
    public static final String UP = "UP";
    public static final String DOWN = "DOWN";
}
