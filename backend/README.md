# NEXUS backend

Java 21 · Spring Boot 3.5.15 · MySQL · Flyway · JWT.

```bash
export NEXUS_DB_PASSWORD=...           # see .env.example for all variables
export NEXUS_JWT_SECRET=$(openssl rand -base64 32)
mvn test
mvn spring-boot:run                    # http://localhost:8081/api/v1/health
```

Swagger UI: `http://localhost:8081/api/v1/swagger-ui.html`

## Pending (Phase 1+)
- `auth` module: login/refresh endpoints issuing tokens via `JwtService`.
- `user` module: users + user_roles tables (Flyway V2), `UserDetailsService`.
- Department / permission tables.
