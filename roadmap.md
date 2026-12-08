# Authentication
- [x] Implement the polished authentication screens and validation.
- [x] Protect existing routes and add role-specific dashboard entry points.
- [x] Add session handling, expiry, and logout through the centralized API client (provisional server contract).
- [x] Test forms, route policies, and signed-out navigation.
- [x] Implement real sign-in and account creation, email verification, manager invitation validation, refresh and logout with approved security/configuration changes.
- [x] Verify account creation → verification → sign-in → role dashboard and refresh/logout against real isolated MySQL, SMTP and Spring Boot services; 34 backend and 18 frontend tests pass.
- [x] Deliver individual complete source files with Linux integration instructions, modification explanations and API testing examples.

Local use requires the user to copy the individual files and configure their SMTP/API origins as documented. Password recovery and Administration workflows are outside the authentication request.

# Phase 1 — Time, Meetings and application-wide notifications
- [x] Stage 1: Four Time screens/navigation delivered; 29 frontend tests and targeted lint pass; signed-out URLs redirect to login; isolated desktop/mobile screens and calendar/history controls verified. Individual complete source files and integration guide prepared.
- [x] Stage 2: Personal attendance transitions, break tracking, summaries and paginated history connected to Spring Boot; V3 Flyway migration; 67 backend and 34 frontend tests pass, including real MySQL concurrent writes/privacy and authenticated desktop/mobile browser flow; individual files and integration report delivered.
- [x] Stage 3: Personal availability/calendar and yesterday correction/admin decisions delivered with V4; 76 backend and 39 frontend tests passed, real MySQL ownership/concurrent review and signed-in availability save/edit/reload verified; individual complete files and integration guide delivered. Manager team review awaits authoritative membership.
- [x] Stage 4: Meetings create/edit/reschedule/cancel, invitations, participant responses, history and transactional conflict checks delivered with V5; 84 backend and 46 frontend tests passed, real MySQL concurrency and signed-in create/reload/conflict flow verified. Attachments await secure storage; reminders move to Stage 5.
- [x] Stage 5: Recipient-scoped notifications (V6), header center, /notifications page with filters, preferences, meeting/correction events, admin announcements, deduplicated meeting reminders, SSE with 30s polling fallback; 88 backend and 49 frontend tests passed, live stream and signed-in bell/page/read/preferences verified.
- [x] Stage 6: Integrated acceptance — 88/88 backend tests with all real-MySQL integration suites enabled (0 skipped), 49/49 frontend tests, 51/51 live multi-user cross-module checks, and signed-in browser pass over all Time/Notifications pages with no page errors. No code defects found.

Stopped after Stage 3 as approved. Local deployment requires the individual files and existing Spring Boot environment. Manager team reads/review await authoritative membership; browser correction dialogs, published connectivity and production load remain unverified. Stage 4 meetings and Stage 5 notifications delivered; stopped before Stage 6; notifications and final Phase 1 acceptance remain later stages. No authentication or shared-shell changes.
# Phase 2 — Work Management
- [x] Stage 1: Work UI/navigation (Overview, My Work, Tasks, Projects) with explicit unavailable states.
- [x] Stage 2: projects, ordered stages with locking flowchart, tagged tasks, submission and 1-5 star manager review (V7).
- [x] Stage 3: Permission-scoped Work Overview and Tasks board, work event notifications/preferences (V8); 99 backend tests with no skips and 52 frontend tests passed; signed-in employee submission, manager 5-star approval, stage unlock, notification preference reload and desktop/mobile checks verified; individual files and Linux guide delivered.
- [x] Stage 4: Final integrated Work acceptance — corrected stale InnoDB snapshots on task writes; 105 backend and 52 frontend tests passed (0 skipped), six new real-MySQL acceptance tests repeated three times, 83 live multi-role checks and 40 browser checks passed; all five Work views also verified after loading at 390px. Individual corrected files and acceptance/integration report delivered. Phase 2 complete; stopped before Phase 3.

# Phase 4 — Administration (prioritized before Phase 3)
- [x] Stage 1: Administration UI (Invitations, User Directory, Settings) with validated invite form and explicit unavailable states.
- [x] Stage 2: Admin-only invitation issuance/listing/revocation and user directory APIs, V9 lifecycle/audit persistence, shared redemption/revocation locks and bounded write limiter; 121 backend tests (0 skipped), 55 frontend tests passed, real password login → invitation → manager verification/login API flow and repeated concurrency checks verified; individual complete source files and integration guide delivered. Stop before Stage 3 screen integration.
- [ ] Stage 3: Connect UI, invite-code signup, multi-role validation.
