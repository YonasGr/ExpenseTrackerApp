# Google sign-in (replaces email, password and PIN-only sign-up)

Flow: Continue with Google, then Credential Manager returns an ID token, Supabase Auth verifies it
(creating the user on first use), and the app opens the local account with that email.
New accounts go to setup. Expense data is not uploaded. The PIN remains an optional app lock.

## Setup
1. Google Cloud: create a **Web** OAuth client, and an **Android** client for `com.expensetracker`
   with the SHA-1 of each signing key (`./gradlew signingReport`).
2. Supabase: Authentication, Providers, Google. Enter the Web client ID and secret. Leave nonce check on.
3. Add to `local.properties`: `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `GOOGLE_WEB_CLIENT_ID`.
   Never put the service role key or the Google client secret in the app.

## Still to do
Remove the unused registration and email/password screens once sign-in is confirmed on a phone.
This supersedes the offline-only and no-INTERNET statements in the earlier documents.
