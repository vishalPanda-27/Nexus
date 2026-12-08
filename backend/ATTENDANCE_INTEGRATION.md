# NEXUS Phase 1 — Stage 2 attendance

## Result and scope
Real Spring Boot/MySQL attendance is connected to Overview, My Time and attendance History. Existing signup, verification, JWT authentication, refresh-cookie flow, role dashboards, sidebar and unrelated workspaces are preserved.

Implemented: own check-in, checkout, start/end break, stored break intervals, backend-computed worked/break/remaining seconds, organization-local attendance date, overnight open-session handling, daily/weekly/monthly summaries, date-filtered paginated history, administrator read-only organization history API, loading/retry/error/empty states, checkout confirmation and success toasts.

No new dependencies, authentication configuration changes, default credentials, mock responses, browser persistence or CMS database changes.

## Individual files
New backend files:
```text
backend/src/main/java/com/vishal/nexus/attendance/
  AttendanceSession.java
  AttendanceBreak.java
  AttendanceRepository.java
  AttendanceOwnerRepository.java
  AttendanceSettings.java
  AttendanceDtos.java
  AttendanceMapper.java
  AttendanceService.java
  AttendanceController.java
backend/src/main/resources/db/migration/V3__attendance.sql
backend/src/test/java/com/vishal/nexus/attendance/
  AttendanceServiceTest.java
  AttendanceSecurityTest.java
  AttendanceIntegrationTest.java
backend/ATTENDANCE_INTEGRATION.md
```
New frontend files:
```text
src/features/time/attendance/contracts.ts
src/features/time/attendance/api.ts
src/features/time/components/AttendanceFeedback.tsx
src/features/time/components/AttendancePanel.tsx
src/features/time/components/AttendanceSummary.tsx
src/features/time/components/AttendanceHistory.tsx
src/test/attendance-policy.test.ts
```
Updated existing files:
- `src/features/time/pages/MyTimePage.tsx`: replace attendance placeholders with live personal controls, break records and period summaries; leave availability disabled.
- `src/features/time/pages/TimeOverviewPage.tsx`: replace attendance/date/summary/activity placeholders with authoritative attendance views; leave meetings unavailable.
- `src/features/time/pages/TimeHistoryPage.tsx`: live attendance table, pagination, break details and date filters; preserve unavailable meetings tab.
- `src/features/time/README.md`: describe delivered Stage 2 and distinguish later APIs.
- `AGENTS.md`: document transactional owner locking, policy snapshots and session-scoped query caching.
- `roadmap.md`: mark Stage 2 verified and stop before Stage 3.

## Responsibilities
Frontend uses the existing Axios client and memory-held JWT. It ensures the existing server session before requests, uses per-user query keys, polls current status/summaries every 15 seconds while visible, and invalidates attendance queries after writes. It does not calculate authoritative durations, set timestamps, choose owners or automatically retry mutations. Unreachable services show errors, not invented records.

Backend assigns identity from the verified JWT, reloads account state through existing JWT security, locks the existing user row for each attendance write, executes writes transactionally, returns the existing ApiResponse envelope, and computes durations from server timestamps. All persistence is in MySQL and Flyway; Hibernate remains validation-only.

## Database and rules
`V3__attendance.sql` adds only:
- `attendance_sessions`: UUID string ID, existing user foreign key, organization-local work date, snapshotted timezone/target seconds, UTC check-in/out instants. Unique `(user_id, work_date)` allows one session per start date. A generated nullable `active_user` unique key prevents two open sessions for one user. History index supports date reads.
- `attendance_breaks`: UUID string ID, attendance foreign key, UTC start/end instants, session/start index and generated nullable unique `active_session` preventing overlapping open breaks.
- Timestamp/positive-target check constraints. No seeded attendance or changes to existing auth tables.

Rules: no duplicate check-in, no checkout/break without an open session, no duplicate start break, no end without an active break, no checkout while on break. End the break first. Completed dates cannot reopen. Older open sessions remain visible and block new check-ins across midnight. Events reject backward clock movement relative to the previous recorded event. Worked seconds equal elapsed seconds minus break seconds; completed totals never grow. Remaining seconds cannot be negative. Duration reporting is whole seconds.

Timezone/target are stored per session; policy changes do not rewrite history. Summaries group by session start date, not calendar-day splitting of overnight work. Weekly summaries are Monday–Sunday. Recorded days count actual sessions, never inferred absences or business-calendar working days.

## API contract
All paths are below `/api/v1` and require `Authorization: Bearer <access-token>`.

