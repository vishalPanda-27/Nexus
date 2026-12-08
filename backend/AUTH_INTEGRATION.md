# NEXUS — Sign-in and account creation integration

## Overview
This module completes Phase 0 authentication only. Existing frontend forms, layouts, guards, role dashboards, API envelope and JWT helpers are reused. The frontend stays at the repository root. The backend stays in `backend/`, under `com.vishal.nexus.auth` and `com.vishal.nexus.user`. No replacement project is supplied.

Includes real employee signup, email-bound administrator-issued manager invitations, profile/name storage, verification/resend, BCrypt login, current database roles, HttpOnly refresh cookies, rotation/reuse detection, logout, trusted origins and a bounded IP rate limiter. Database roles live separately from accounts. No public ADMIN registration and no default administrator credentials.

Dependencies: existing JPA, security, JWT and validation plus `spring-boot-starter-mail` (added to the existing Maven file). MySQL 8.4, Java 21, Maven and a working SMTP server are required. There is no dependency on Lovable Cloud or a CMS database.

## Files and integration
The accompanying individual-file delivery contains every new file and the COMPLETE updated contents of every modified file. Copy only those paths into your local repository; do not replace your whole project. Back up or compare local edits before replacing a modified file. If your local files diverged from these originals, merge the explained additions rather than losing your local code.

New Java source:
- `backend/src/main/java/com/vishal/nexus/user/{User,UserRole,UserRepository}.java`
- `backend/src/main/java/com/vishal/nexus/auth/{AuthController,AuthService,AuthDtos,AuthMapper,AuthProperties,AuthCookieService,AuthOriginFilter,AuthRateLimitFilter,AuthMailService,RefreshToken,RefreshTokenRepository,VerificationToken,VerificationTokenRepository,ManagerInvitation,ManagerInvitationRepository}.java`
- `backend/src/main/resources/db/migration/V2__authentication.sql`
- `backend/src/test/java/com/vishal/nexus/auth/{AuthServiceTest,AuthControllerTest,AuthSecurityTest}.java`
- `backend/AUTH_INTEGRATION.md`

Modified existing files and reasons:
- `backend/pom.xml`: add Spring mail support; preserve existing dependencies/plugins.
- `backend/src/main/resources/application.yml`: add environment-driven SMTP/auth settings and require explicit DB identity/CORS origins; retain Flyway validation and existing API configuration.
- `backend/.env.example`: document local mail and cookie settings, without credentials.
- `backend/src/main/java/com/vishal/nexus/security/JwtService.java`: expose verified expiry for the existing session response.
- `backend/src/main/java/com/vishal/nexus/security/JwtAuthenticationFilter.java`: reload current verified/enabled account and authoritative roles before accepting JWT requests.
- `backend/src/main/java/com/vishal/nexus/security/config/SecurityConfig.java`: credentialed explicit-origin CORS, auth Origin checks and request throttling; retain stateless JWT/security hierarchy.
- `backend/src/test/java/com/vishal/nexus/security/SecurityConfigTest.java`: supply current account lookup and auth configuration without weakening prior role checks.
- `src/features/auth/README.md`: document the implemented contract rather than a provisional one.
- `AGENTS.md`: record persistence, security and runtime boundaries.
- `roadmap.md`: record verification and remaining unrelated work.

Create the `auth`, `user` and auth test directories if absent, copy new files, and merge the modified files above. Do not edit V1 or erase an existing database. If your local migration version V2 is already occupied, rename this new migration to the next unused version before its first application. Never rename or edit an applied migration.

## Linux local startup
Run commands from your EXISTING repository root (not your home directory). Frontend is not inside a new `frontend/` folder.

### 1. Local verification email inbox
For local testing, Mailpit receives real SMTP messages without delivering them to the internet:

```bash
docker run -d --name nexus-mailpit \
  -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 \
  axllent/mailpit:latest
# If previously created:
# docker start nexus-mailpit
```

Open `http://localhost:8025` to read verification emails. The `noreply@nexus.local` sender below is a local test value, NOT a real production sender. For delivery to actual inboxes, use your SMTP provider's host, credentials, verified sender and TLS settings.

### 2. Backend
Keep your existing isolated NEXUS MySQL service on port 3308. NEVER point these settings to the original CMS database.

```bash
cd backend
cp .env.example .env
# Edit .env with your existing NEXUS DB password and a new JWT secret.
nano .env
# Generate the value for NEXUS_JWT_SECRET:
openssl rand -base64 32
# Load only your own trusted local configuration:
set -a
source .env
set +a
mvn test
mvn spring-boot:run
```

Required values in the local `.env`:

```dotenv
NEXUS_DB_HOST=localhost
NEXUS_DB_PORT=3308
NEXUS_DB_NAME=nexus
NEXUS_DB_USERNAME=nexususer
NEXUS_DB_PASSWORD=
NEXUS_JWT_SECRET=
NEXUS_SERVER_PORT=8081
NEXUS_CORS_ALLOWED_ORIGINS=http://localhost:8080
NEXUS_APP_ORIGIN=http://localhost:8080
NEXUS_MAIL_FROM=noreply@nexus.local
NEXUS_SMTP_HOST=localhost
NEXUS_SMTP_PORT=1025
NEXUS_SMTP_AUTH=false
NEXUS_SMTP_STARTTLS=false
NEXUS_COOKIE_SECURE=false
NEXUS_COOKIE_SAME_SITE=Lax
```

