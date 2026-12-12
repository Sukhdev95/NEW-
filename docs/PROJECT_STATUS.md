# TestKosh Project Status

## Product
- Product: TestKosh Rajasthan exam preparation and online test series.
- Student client: Flutter Android app (apps/student_app).
- Admin client: React + TypeScript + Vite (apps/admin_web).
- Backend: Supabase Auth, Postgres, RLS, RPC functions and Edge Functions.
- Languages: Hindi and English.
- Primary repository: Sukhdev95/testkosh.

## Main student capabilities present in the repository
- Authentication and student profile.
- Subject/test browsing and test instructions.
- Timed test attempt with question navigation, answer selection, review marking and bookmarks.
- Attempt answer auto-save and server-side attempt lifecycle RPC integration.
- Results, answer review, saved questions, revision and performance analytics.
- Language and Light/Dark/System theme preferences.
- Firebase messaging and local notifications.
- Daily quiz and current affairs screens.

## Main admin capabilities present in the repository
- Exams, subjects/topics, tests and question bank.
- Manual question creation and editing.
- Question source metadata and quality review workflow.
- Students, analytics and notifications.
- Question review history.

## Repository structure
- apps/student_app: Flutter student application.
- apps/admin_web: React/Vite admin application.
- apps/student_app/supabase/migrations: versioned SQL migrations.
- supabase/functions: Edge Functions.
- docs: project, legal and repair documentation.
- .github/workflows: CI quality checks.

## Development and safety rules
- Keep user-facing guidance concise and in Hindi/Hinglish.
- Preserve existing UI and working features unless a change is explicitly planned.
- Do not apply destructive SQL or change live database data without explicit approval.
- Do not deploy or enable account deletion without explicit approval and verification.
- Do not commit secrets, service-role keys, private credentials or real user data.
- Do not claim a build, test, migration or deployment passed unless its result is available.
- Make changes on a dedicated working branch and use a pull request for review; do not force-push or directly rewrite the user's working branch.
- Treat question accuracy and source verification as release-critical.

## Current quality status
- CI covers Admin Web build/lint and Flutter analyze/tests/Android debug build.
- CI must pass on the current pull request before code changes are considered build-verified.
- Existing widget test coverage is minimal; test lifecycle, answer persistence, scoring, auth and theme need broader automated tests.
- Live Supabase RLS/RPC/Edge Function configuration is not verified by repository inspection alone.
- Actual Android device behavior, FCM delivery and notification deep links require device/backend testing.
- Production readiness (backup/restore, monitoring, privacy/legal review and release signing) remains a separate verification gate.

## Recommended next work order
1. Validate CI and fix reproducible build/lint/test failures.
2. Audit SQL migrations, RLS policies, RPC grants and Edge Function authorization.
3. Add automated tests for test lifecycle, answer persistence, timer and result calculation.
4. Improve notification routing, offline/recovery behavior and error states.
5. Refactor oversized screens/components without changing behavior.
6. Update release, backup/restore and operations documentation.