| Method | Path | Result |
|---|---|---|
| GET | `/time/settings` | timezone and configured daily target seconds |
| GET | `/attendance/me/status` | current organization date/time, state and open/today session |
| POST | `/attendance/me/check-in` | create today's session |
| POST | `/attendance/me/check-out` | close an active working session |
| POST | `/attendance/me/breaks/start` | begin a break during active work |
| POST | `/attendance/me/breaks/end` | end the active break |
| GET | `/attendance/me/history?from=2026-11-01&to=2026-11-30&page=0&size=20` | own paginated session history with break details |
| GET | `/attendance/me/summary?period=weekly&date=2026-11-14` | daily/weekly/monthly summary |
| GET | `/attendance/organization?from=2026-11-01&to=2026-11-30&page=0&size=20` | ADMIN-only read-only organization history |

All four POST requests use `{}`; any supplied user/timestamp is ignored. There is no client-selected owner.

Examples below are illustrative, not your organization policy or actual account data. A response after check-in:
```json
{
  "success": true,
  "message": "Attendance updated.",
  "data": {
    "date": "2026-11-14", "timezone": "Asia/Kolkata", "serverNow": "2026-11-14T10:00:00Z",
    "status": "WORKING",
    "session": {
      "id": "session-uuid", "userId": "authenticated-user-uuid", "workDate": "2026-11-14",
      "timezone": "Asia/Kolkata", "status": "WORKING", "checkIn": "2026-11-14T10:00:00Z",
      "checkOut": null, "workedSeconds": 0, "breakSeconds": 0, "remainingSeconds": 28800, "breaks": []
    }
  },
  "timestamp": "2026-11-14T10:00:00Z"
}
```
History `data`: `{ "content": [<SessionDto>], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }`.
Each break: `{ "id": "break-uuid", "startAt": "<UTC instant>", "endAt": null, "seconds": 120 }`.
Summary `data`: `{ "period": "weekly", "from": "2026-11-09", "to": "2026-11-15", "timezone": "Asia/Kolkata", "workedSeconds": 3600, "breakSeconds": 120, "recordedDays": 1, "records": [<SessionDto>] }`.

Before any session, status is `NOT_STARTED` and `session` is null. Missing response fields and zero totals are not used to simulate service availability.

Failure cases: 401 missing/expired JWT or disabled/unverified account; 403 organization history for non-admins; 409 `ATTENDANCE_STATE` invalid transition; 400 reversed date range, negative page, size outside 1–100, invalid date or period. Existing GlobalExceptionHandler/security handlers emit the established error envelope.

EMPLOYEE, MANAGER and ADMIN can manage only their own attendance. ADMIN has the extra read endpoint. Manager access to colleagues is deliberately unavailable without authoritative team membership. No edit/delete/impersonation endpoint is introduced.

## Linux manual integration
Use the delivered individual source files and preserve your local project. Frontend paths are relative to your existing frontend root (this hosted repository uses root-level `src/`; if your local repository has `frontend/`, copy those `src/` paths underneath `frontend/`). Backend paths are relative to your repository root.

1. Back up only the updated files listed above, then copy each delivered file to its exact relative location. Do not overwrite authentication or replace the repository.
2. Retain all existing `NEXUS_*` database, JWT, SMTP and CORS environment values. Add **both required values** to the backend terminal/IDE configuration:
```bash
# Examples only: substitute your actual organization timezone and daily target.
export NEXUS_ORGANIZATION_TIMEZONE='Asia/Kolkata'
export NEXUS_DAILY_WORK_MINUTES='480'
```
There are no defaults. Invalid timezone or daily minutes outside 1–1440 fail startup. The test values above are not an assumed organization policy. An organization workweek/holiday policy is not implemented.
3. From `backend/`, run:
```bash
mvn test
mvn spring-boot:run
```
Flyway applies V3 to your configured **NEXUS** database, never the original CMS database. Existing V1/V2 files must remain unchanged. Look for successful V3 migration and Hibernate validation. Do not set `ddl-auto=update`.
4. In your existing frontend environment, set:
```bash
VITE_API_BASE_URL=http://localhost:8081/api/v1
```
Keep your current frontend port in the backend trusted CORS origins/app origin. Restart the local frontend after changing its environment:
```bash
npm install
npm run dev
```
No new dependencies were introduced; an existing installed checkout does not require reinstalling. Published/frontend HTTPS cannot access a private local HTTP backend; configure a reachable HTTPS Spring Boot address for deployment.
5. Sign in using an existing verified account. Visit Time → My Time, check in, start/end a break, confirm checkout and reload. Visit History and change date filters. A second check-in for the same date must be rejected.
6. Test the API using your own memory-held token (never commit it):
```bash
read -rs -p 'Access token: ' TOKEN; printf '\n'
curl -sS http://localhost:8081/api/v1/attendance/me/status -H "Authorization: Bearer $TOKEN"
curl -sS -X POST http://localhost:8081/api/v1/attendance/me/check-in -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{}'
curl -sS 'http://localhost:8081/api/v1/attendance/me/history?page=0&size=20' -H "Authorization: Bearer $TOKEN"
unset TOKEN
```
Only perform writes when you intend to create your real attendance record.

