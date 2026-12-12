# TestKosh Legal Pages & Account Deletion Implementation Plan

**Owner:** testkosh  
**Support:** testkosh.app@gmail.com  
**Target branch:** assistant-work  
**Legal site source:** /docs (GitHub Pages)

## 1. Legal website

The four supplied HTML documents are the source of truth for page structure and bilingual wording:
- index.html
- privacy-policy.html
- terms.html
- delete-account.html

They are copied to /docs and the supplied placeholders are replaced with the confirmed developer name and support email. The delete page no longer claims that the not-yet-shipped in-app flow automatically processes deletion; it directs users to the verified email route until the in-app flow is released.

## 2. Student app Legal & Support section

Add a separate section to Profile with:
- Privacy Policy
- Terms of Use
- Delete Account

Existing personal information, language selector, theme selector and Logout remain unchanged. The links open the hosted HTTPS pages externally.

## 3. GitHub Pages deployment

The repository is currently private. GitHub Pages is available for public repositories on GitHub Free; private-repository Pages requires an eligible paid plan. Do not make the entire TestKosh source repository public just to publish legal pages. Preferred production option is a dedicated public repository containing only these four legal HTML files. If the account has an eligible paid plan, Pages may instead be enabled on this private repository with /docs as the publishing source.

Expected project-site URL if enabled on this repository:
https://sukhdev95.github.io/testkosh/

Before adding these URLs to a store listing, confirm the deployed site loads over HTTPS and all three pages work.

## 4. Secure account deletion — staged backend file

Do not implement deletion by calling Supabase Auth Admin from Flutter. Never embed the Supabase service-role key in the app.

The initial Edge Function is prepared at `supabase/functions/delete-account/index.ts` and registered in `supabase/config.toml`. It is deliberately disabled unless the server secret `ACCOUNT_DELETION_ENABLED=true` is set. It verifies the bearer token, requires a sign-in within 15 minutes, rejects admin accounts, removes `student_devices` rows and calls the Supabase Auth Admin delete API. It is not yet wired to an in-app confirmation screen and must remain disabled until the database audit below passes.

Required production flow:
1. Student opens Profile → Delete Account.
2. Show a destructive-action warning explaining that account deletion is permanent and removes profile and linked learning data.
3. Require a fresh authenticated session / recent re-authentication before submission.
4. Flutter calls a dedicated Supabase Edge Function using the signed-in user's access token.
5. Edge Function verifies the bearer token with Supabase Auth, checks that the user is not an admin, and uses the server-only service-role client.
6. Remove the user's FCM device registration(s), then delete the Auth user through the Supabase Admin API.
7. Verify that dependent records are removed by database foreign-key cascades; return a clear failure if deletion cannot complete. Do not report success until Auth deletion succeeds.
8. On success, clear the local session and navigate to the signed-out screen.
9. Keep the public web deletion request route available for users who cannot access the app.

## 5. Database audit required before enabling destructive endpoint

The checked-in migrations define test_attempts.user_id → auth.users(id) ON DELETE CASCADE and attempt_answers.attempt_id → test_attempts(id) ON DELETE CASCADE. The FCM service writes student_devices rows by user_id, but the checked-in migration set does not define the student_devices foreign key or all other user-owned tables.

Before deploying the delete endpoint, inspect the live database foreign keys and all user-owned tables, including profiles, student_devices, bookmarks, revision/quiz progress, attempts/answers and any account-history tables. Confirm which records cascade, which must be explicitly deleted, and which (if any) must be retained for a legal obligation. Do not run a broad DELETE against tables based only on column names.

## 6. Legal accuracy review before publication

The supplied Privacy Policy makes claims about device/app metadata, crash logs, support messages, permissions, third-party providers, data sharing and retention. Verify each claim against the actual app, Firebase/Supabase configuration and Android permissions before publication. Do not state that crash logs, device model/version, location, contacts, SMS, photos, microphone or camera are collected/not collected unless the app's actual SDKs and permissions support that statement.

The supplied Terms mention paid features and Google Play payments conditionally. Keep this only if the product actually offers or plans paid digital features. Confirm the age statement and independent/non-affiliation disclaimer before publication.

## 7. Acceptance checklist

- [ ] All placeholders removed.
- [ ] Privacy, Terms and Delete Account pages load on public HTTPS URLs.
- [ ] Profile links open the correct page in both app languages.
- [ ] In-app deletion is only advertised after the Edge Function and database audit are deployed.
- [ ] Keep `ACCOUNT_DELETION_ENABLED` unset/false until the FK audit and deletion tests pass.
- [ ] Recent re-authentication is enforced server-side.
- [ ] Deleting a test account removes its Auth user, profile, FCM tokens, attempts, answers, bookmarks and other user-linked learning data as intended.
- [ ] Admin accounts cannot use the student self-deletion endpoint.
- [ ] Failed deletion leaves the user informed and does not show a false success state.
- [ ] Flutter analyze and app tests pass.