# NEXUS — Administration Stage 2

## Purpose and stage boundary

Adds real, admin-only Spring Boot APIs to create, list and revoke email-bound manager invitations and inspect the user directory. Stops before Stage 3: the existing Administration screens still display unavailable states, and invitation-link prefilling, user editing and organization settings are not implemented.

No frontend files, authentication routes, Spring configuration, dependency versions, original CMS database or previous Flyway migration files were replaced.

## Features and responsibilities

- Spring Security checks ADMIN on both the controller and service; the existing JWT filter reloads enabled/verified status and current roles for every request.
- Invitation creation returns a cryptographically random 256-bit code once. Only its SHA-256 hash is persisted. No code or hash is exposed by listing/revocation APIs or stored in audit events.
- Expiry choices match the Stage 1 form: 24, 72 or 168 hours. Existing-account emails are rejected. Emails are normalized to lowercase.
- Pending invitations can be revoked; repeated revocation returns the same revoked state without a second audit. Consumed/expired invitations cannot be revoked.
- Revocation uses the same database row lock as redemption. An invitation cannot successfully be both redeemed and revoked in concurrent requests.
- Listing supports status filtering, literal case-insensitive email search, stable newest-first ordering and pagination. The directory supports name/email search, role and account-status filters.
- The directory returns only identity, display name, email, role(s), account status and creation date. No passwords or session credentials.
- Invitation writes have a bounded, per-administrator, single-instance limiter using the existing `NEXUS_AUTH_RATE_LIMIT` setting (default 20 writes/minute). This is distinct from the existing authentication IP limiter. Use shared storage before running multiple backend instances.
- Creation and first revocation record actor, invitation ID, action and time in the same transaction. No audit browsing/editing endpoint is added.
- Manager signup still requires email verification and an active, verified administrator issuer. Public ADMIN signup is still forbidden.
- Multiple invitations for one unregistered email are permitted; revoke obsolete codes when replacing an invitation. Account uniqueness and single-use redemption still prevent creating duplicate accounts.

Frontend integration remains Stage 3. For now an administrator uses the APIs, securely shares the code, and the recipient enters it in the existing manager signup form. Issuance does not send invitation email automatically; existing account verification mail remains unchanged.

## Exact file tree

```text
backend/
  ADMINISTRATION_INTEGRATION.md                         new
  src/main/java/com/vishal/nexus/
    administration/
      AdminDtos.java                                   new
      AdminInvitationRepository.java                   new
      AdminUserRepository.java                         new
      AdminAudit.java                                  new
      AdminAuditRepository.java                        new
      AdminWriteLimiter.java                           new
      AdminService.java                                new
      AdminController.java                             new
    auth/
      ManagerInvitation.java                           updated
      AuthService.java                                 updated
    exceptions/
      GlobalExceptionHandler.java                      updated
  src/main/resources/db/migration/
    V9__administration.sql                             new
  src/test/java/com/vishal/nexus/
    administration/
      AdminIntegrationTest.java                        new
      AdminWriteLimiterTest.java                       new
    auth/
      AuthServiceTest.java                             updated
AGENTS.md                                              updated
roadmap.md                                             updated
```

All delivered source files contain complete content, not patches or replacement-project archives. No new dependencies are needed: the existing Spring Web, Security, JPA, Validation, Flyway, MySQL, Lombok, JUnit and Mockito dependencies are reused.

## Existing-file modifications

| File | Why it changes | Specific change |
|---|---|---|
| `ManagerInvitation.java` | Persist lifecycle metadata without destroying the original expiry | Adds `createdAt` and nullable `revokedAt`; new records initialize creation time |
| `AuthService.java` | Prevent revoked invitations from granting MANAGER | Adds `revokedAt != null` to the existing locked invitation eligibility check |
| `GlobalExceptionHandler.java` | Invalid numeric query parameters must not return 500 | Maps argument conversion errors to a 400 `ApiResponse` with field details |
| `AuthServiceTest.java` | Regression coverage for the new signup security rule | Adds revoked-invitation rejection test |
| `AGENTS.md` | Keep future modules consistent with the security boundary | Records admin feature, shared locks, one-time code disclosure and transactional audit rule |
| `roadmap.md` | Record stage completion and preserve stopping point | Marks Administration Stage 2 complete, keeps Stage 3 unstarted |