## Database verification
Use your existing NEXUS database credentials; MySQL `-p` prompts without storing your password:
```bash
mysql -h 127.0.0.1 -P 3308 -u nexususer -p nexus
```
```sql
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
SHOW CREATE TABLE attendance_sessions;
SHOW CREATE TABLE attendance_breaks;
SELECT id, user_id, work_date, zone_id, target_seconds, check_in, check_out FROM attendance_sessions ORDER BY work_date DESC LIMIT 20;
SELECT session_id, start_at, end_at FROM attendance_breaks ORDER BY start_at DESC LIMIT 20;
-- Both duplicate queries must return no rows:
SELECT user_id, COUNT(*) FROM attendance_sessions WHERE check_out IS NULL GROUP BY user_id HAVING COUNT(*) > 1;
SELECT session_id, COUNT(*) FROM attendance_breaks WHERE end_at IS NULL GROUP BY session_id HAVING COUNT(*) > 1;
```

## Tests and evidence
- **67 backend tests passed**, including existing auth/security tests, 24 attendance service/policy tests, 8 attendance endpoint/security tests and 1 real-MySQL integration scenario.
- **34 frontend tests passed**, including 5 new attendance policy/duration tests; targeted Time ESLint passed; latest preview build clean.
- Isolated MySQL **8.4.0**, existing Flyway V1/V2 and new V3 applied successfully; real Spring Boot startup passed Hibernate schema validation.
- Real-MySQL integration test races check-in, break start, break end and checkout: each pair returns one 200 and one 409. It checks private history isolation, manager/employee 403 organization reads, admin reads, invalid pagination/range, persisted records and elapsed-minus-break duration.
- Real browser: account registration → captured SMTP verification → verification endpoint → UI sign-in → My Time check-in → start break → end break → checkout confirmation → refresh-cookie reload → persisted completed session and break in History. Desktop 1280×1800 and mobile 384×586 verified without document overflow or page errors.
- The browser test forwards API transport to the real local Spring Boot service because this preview defaults to a same-origin API path; it does not intercept with fake data or bypass authentication. Your local setup must use the actual API URL above. Published/private deployment connectivity was not verified.

Run frontend tests from your frontend root:
```bash
npx vitest run
npx eslint src/features/time src/test/attendance-policy.test.ts
```
The real-MySQL test is skipped by default. To enable it, configure **an isolated disposable NEXUS test database** and all normal required environment variables, plus the two attendance settings:
```bash
NEXUS_ATTENDANCE_INTEGRATION=true mvn -Dtest=AttendanceIntegrationTest test
```
The integration test adds random test users and sessions to that database and does not delete them. Do not run it against production or the original CMS database. It uses server-issued JWTs for fixtures; the separate browser test verifies the actual login/verification/refresh flow.

## Remaining gaps and stop point
- Stage 3: availability and correction requests/reviews; calendar is still explicitly disconnected/device-local.
- Manager team history requires an authoritative team membership model. No blanket team access is granted.
- ADMIN organization API exists, but an organization/team browsing UI is not part of the requested personal Time integration.
- Stages 4/5: meetings, notifications, preferences and reminders are not implemented.
- Stage 6: full Phase 1 acceptance, production deployment, DST/overnight integration scenarios, load testing and multi-instance operational validation remain. Timezone boundary/overnight visibility are unit-tested, not exercised across a real clock boundary.
- Organization settings are deployment environment configuration, not an administration settings editor. No absent-day inference, schedule/holiday engine, overtime/payroll policy or overnight day splitting.
- Status is refreshed every 15 seconds, not a local authoritative timer. History refreshes on navigation, reload or successful attendance mutations.

**Stop after Stage 2. Stage 3 requires explicit approval.**