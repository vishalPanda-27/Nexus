package com.vishal.nexus.health;

import java.sql.Connection;
import java.time.Instant;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class HealthService {

    private static final int DB_TIMEOUT_SECONDS = 2;

    private final DataSource dataSource;

    @Value("${spring.application.name}")
    private String applicationName;

    public HealthResponse check() {
        return new HealthResponse(HealthResponse.UP, applicationName, databaseStatus(), Instant.now());
    }

    private String databaseStatus() {
        try (Connection c = dataSource.getConnection()) {
            return c.isValid(DB_TIMEOUT_SECONDS) ? HealthResponse.UP : HealthResponse.DOWN;
        } catch (Exception ex) {
            log.warn("Database health check failed: {}", ex.getMessage());
            return HealthResponse.DOWN;
        }
    }
}