## Database changes

Flyway V9 adds `manager_invitations.created_at`, `revoked_at`, email/creation indexes and `administration_audit` with foreign keys to users and invitations and an action constraint.

Older invitations have no recorded issue date. Their `created_at` is backfilled with migration time, not a fabricated historical issue date. Existing hashes, consumed timestamps and expiry deadlines are preserved. Hibernate remains `ddl-auto=validate`; never edit or rerun V2–V8 manually.

## APIs

All endpoints require a verified/enabled ADMIN bearer session and use the existing `/api/v1` envelope. Do not put bearer tokens or invitation codes in URLs or logs. Admin responses set `Cache-Control: no-store`.

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/admin/invitations` | Paginated invitations |
| POST | `/api/v1/admin/invitations` | Issue manager code |
| POST | `/api/v1/admin/invitations/{id}/revoke` | Revoke a pending invitation |
| GET | `/api/v1/admin/users` | Paginated user directory |

### Create an invitation

Request:

```json
{"email":"new.manager@example.com","expiresInHours":72}
```

Response shape (symbolic IDs/code, not usable credentials):

```json
{
  "success": true,
  "data": {
    "invitation": {
      "id": "invitation-uuid",
      "email": "new.manager@example.com",
      "status": "PENDING",
      "issuedBy": "admin-uuid",
      "createdAt": "2026-11-20T18:00:00Z",
      "expiresAt": "2026-11-23T18:00:00Z",
      "consumedAt": null
    },
    "invitationCode": "ONE_TIME_CODE_RETURNED_ONLY_HERE"
  },
  "timestamp": "2026-11-20T18:00:00Z"
}
```

### Lists and filters

- Common: `search`, zero-based `page` (0–100000), `size` (1–100); defaults page 0/size 20.
- Invitations: `status=ALL|PENDING|CONSUMED|EXPIRED|REVOKED`.
- Users: `role=ALL|EMPLOYEE|MANAGER|ADMIN`, `status=ALL|ACTIVE|PENDING_VERIFICATION|DISABLED`.
- Search length must not exceed 254 characters; SQL wildcard characters are escaped and treated literally.
- Data: `{ "items": [...], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }`.
- Invitation items match the summary above, without `invitationCode`.
- User item: `{ "id": "user-uuid", "name": "Example Manager", "email": "manager@example.com", "roles": ["MANAGER"], "status": "ACTIVE", "createdAt": "2026-11-20T18:00:00Z" }`.
- Disabled takes precedence over awaiting verification. Revoked takes precedence over expired; consumed is the accepted state.
- Revocation returns the invitation summary with `status=REVOKED`, retaining the original expiry.

### Failures

| Status | Situation / code |
|---|---|
| 400 | Invalid email/body (`VALIDATION_FAILED`), unsupported expiry (`INVALID_EXPIRY`), filter/search/pagination (`INVALID_FILTER`, `INVALID_SEARCH`, `INVALID_PAGINATION`) |
| 401 | Missing/invalid session or disabled account (`UNAUTHORIZED`) |
| 403 | Authenticated non-admin (`FORBIDDEN`); revoked/expired/wrong-email code on manager signup (`INVALID_INVITATION`) |
| 404 | Unknown invitation (`NOT_FOUND`) |
| 409 | Registered recipient (`ACCOUNT_EXISTS`); consumed/expired revocation (`INVITATION_NOT_PENDING`) |
| 429 | Per-admin write limit exceeded (`RATE_LIMITED`); retry next minute |

Example failure envelope:

```json
{"success":false,"message":"This email already has an account.","error":{"code":"ACCOUNT_EXISTS","status":409,"path":"/api/v1/admin/invitations"},"timestamp":"2026-11-20T18:00:00Z"}
```

## Linux manual integration

1. Stop your local Spring Boot process. Back up the existing files being updated; keep your local configuration and credentials.
2. At your existing repository root, create the new directories:

```bash
mkdir -p backend/src/main/java/com/vishal/nexus/administration
mkdir -p backend/src/test/java/com/vishal/nexus/administration
```

3. Copy each delivered file to its exact path in the tree above. Replace only the explicitly updated files; do not replace `backend/`, `src/`, configuration or repository metadata wholesale. If you have local edits to a changed file, integrate the documented change before using the full updated version.
4. Keep your existing `NEXUS_*` environment (MySQL NEXUS database, SMTP, origin/CORS, JWT and organization policy). No new required production variables or dependency installation are introduced.
5. Run the existing backend with Java 21:

```bash
# At the repository root, after loading your existing environment:
mvn -f backend/pom.xml spring-boot:run
```

Flyway automatically applies V9 on startup. The normal backend remains port 8081; your local MySQL remains port 3308. Never point it at the original CMS database.

6. Use your real admin session (there is no public administrator signup or seeded production admin). With `ADMIN_ACCESS_TOKEN` set privately to its current access token:

```bash
# Listing is safe; never log creation responses containing a new invitation code.
curl --fail-with-body -sS \
  -H "Authorization: Bearer $ADMIN_ACCESS_TOKEN" \
  'http://localhost:8081/api/v1/admin/invitations?status=PENDING&page=0&size=20'

