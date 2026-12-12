# TestKosh Quality Repair Batch

This branch contains a consolidated repair pass based on `clean-structure`.

## Included changes

- Student theme colors now read from the active TestKosh theme in the Profile, Test, Home, Auth, Daily Quiz, Subject/Test browsing, My Tests, My Results, Result, Saved Questions, Revision, Notifications, Test Instructions, Splash, and Performance Analytics screens.
- Test duration is calculated from the database attempt start time when the attempt is finalized. The client duration parameter remains in the RPC signature for compatibility, but is not trusted for the saved result.
- Added the missing test-attempt lifecycle RPC migration used by the Flutter test screen: start, answer auto-save, review-mark save, and cancel.
- Cancelled attempts are retained with status `cancelled`; submitted-result queries should continue filtering for `status = 'submitted'`.
- Admin Web pages are lazy-loaded to split large sections into separate bundles.
- Added GitHub Actions checks for Admin Web build/lint, Flutter analyze/tests, and Android debug APK build.

## Supabase migration order

The files are under `apps/student_app/supabase/migrations`.

For a database that already has migrations 001–004 applied, apply only:

1. `005_server_authoritative_test_time.sql`
2. `006_test_attempt_lifecycle_rpcs.sql`

Apply them in that order. Do not re-run older migrations just because they are present in Git.

If migration 004 has not been applied yet, apply 004, then 005, then 006. Migration 006 expects the current subject-based schema, including `test_questions`, `question_quality_reviews`, `question_options`, and `attempt_answers`.

Before applying to a live database, take a Supabase backup and confirm the database has the current subject-based schema. These migrations do not publish tests, alter question content, or delete submitted attempts.

## Validation

GitHub Actions runs:

- `npm ci && npm run build && npm run lint` in `apps/admin_web`
- `flutter pub get`, `flutter analyze`, `flutter test`, and `flutter build apk --debug` in `apps/student_app`

A source update is not considered build-verified until these workflow jobs complete successfully. SQL migrations must also be applied and tested against the actual Supabase project before production use.