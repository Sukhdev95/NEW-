# TestKosh Security and Release Verification Checklist

This checklist records work that must be verified before a production release. A source-code review alone does not prove live Supabase or Firebase configuration.

## Supabase database
- [ ] Confirm RLS is enabled on every table containing student, attempt, answer, profile or admin data.
- [ ] Verify student SELECT policies expose only the signed-in student's permitted records.
- [ ] Verify student INSERT/UPDATE/DELETE policies cannot grant admin capabilities.
- [ ] Verify admin policies check an active admin role server-side; do not trust client-side route guards.
- [ ] Review every SECURITY DEFINER function for a fixed safe search_path, schema-qualified objects and least-privilege EXECUTE grants.
- [ ] Confirm anonymous/public roles cannot execute privileged RPC functions.
- [ ] Test concurrent and repeated test submissions, including idempotency behavior.
- [ ] Confirm server-authoritative timing and submitted-result calculations against real attempts.
- [ ] Confirm cancelled/in-progress attempts are excluded from submitted result and analytics views where appropriate.

## Edge Functions and notifications
- [ ] Confirm each privileged Edge Function validates the caller and required role.
- [ ] Keep service-role credentials only in server-side secrets; never bundle them in Flutter or Vite assets.
- [ ] Validate notification audience and target IDs server-side.
- [ ] Verify FCM token refresh, logout cleanup, invalid-token handling and notification tap routing.
- [ ] Confirm cron endpoints require an unguessable server-side secret and reject unauthenticated requests.

## Student data and account lifecycle
- [ ] Test account deletion/anonymization in a non-production environment first.
- [ ] Confirm retention requirements and submitted exam records are handled intentionally.
- [ ] Verify privacy policy and terms match actual data collection, analytics and notification behavior.
- [ ] Confirm no personal data or tokens appear in logs.

## Release operations
- [ ] Take a verified database backup before production migrations.
- [ ] Test restoring a backup in a separate environment.
- [ ] Record migration order and rollback/forward-fix strategy.
- [ ] Enable crash/error monitoring without collecting unnecessary personal data.
- [ ] Verify Android release signing, app versioning and Play Console readiness.
- [ ] Run a complete student-to-admin smoke test on a release-like environment.

## Evidence log
Record date, environment, tester, test case and outcome for every checked item. Do not mark an item complete based only on source inspection.