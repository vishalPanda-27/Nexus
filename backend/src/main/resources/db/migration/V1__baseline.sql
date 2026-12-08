-- NEXUS Phase 0 baseline migration.
-- Establishes the Flyway history and a minimal connectivity marker.
-- Business tables (users, departments, availability, ...) are added in later phases
-- as new versioned migrations (V2__..., V3__...). Never edit an applied migration.

CREATE TABLE system_metadata (
    meta_key   VARCHAR(100) NOT NULL PRIMARY KEY,
    meta_value VARCHAR(255) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO system_metadata (meta_key, meta_value) VALUES ('schema.phase', '0');