curl --fail-with-body -sS \
  -H "Authorization: Bearer $ADMIN_ACCESS_TOKEN" \
  'http://localhost:8081/api/v1/admin/users?role=MANAGER&status=ACTIVE'
```

To create, submit the JSON above to `POST /admin/invitations` with that same bearer header. Store the one-time response securely; share the code only with its intended recipient. The recipient selects MANAGER in the existing signup form and enters the code, verifies email and signs in. Sending a revoke POST with no body cancels the selected pending code.

## Tests and verified results

Use a separate disposable NEXUS test database, never the normal NEXUS or CMS database. Load the existing required `NEXUS_*` variables for that isolated database and set:

```bash
export NEXUS_ADMIN_INTEGRATION=true
export NEXUS_ATTENDANCE_INTEGRATION=true
export NEXUS_AVAILABILITY_INTEGRATION=true
# Test-only organizational policy values:
export NEXUS_ORGANIZATION_TIMEZONE=UTC
export NEXUS_DAILY_WORK_MINUTES=480
# Allows the multi-module test suite to perform many requests in one minute:
export NEXUS_AUTH_RATE_LIMIT=200
mvn -f backend/pom.xml test
bunx vitest run
```

The default rate of 20 is separately asserted in `AdminWriteLimiterTest`; do not copy the test rate override into production unless deliberately intended.

Verified in the isolated environment:

- **121 backend tests, 0 failures/errors/skips**; **55 frontend tests passed**. Preview reports build OK.
- **14 new MySQL-backed administration tests**, plus the limiter test and revoked-signup regression test.
- Real admin password login → invitation creation → manager registration → verification → real manager password login → authorized Work read; manager admin access rejected. Verification mail delivery was mocked and its real verification token used; external SMTP delivery is not claimed.
- Admin-only enforcement on every new endpoint; current disabled/demoted account state invalidates old JWT privileges.
- Expiry values, hashing/non-disclosure, email binding, audit counts, status/role filters, pagination, failure envelopes and original expiry preservation on revoke.
- Simultaneous revoke/revoke and redeem/revoke checks passed, then both concurrency checks passed a separate repeat.
- Clean MySQL schema migrated through V1–V9 and Hibernate validation succeeded. Legacy-row backfill logic is documented; a separate populated legacy-database upgrade was not executed.

The new screens' end-to-end workflow is intentionally **not verified** because screen connection belongs to Stage 3. Settings persistence, account enable/disable or role editing, admin bootstrapping, automatic invitation emails, production hosting and multi-instance load testing remain outside Stage 2.

## Database verification (no credentials/token hashes)

Run against your NEXUS database using your usual local MySQL login:

```sql
SELECT version, description, success FROM flyway_schema_history WHERE version = '9';
SHOW COLUMNS FROM manager_invitations;
SELECT id, email, issued_by, created_at, expires_at, consumed_at, revoked_at
FROM manager_invitations ORDER BY created_at DESC LIMIT 20;
SELECT actor_id, invitation_id, action, occurred_at
FROM administration_audit ORDER BY occurred_at DESC LIMIT 20;
SELECT u.id, u.email, u.verified, u.enabled, r.role
FROM users u JOIN user_roles r ON r.user_id = u.id WHERE r.role = 'MANAGER';
```

**Stopped after Administration Stage 2. Stage 3 requires explicit approval.**