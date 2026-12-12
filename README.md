# TestKosh (Native Android App)

Native Android rewrite of the **TestKosh** Rajasthan competitive exam preparation platform, built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, and **Supabase**.

## Features Ported

- **Authentication & Profile**: Supabase GoTrue email/password sign-up, login, session persistence via DataStore, automatic token refresh, profile viewing, and Light/Dark/System theme & Hindi/English language switching.
- **Dashboard**: Bilingual greeting, 4 key KPI metrics, 7-day study streak bar chart, upcoming/available tests, and recent attempts.
- **Exam & Test Catalog**: Exam categories, subject & topic selection, topic tests, Past Year Question (PYQ) folders (`CET`, `RAS`, `REET`, `Police`, `Patwari`, etc.), Current Affairs folders, search & status filters, and Daily Quiz quick-start.
- **Live Timed Test Player**:
  - Test instructions & server-authoritative attempt lifecycle (`start_fresh_test_attempt`, `save_test_attempt_answer`, `save_attempt_review_marks`, `finalize_test_attempt`, `cancel_test_attempt`).
  - Live countdown timer, 5-minute warning dialog, auto-submit on expiry, serial answer auto-save queue with lifecycle pause/stop flush, and submission idempotency key.
  - Independent Q&A Hindi/English toggle, adjustable question font scale, bookmarking, mark-for-review flag, reset option, and interactive Question Palette bottom sheet.
- **Results & Answer Review**: Score summary, pass/fail breakdown, accuracy metrics, and full question-by-question answer review with explanations and bookmarking.
- **Revision Hub & Saved Questions**: Dedicated practice flows for wrong, unanswered, and mastered questions plus bookmarked question review.
- **Performance Analytics**: Overall accuracy, time/attempt stats, custom Compose Canvas dual-line performance trend chart, learning insights, and subject/topic breakdowns.
- **Notifications**: In-app announcements list with unread indicators and mark-as-read sync via Supabase RPCs.

## Tech Stack

- **Language**: Kotlin 2.2
- **UI**: Jetpack Compose, Material Design 3, Navigation Compose (`@Serializable` type-safe routes), Coil
- **Architecture**: MVVM with StateFlow + Repository layer + constructor-injected `AppContainer`
- **Networking & Storage**: Ktor Client (OkHttp), kotlinx.serialization, Jetpack DataStore Preferences
- **Backend**: Live Supabase Auth, PostgREST, and PostgreSQL RPCs

## Stubbed / Omitted Items & Known Limitations

- **Admin Portal (`apps/admin_web`)**: Excluded from the Android student app rewrite (web admin functionality remains server/admin-side).
- **Firebase Cloud Messaging (FCM)**: Device push registration (`student_devices`) is omitted because no Firebase configuration (`google-services.json`) is bundled in this project; in-app announcements via Supabase RPCs remain active.
- **Account Deletion**: Profile links to the web account deletion flow (`docs/delete-account.html`) rather than invoking the `delete-account` Edge Function in-app (which is server-gated by `ACCOUNT_DELETION_ENABLED`).
- **Offline Question Caching**: Test attempts and revision rely on active network connectivity.

## Project Structure

- `app/src/main/java/com/example/data/` — Supabase HTTP/Auth client, models, DataStore preferences, and repositories
- `app/src/main/java/com/example/di/` — Manual `AppContainer` dependency wiring
- `app/src/main/java/com/example/ui/theme/` — Maroon & Saffron Material 3 light/dark theme and Poppins typography
- `app/src/main/java/com/example/ui/navigation/` — Type-safe Navigation Compose routes
- `app/src/main/java/com/example/ui/screens/` — Auth, Home/Dashboard, Catalog, Test Player, Results, Revision, Analytics, Profile, and Notifications screens
- `supabase/` — Backend Edge Functions and SQL schema migrations
- `docs/` — Security checklist, legal pages, and project status docs

## Build

```bash
./gradlew assembleDebug
```