Fill the two secret values privately. Use the actual frontend port in BOTH origin settings (for example 5173 if Vite prints that port). Use `localhost` consistently rather than mixing it with `127.0.0.1` between browser origins. `.env` must never be committed. Flyway automatically applies V2 at startup; Hibernate validates, never creates the schema.

```bash
curl -s http://localhost:8081/api/v1/health
```

Expected data: `status: UP`, `database: UP`. A startup failure mentioning missing `NEXUS_SMTP_HOST`, `NEXUS_APP_ORIGIN`, DB settings or mail sender means the updated `.env` has not been loaded.

### 3. Frontend (second terminal, repository root)

```bash
printf '%s\n' 'VITE_API_BASE_URL=http://localhost:8081/api/v1' \
  'VITE_WORKSPACE_ID=NX-DEV-01' > .env.local
npm install
npm run dev
```

This creates local browser configuration only. If `.env.local` already contains settings you need, add/modify these two entries instead of overwriting it. Restart your local frontend after environment changes. Open the URL Vite prints, then `/signup`. No frontend dependency was added by this module.

### 4. User journey
1. Create an EMPLOYEE account with at least 12 password characters (maximum 72 UTF-8 bytes).
2. Confirm that the page opens `/verification-pending`, not a dashboard.
3. Open Mailpit, read the message and open its verification link.
4. Return to `/login`, sign in, and confirm `/employee/dashboard`.
5. Reload: the refresh cookie restores the session. Sign out: reloading stays at `/login`.

The hosted preview cannot automatically use a backend running on your own computer. Set its API address to a reachable HTTPS backend and trusted frontend origin for hosted use; local loopback addresses are not deployment addresses. End-to-end validation here forwarded real requests to an isolated Spring Boot/MySQL/SMTP service only for the browser test. No app proxy or mock login was installed.

## API tests
All endpoints are below `/api/v1/auth`. POST requests MUST include an `Origin` matching `NEXUS_CORS_ALLOWED_ORIGINS`, even when called with curl. GET health is public. All responses use `ApiResponse`.

```bash
API=http://localhost:8081/api/v1/auth
ORIGIN=http://localhost:8080
read -r -p 'Test account email: ' EMAIL
read -r -s -p 'Test account password: ' PASSWORD; printf '\n'
# Use Python to construct JSON safely, including special password characters.
export EMAIL PASSWORD
BODY=$(python3 -c 'import os,json; print(json.dumps({"fullName":"Local Test","email":os.environ["EMAIL"],"password":os.environ["PASSWORD"],"role":"EMPLOYEE","invitationCode":"","termsAccepted":True}))')
curl -i -H "Origin: $ORIGIN" -H 'Content-Type: application/json' \
  -d "$BODY" "$API/register"
```

Request shape: `{"fullName":"Local Test","email":"you@example.com","password":"your-private-password","role":"EMPLOYEE","invitationCode":"","termsAccepted":true}`.

Expected register response (200): `{"success":true,"message":"Account created. Check your email to verify your account.","timestamp":"<server ISO timestamp>"}`. Null `data` is omitted, and no access token or cookie is issued.

| POST endpoint | Request | Authentication | Expected outcome |
|---|---|---|---|
| `/register` | Above; manager adds `role: MANAGER`, invitation code | Public, trusted Origin | Unverified account; ADMIN rejected |
| `/verify` | `{"token":"<private emailed token>"}` | Public, single-use secret, trusted Origin | `success:true`, email verified message |
| `/resend-verification` | `{"email":"you@example.com"}` | Public, trusted Origin | Generic success if eligible or absent; 503 if an attempted SMTP send fails |
| `/login` | `{"email":"you@example.com","password":"<private password>","rememberMe":false}` | Public, trusted Origin | Session JSON plus HttpOnly cookie |
| `/refresh` | `{}` | Refresh cookie and trusted Origin | Rotated cookie plus new session |
| `/logout` | `{}` | Cookie if present and trusted Origin | Refresh family revoked and cookie expired |

Login/refresh data: `{"accessToken":"<private JWT>","expiresAt":"<ISO timestamp>","user":{"id":"<UUID>","displayName":"Local Test","email":"you@example.com","roles":["EMPLOYEE"],"verified":true,"enabled":true}}`. Enclosing response has `success:true` and `timestamp`. Never paste tokens into screenshots, support messages or logs.

Example invalid-credential response (401): `{"success":false,"message":"Email or password is incorrect.","error":{"code":"INVALID_CREDENTIALS","status":401,"path":"/api/v1/auth/login","fieldErrors":{}},"timestamp":"<ISO timestamp>"}`.

