# NEXUS — Phase 2 Stage 4 Acceptance Report

## Result

Phase 2 Work Management is complete within its approved scope. Stage 4 found and corrected a real concurrent-write defect; this was not a tests-only checkpoint. Stopped before Phase 3 Reports & Analytics.

Validated on 20 November 2026 using Java 21, Spring Boot 3.5.15 and a fresh isolated MySQL 8.4.11 database. The original CMS database was never accessed.

## Defect and correction

Task submission, starting, review and reassignment previously selected a task before locking its project. On MySQL's default REPEATABLE READ isolation, this established a snapshot before waiting for another transaction. The entity could also remain cached. Tests reproduced:

- Two simultaneous submissions both returned success.
- Two reviews of the same submission returned success and an unexpected server error instead of a state conflict.
- Concurrent approvals of two different tasks succeeded, but left the completed stage active and the following stage locked.

The corrected implementation begins task writes with a native project/task join `FOR UPDATE`. No ordinary task read occurs until after acquiring that lock. Task state, ownership and stage gating are then evaluated against committed state while holding the project lock. The existing permissions and response envelope are preserved.

## Files delivered

```text
backend/
  WORK_ACCEPTANCE.md
  src/main/java/com/vishal/nexus/work/
    WorkProjectRepository.java       updated
    WorkService.java                 updated
  src/test/java/com/vishal/nexus/work/
    WorkAcceptanceIntegrationTest.java  new
```

Each source file is supplied separately, with its complete content, under its exact repository-relative path.

Existing-file changes:

- `WorkProjectRepository.java`: added native `lockByTaskId` to acquire the project/task lock as the first database read.
- `WorkService.java`: added shared authorization helpers and switched start, submit, review and reassignment to lock-first task resolution.
- `AGENTS.md`: updated the concurrency architecture rule; documentation only, not required for runtime.
- `roadmap.md`: recorded Stage 4 completion; documentation only, not required for runtime.

No frontend source, authentication code, schema, configuration, shared shell or unrelated feature was changed. No new dependencies or Flyway migration are needed. Existing V7 Work tables and V8 Work notification preferences remain unchanged.

## Verification

| Verification | Result |
|---|---|
| Complete Spring Boot suite, all database integration flags enabled | 105 passed, zero failures/errors/skips |
| Complete frontend suite | 52 passed across 9 files |
| New Work acceptance suite | 6 passed; repeated three more times, all passed |
| Live HTTP multi-role workflow | 83 checks passed |
| Signed-in browser workflow | 40 checks passed; zero page errors |
| Mobile loaded-data follow-up | All five Work views verified at 390×844; no horizontal overflow |
| Current preview viewport | Project flow verified at 985×903 |
| Work frontend lint | Passed |
| Preview build telemetry | Latest entry: build OK |

The six new retained tests cover: every task approved before unlocking; accepted ratings 1–5 and rejected 0/6; forbidden manager self-review; simultaneous duplicate submissions; simultaneous duplicate reviews; simultaneous approvals of different tasks.

Live API verification covered employee/manager/admin/unrelated-manager accounts, manager-only creation, ordered stages, assignments, unauthorized reads/writes, locked start/submit, missing/out-of-range ratings, revisions with feedback, partial approval gating, final approval unlock, average ratings, retained review history, project completion, reassignment ownership removal, reopening with another stage, notification ownership/read state, Work preferences and older-client preservation, and issued-cookie session refresh.

Browser verification used genuine password sign-in and server-issued sessions, not mocked authentication or local tokens. A browser-only request forwarding rule connected the preview's existing API path to the isolated Spring Boot service; it did not modify the application. This does not verify published connectivity.

The UI flow created an ordered project, tagged two employees, submitted a linked delivery, blocked approval without stars, requested a two-star revision, resubmitted, approved at five stars, confirmed another unapproved task kept the next stage locked, approved that second task, observed the flowchart unlock, and completed the final stage. All Work views loaded with saved data; refresh survived; task-board search and Work notification preferences persisted after reload.

## APIs and contracts

All URLs below start with `/api/v1/work`; JWT bearer authorization is required. Only project owners/managers and administrators can modify projects or review, and self-review is forbidden. Other members may start/submit only assigned tasks. Unrelated accounts receive 404 for project/task access; employees receive 403 for manager-only APIs.

| Method | Path | Purpose |
|---|---|---|
| GET | `/projects` | Visible projects |
| POST | `/projects` | Manager/admin creates ordered project |
| GET | `/projects/{projectId}` | Saved project, stage flow and tasks |
| POST | `/projects/{projectId}/stages` | Append an ordered stage |
| POST | `/projects/{projectId}/tasks` | Create task and tag assignees |
| GET | `/tasks` | Permission-scoped task board |
| GET | `/my-tasks` | Personal assignments |
| PUT | `/tasks/{taskId}/assignees` | Update assignees |
| POST | `/tasks/{taskId}/start` | Start assigned task |
| POST | `/tasks/{taskId}/submit` | Submit delivery |
| POST | `/tasks/{taskId}/review` | Rate and approve/request revision |

