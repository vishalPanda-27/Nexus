# NEXUS authentication integration

The frontend is implemented. The supplied Spring Boot repository contains JWT primitives, but **no authentication controllers, users, invitations, email delivery, or refresh-token persistence**. There is no running backend in this workspace. Live authentication is intentionally not mocked.

## Required contract (provisional, not verified)

Set `VITE_API_BASE_URL` to the deployed API base, including the existing `/api/v1` prefix. Paths below are relative to that base, not hardcoded `/api/auth` endpoints. Preserve the existing API envelope: `{ success, message, data, error, timestamp }`.

- `POST /auth/login`: `{ email, password, rememberMe }`.
- `POST /auth/register`: `{ fullName, email, password, role, invitationCode, termsAccepted }`. The backend must reject ADMIN, validate/consume manager invitations atomically, enforce accepted terms and input limits, and never return a session for an unverified account.
- `POST /auth/refresh`: `{}` with refresh cookie.
- `POST /auth/verify`: `{ token }`.
- `POST /auth/resend-verification` and `/auth/forgot-password`: `{ email }`. Return a generic success regardless of account existence, apply rate limits, and send real email privately.
- `POST /auth/reset-password`: `{ token, password }`. Consume hashed, short-lived, single-use tokens and revoke existing sessions.
- `POST /auth/logout`: `{}`. Revoke refresh token family and expire cookie.

Login and refresh data: `{ accessToken, expiresAt: ISO8601, user: { id, displayName, email, roles: ['EMPLOYEE'|'MANAGER'|'ADMIN'], verified: true, enabled: true } }`. Frontend rejects accounts not explicitly verified and enabled. Access tokens are memory-only. Refresh tokens must be issued as HttpOnly, Secure cookies with appropriate SameSite, rotation/reuse detection, and explicit CSRF/origin validation on the backend. Credentialed CORS must allow the actual frontend origin (the current Spring configuration does not yet allow credentials). Remember-me persistence is controlled by the server cookie lifetime, never localStorage.

Verification and reset URLs require `?token=...` and must be generated from a trusted configured application origin. No public admin provisioning is present; provisioning must use a secure server-side administrative process. The terms document has not been supplied; supply the actual policy before accepting registrations in production.

## Verification status

Frontend route policies and validation can be tested locally. Signup, login, account verification, invitation approval, refresh rotation, token revocation, email delivery, and authenticated end-to-end tests remain blocked until the actual API contract and live service are available. Do not describe this module as production-ready before those checks.