Use `curl -c /tmp/nexus-cookies.txt -b /tmp/nexus-cookies.txt` for cookie round trips. This file contains secrets: `chmod 600` it and delete it after testing. Do not log login response bodies in shared terminals.

Concrete failures:
- ADMIN signup: 403 `ROLE_NOT_ALLOWED`.
- Manager without a valid unconsumed, unexpired email-bound invitation from a verified/enabled ADMIN: 403 `INVALID_INVITATION`.
- Duplicate email (including case/whitespace normalization): 409 `ACCOUNT_EXISTS`.
- Missing fields, invalid email, missing terms: 400 validation error; password below 12 characters/above 72 bytes rejected.
- Unverified login: 403 `EMAIL_UNVERIFIED`; disabled login: 403 `ACCOUNT_DISABLED`.
- Missing/invalid credentials: 401 `INVALID_CREDENTIALS`; nonexistent account returns the same invalid-credential message.
- Consumed/expired verification: 400 `INVALID_VERIFICATION`.
- Missing/expired/reused refresh: 401 `INVALID_SESSION`; reuse revokes the family, including its latest token.
- Missing/untrusted Origin: 403 `UNTRUSTED_ORIGIN` (Spring CORS may reject an untrusted Origin earlier).
- Default per-instance IP limit: 20 auth requests/minute, request 21 returns 429; logout remains available.
- SMTP failure: 503 `EMAIL_UNAVAILABLE`; signup transaction rolls back, so retry after fixing mail.

Server roles: EMPLOYEE cannot access `/api/v1/admin/**` or `/api/v1/reports/**`; MANAGER can access reports, not admin; ADMIN inherits manager/employee permissions. Dashboards use exact primary roles on the frontend, but API authorization remains Spring Security's responsibility. Existing modules are still placeholders.

## Secure local admin and invitation provisioning
No public admin API or default password exists. First register and verify your own employee account normally. An authorized operator with access to ONLY the NEXUS database can promote that known account through the existing role table. Its password remains the BCrypt hash created by signup.

```sql
-- Replace the address with the operator's verified account; inspect it first.
SELECT id, email, verified, enabled FROM users WHERE email = 'operator@example.com';
START TRANSACTION;
UPDATE user_roles r JOIN users u ON u.id = r.user_id
SET r.role = 'ADMIN'
WHERE u.email = 'operator@example.com' AND u.verified = TRUE AND u.enabled = TRUE;
COMMIT;
```

Record the privileged change according to your organization's audit policy. Never expose this operation as a public registration option. To issue an invitation locally, generate `openssl rand -hex 32`, share the raw code privately with the intended manager, and insert only its SHA-256 hash. An authorized operator executes:

```sql
-- Use the actual verified admin UUID, intended normalized email and private random code.
INSERT INTO manager_invitations (id, email, token_hash, issued_by, expires_at)
VALUES (UUID(), 'manager@example.com', SHA2('private-random-code', 256),
        'verified-admin-uuid', DATE_ADD(UTC_TIMESTAMP(), INTERVAL 1 DAY));
```

Use a private SQL session: the raw invitation is a credential. For production, an audited authenticated admin provisioning workflow is still needed; this request does not implement the Administration module.

## Database verification (no secret material selected)

```sql
SELECT installed_rank, version, description, success FROM flyway_schema_history ORDER BY installed_rank;
SELECT id, email, display_name, verified, enabled, created_at FROM users;
SELECT user_id, role FROM user_roles;
SELECT user_id, expires_at, consumed_at FROM verification_tokens;
SELECT user_id, family_id, persistent, expires_at, consumed_at, revoked_at FROM refresh_tokens;
SELECT email, issued_by, expires_at, consumed_at FROM manager_invitations;
```

## Verification and limits
34 backend tests and 18 frontend tests pass. Real MySQL 8.4 startup applied both Flyway migrations and validated all entities. The real SMTP/browser journey verified signup, unverified sign-in rejection, verification, employee dashboard, reload/refresh, cross-dashboard redirect and logout. Mobile signup had no horizontal overflow and the browser reported no page errors. Real API tests additionally verified duplicate/ADMIN rejection, manager invitation/signup/session, Spring permissions, single-use verification, refresh rotation/reuse revocation, origin rejection and disabled-account JWT rejection.

Remaining work (outside this request): password recovery endpoints, Administration UI/audited invitations, production SMTP deployment, distributed throttling and scheduled expired-token retention cleanup. Supply the actual terms policy before production registration. Secure cookies require HTTPS; cross-site deployment may require `SameSite=None` AND `Secure=true` and remains subject to browser third-party-cookie policies. The limiter is single-instance and does not trust forwarded IP headers; configure a shared gateway limiter before scaling.

Logout revokes refresh sessions and clears browser memory/cookies. Previously copied access JWTs remain valid until their configured expiry unless the account is disabled or its roles change; default access lifetime is currently 60 minutes, inherited from the project. For stricter immediate per-session access revocation, add a session identifier/denylist in a separately reviewed security change. Database verified/enabled status and current roles are rechecked on every protected API request.

No claim of production deployment is made. Stop here; do not start Phase 1 until explicitly requested.