Example create request:

```json
{"title":"Release","description":"Delivery","stages":[{"name":"Design"},{"name":"Build"}]}
```

Example submission request:

```json
{"notes":"Delivery ready","link":"https://example.com/delivery"}
```

Example review request:

```json
{"rating":5,"decision":"APPROVED","feedback":"Ready"}
```

Success uses the existing `ApiResponse` envelope (`success: true`, with `data`). Review `data` is the complete updated project detail: `project` and `stages`, including task statuses, review history, average ratings and current stage status. After the final required approval the current stage has `status: "COMPLETED"` and the next has `status: "ACTIVE"`. Rating validation returns 400, forbidden self-review 403, inaccessible work 404, and duplicate/locked transitions 409 through the existing error envelope.

Notification URLs are under `/api/v1/notifications`: GET `?filter=WORK`, POST `/{id}/read`, GET/PUT `/preferences`. The Work preference is `work`; notification events include `WORK_ASSIGNED`, `WORK_UNASSIGNED`, `WORK_SUBMITTED`, `WORK_REVISION`, `WORK_APPROVED`, `WORK_STAGE_UNLOCKED`, and `WORK_PROJECT_COMPLETED`.

## Linux manual integration

1. Stop your local Spring Boot process before replacing files. Preserve your existing configuration and environment.
2. Copy the three complete Java files from this delivery to the exact matching paths above; create the test directory if absent. These replace only the two named existing Work files and add one test file.
3. Copy this report if desired. No package install, configuration replacement, database reset or migration is required.
4. For testing, use a separate disposable NEXUS test database, never the CMS or production database. Configure the existing `NEXUS_DB_HOST`, `NEXUS_DB_PORT`, `NEXUS_DB_NAME`, `NEXUS_DB_USERNAME`, `NEXUS_DB_PASSWORD`, `NEXUS_JWT_SECRET`, mail, origin and CORS variables with your own values.
5. Set the required organization/test variables and run:

```bash
export NEXUS_ORGANIZATION_TIMEZONE=UTC
export NEXUS_DAILY_WORK_MINUTES=480
export NEXUS_ATTENDANCE_INTEGRATION=true
export NEXUS_AVAILABILITY_INTEGRATION=true
cd backend
mvn -Dtest=WorkAcceptanceIntegrationTest test
mvn test
```

The integration flag is named `NEXUS_AVAILABILITY_INTEGRATION` for compatibility with the existing Work/Meetings/Notifications suites. The tests create literal temporary accounts and projects in the configured test database, so use an isolated database and remove that database after testing. UTC/480 are acceptance-test settings, not a replacement for your organization's configured policy.

6. Restart your normal backend with its normal environment using `mvn spring-boot:run`. Set the frontend's existing `VITE_API_BASE_URL=http://localhost:8081/api/v1` for local use. The frontend requires no changes from Stage 4.
7. From the frontend root run `bunx vitest run` (or your existing test runner command), then sign in normally as manager and employee to repeat the workflow above.

## Database verification

Against your isolated NEXUS database:

```sql
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
SELECT p.title, p.status, s.position, s.name, s.status
FROM work_projects p JOIN work_stages s ON s.project_id=p.id
ORDER BY p.created_at DESC, s.position;
SELECT t.title, t.status, COUNT(DISTINCT r.id) AS review_count
FROM work_tasks t LEFT JOIN work_reviews r ON r.task_id=t.id
GROUP BY t.id, t.title, t.status;
SELECT rating, decision, reviewed_at FROM work_reviews ORDER BY reviewed_at DESC;
```

Do not query password hashes, refresh tokens or verification secrets for delivery verification.

## Remaining boundaries

- Phase 3 Reports & Analytics and Phase 4 Administration have not started.
- Secure file attachments are not implemented; Work submissions support notes and an optional link.
- Production load, distributed deployment and published-to-backend connectivity remain unverified. Shared notification broker and distributed auth rate limiting remain needed before horizontal scaling.
- Notification SSE remains single-instance with polling fallback as documented in Stage 3; this checkpoint checked saved notification delivery, not a new distributed-stream implementation.
- Existing sidebar footer still says Phase 0; this unrelated presentation item was not changed.
- Password recovery remains outside the completed authentication scope.
- All acceptance accounts and records were confined to an isolated local test service; no test credentials are delivered or stored in project source.