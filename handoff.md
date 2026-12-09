# LensSpent handoff

Updated 2026-12-09 (Asia/Jakarta). Intended for OpenCode with DeepSeek V4.1 Flash 1017 Max.

## Start here

Open `C:\Users\sepsurei\Documents\Codex\2026-11-29\lo\outputs\LensSpent-Mint` in OpenCode. Use this checkout as the source of truth. It is on `ui/mint-dashboard` at `b6b5fae`, with the Supabase, account and onboarding changes in the working tree. Run `git status --short --branch` before editing. Preserve existing changes and keep commits, pulls and pushes for when the user requests them. `work/archive-redesign` is a build mirror.

Suggested opening prompt: “Read handoff.md. Continue the live account tests. Keep LensSpent usable without signing in and preserve the existing Room ledger.”

## UAS technical app checklist

Source: `C:\Users\sepsurei\Downloads\Soal_UAS_IF570_LAB_GSL2026-27.pdf`, technical requirements on page 2 and technical rubric on pages 4–6.

| Requirement | Status and remaining work |
| --- | --- |
| Complete the core features promised in the UTS proposal and make every screen reachable (12 points) | **Implemented for the known scope.** Dashboard, monthly budget, manual expenses, scan and review, expense detail, History, Trends, Settings and CSV export are in the app. Compare the delivered screens and flows with the original proposal to catch any promise outside the current inventory. |
| At least one meaningful native device feature with permission handling (8 points) | **Implemented and emulator-tested.** CameraX and the Android Photo Picker feed on-device OCR and receipt review. The camera permission denial fallback was tested. A physical-phone camera check remains additional validation. |
| Online database with create, read, update and delete for the main app data (10 points) | **Implemented and live-tested.** Supabase supports all four operations for expenses. The Android app pulled a server-only expense into Room, and Supabase confirmed uploaded writes. |
| Offline-first Room, offline CRUD, a durable queue, automatic reconnect, conflict handling, and visible status (15 points) | **Implemented and tested.** Room drives the UI. Offline reads and writes work, pending changes survive a restart and sync without a button, and retries use stable IDs and revisions. Settings shows overall status and History marks pending expenses. Explain in the demo that higher revisions win and the first accepted write at an equal revision is retained. |
| MVVM with UI, ViewModel, repository, local and remote sources (8 points) | **Implemented.** Demonstrate `AddExpenseScreen` → `AddExpenseViewModel` → repository → Room, then the scheduled Supabase sync. Explain why the UI reads Room and why the network runs in the background. |
| Authentication and session persistence where relevant | **App flows implemented, live verification pending.** Google OAuth still needs provider setup and a live return-to-app test. Email needs a real confirmation-link test and returning sign-in. Verify guest account linking, session persistence and restore in a second installation before claiming these paths are finished. Keep account setup optional. |
| Custom Material 3 theme and loading, empty and error states (7 points) | **Implemented.** Keep the Mint theme. Review the latest APK on a physical phone or another screen size and recheck loading, empty ledger, permission denial, failed sync and sign-in errors before recording. |

No required technical feature is currently known to be absent from the source. Google provider configuration and end-to-end account verification are the remaining account gaps. The proposal comparison could uncover other work.

## What works

- LensSpent uses Compose, Material 3, ViewModels, a Room-backed repository, CameraX, Android Photo Picker and on-device ML Kit OCR. The Mint dashboard, budget, history, trends, receipt review and settings are working.
- Room is the UI source of truth. The outbox saves a stable UUID and revision in the same transaction as each enrolled expense. Android JobScheduler uploads and pulls on reconnect. The server keeps the first accepted write for an equal revision, accepts higher revisions, and keeps deletion markers with expense details cleared. Row-level security scopes expenses to their owner.
- The configured debug build offers Google and email account setup after onboarding. **Set up later** opens Home with sync off. **Settings → My account** reopens setup, and **History** marks pending expenses. The offline ledger can be used without an account. Existing offline-only expenses stay local. Receipt photos and raw OCR stay on-device.
- Google and email flows are implemented. Google uses browser OAuth and a PKCE callback. Email supports sign-up, confirmation and returning email/password sign-in. A guest can link a new identity while preserving its Supabase user ID. An installation with a bound cloud owner only accepts sessions for that owner.

## Next task: finish live account testing

The user created a **Web application** OAuth client in Google Cloud and saved its ID and secret in the Google provider settings. Verified 2026-12-09 by probing `/auth/v1/authorize?provider=google`, which now redirects to Google's consent page. Provider state from `/auth/v1/settings`: Google enabled, email enabled, anonymous sign-ins enabled, new sign-ups enabled, email confirmation on (`mailer_autoconfirm: false`). Browser-side OAuth, inbox delivery and cross-device restore remain unverified until exercised.

Steps 1 and 2 are done. Step 3 onward is the remaining work.

1. ~~Save the Google client ID and secret in the [Supabase Google provider settings](https://supabase.com/dashboard/project/dkozoxmnghmqwpceyiuc/auth/providers).~~ Done. The Google Web client's authorized redirect URI is `https://dkozoxmnghmqwpceyiuc.supabase.co/auth/v1/callback`. **Skip nonce checks** and **Allow users without an email** are both off, which is correct.
2. ~~In [Supabase URL Configuration](https://supabase.com/dashboard/project/dkozoxmnghmqwpceyiuc/auth/url-configuration), allow `org.umn.lensspent.mint://auth/callback` and turn on **Allow manual linking**.~~ Manual linking confirmed on. **The redirect allow-list entry is still the open item — see below.**
3. Use a test Google account to verify sign-in and the return to LensSpent, then sign in on a second installation and check that the same synced expense appears in Room. Use a separate account to check isolation. Have the user complete Google sign-in and consent themselves.
4. Test email sign-up using an inbox the user controls. If the project still uses Supabase's built-in email sender, email delivery may be limited to the project's team. Keep email confirmation on, and have the user open the confirmation link. Check returning email sign-in, guest email upgrade and second-install restore.
5. Use synthetic expenses. Preserve existing ledgers and keep credentials, session tokens and personal payment data out of Git, tool output and recordings.

### The Google return leg lands on localhost:3000

On 2026-12-09 Google sign-in authenticated successfully and upgraded the guest, but the browser was sent to `http://localhost:3000/?code=...` instead of the app. Symptoms: the app stayed on **My account** while the account was in fact created, and the screen showed "The account service couldn't complete this request."

Diagnosis, from three separate checks:

- **The app is not at fault.** Firing `org.umn.lensspent.mint://auth/callback?code=...` with `adb` opened MainActivity and reached `finishAuthRedirect`. The debug manifest filter is correct and the deep link resolves.
- **The session completed.** `expense_sync.xml` holds `guest=false` and the signed-in email, and that refresh token returns `200` from `/auth/v1/token?grant_type=refresh_token` with `is_anonymous: false`. So Supabase minted a real user; only the browser bounce was lost.
- **Supabase is not validating `redirect_to` at the authorize step.** Probing `/auth/v1/authorize?provider=google&redirect_to=...` with the app's deep link, with `https://totally-not-allowed.example.com/x`, and with `localhost:3000` all return `200` and echo the value back. An unlisted URI should be rejected here. Because nothing is rejected, Supabase falls through to **Site URL**, which is evidently still `http://localhost:3000` from the project quickstart.

Fix, in [URL Configuration](https://supabase.com/dashboard/project/dkozoxmnghmqwpceyiuc/auth/url-configuration):

1. Set **Site URL** to `https://dkozoxmnghmqwpceyiuc.supabase.co` so the fallback is never a dead localhost port.
2. Add `org.umn.lensspent.mint://auth/callback` to **Redirect URLs** exactly, with no trailing slash. Then **Save**.

If the bounce still goes to localhost after that, the callback ran out of time first: `POST /auth/v1/token?grant_type=pkce` answers `flow_state_not_found` when the PKCE state is gone, which the app now reports as "Sign-in expired before it came back." Starting again from **My account** with the Chrome tab left open is the remedy, not a config change.

### Onboarding now offers the account before the profile

Changed 2026-12-09. The order used to be Agreement → Profile → Home, and the account page was pushed
*after* the dashboard. That meant a user who signed in with Google or email was asked for a name and a
budget first and only then got the account offer — and a returning user on a new device was asked to
invent a name the account already had.

`OnboardingStep` now runs **Agreement → Account → Profile**. The account page is a step inside
onboarding rather than a pushed destination, so it can be skipped and the profile still follows, which
is the path a device used without an account takes. Inside onboarding the page is titled **Connect on
this phone** and has no back arrow; once a signed-in account is detected it advances to the profile on
its own (`inOnboarding` + `signedIn` in `AccountScreen`). A build with no Supabase project skips the
step entirely instead of showing a page that can only say "unavailable".

Decisions worth knowing:

- **The profile is still local-only.** `username` and `monthlyBudgetIdr` stay in DataStore; nothing was
  added to Supabase. A `profiles` table was considered and rejected: both fields are presentation
  state, neither is on the rubric, and sending them would add a cross-account leakage risk for no
  points. The consequence is that **name and budget do not follow the account across devices** — a
  second install adopts the account's expenses but starts with a blank profile. If that ever needs
  fixing, that is the moment to add the table.
- **"Fresh account" is really "fresh install."** The app cannot tell a new account from an existing
  one, because it never asked the server. Every case in the requested behaviour is satisfied by the
  ordering change plus the existing local profile.
- The step transitions are top-level pure functions (`stepAfterAgreeing`, `stepAfterAccount`,
  `stepAfterProfileBack`) so the sequence is pinned by `OnboardingOrderTest` rather than by screenshots.

### Cloud sync now requires a signed-in account

Changed 2026-12-09. Sync used to be switchable with no account, because `authenticate()` mints an
anonymous Supabase user on first use. That identity is real but cannot be signed into from another
phone and does not appear in the dashboard, so "sync" was promising a restore that did not exist.

`ExpenseSync.hasAccount` (and `hasAccountFlow` for recomposition) is the gate: a guest does not count.
`setEnabled(true)` refuses without an account, while `setEnabled(false)` is always allowed so a
signed-out device can still stop uploads. `acceptAccount()` already turns sync on after a successful
sign-in, so signing in is the only step the user has to take.

The settings screen states the requirement rather than hiding the feature:

- **My account** row reads "Not signed in" instead of "Google or email".
- **Cloud sync** row reads "Sign in to sync" instead of "Off".
- The dialog retitles to **Sign in to sync**, explains that the copy lives in the user's own account and
  restores on another phone, and offers **Set up an account** (which opens the account screen) instead
  of a switch that would refuse to move.

Guests still sync through the anonymous session; this change governs what the settings screen offers and
what `setEnabled` will accept, not the sync path itself. `CloudSyncGateTest` covers the state rules.

### Budget card: spent is now the headline

Changed 2026-12-09. `BudgetReceipt` used to lead with **Left to spend** and repeat **Spent** underneath.
It now leads with **Spent** and carries **Left to spend** below, beside the ceiling it is measured
from. The arithmetic moved onto `HomeUiState` (`spentLabel`, `remainingLabel`, `remainingAmount`,
`isOverBudget`) so `HomeBudgetTest` covers it: under budget reads "Left to spend", over budget names
the overage as "Over by" rather than showing a floored zero, and no budget reads "Spent this month".

### Account screen changes made 2026-12-09

- **Added Sign out.** `ExpenseSync.signOut()` clears `refresh`, `email`, `guest`, `pkce`, `link_email`, sets `enabled=false` and cancels both jobs, while deliberately keeping `user_id` so a different account cannot inherit the on-device ledger. Verified on the emulator: sign-out returned the screen to account setup, `enabled` became false, and all three expenses stayed. Guards are covered by `SignOutTest`.
- **Removed the misleading message.** A failure now clears when the screen opens instead of greeting the user as if it just happened, and `flow_state_not_found` has a specific explanation.
- **"Sign in again with email" became "Sign in with another account"**, since the old label also sent users to a Google-only path.

**Do not disable anonymous sign-ins.** They are a product dependency, not a test leftover. `SupabaseExpenseDataSource.authenticate()` calls `POST /auth/v1/signup` with an empty body to mint a guest session whenever sync is on and no refresh token exists. Anonymous identities are also what `ExpenseSync.startGoogle()` and `signUp()` require for the guest-to-account upgrade path. Turning the toggle off breaks first-run sync for anyone who picked **Set up later** and makes guest linking untestable. Keep all four User Signups toggles as they are; explain in the report that anonymous auth backs the "usable without signing in" requirement.

The two SQL migrations in `supabase/migrations` already ran against the test project. Use them in order for a new project. See [Supabase setup and conflict rules](supabase/README.md).

## Build and verify

From the source checkout in PowerShell, set these environment variables with the test project's URL and publishable key. Get the key from **Supabase → Settings → API Keys**. Use the public `sb_publishable_` key.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = 'C:\Users\sepsurei\AppData\Local\Android\Sdk'
$env:ORG_GRADLE_PROJECT_supabaseUrl = 'https://dkozoxmnghmqwpceyiuc.supabase.co'
$env:ORG_GRADLE_PROJECT_supabasePublishableKey = '<publishable key from the dashboard>'
.\gradlew.bat -PdemoLedger=false :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

The APK is at `app/build/outputs/apk/debug/app-debug.apk`. The debug application ID is `org.umn.lensspent.mint`. If the direct Windows build runs into cache or file locks, from the parent workspace run `python work/sync_lensspent_build.py outputs/LensSpent-Mint` and build from `work/archive-redesign`. The verified local command used `--offline --no-daemon --no-configuration-cache --max-workers=1 -Pkotlin.compiler.execution.strategy=in-process`.

Latest results: 151 JVM tests and 6 Android instrumentation tests passed. A fresh emulator profile in airplane mode showed **Set up later**, opened Home, kept Cloud Sync off, allowed revisiting My account and relaunched directly to Home. Prior live tests on Supabase verified CRUD, duplicate retries, stale writes and owner isolation. The emulator verified offline CRUD, persistence across restart, automatic reconnect sync, camera permission denial and OCR using a synthetic receipt. A physical-phone check and live account tests remain.

## Files to find quickly

- `MainActivity.kt` and `ui/AppNavigation.kt` under `app/src/main/java/org/umn/lensspent` hold first-run navigation and OAuth redirect handling.
- `ui/settings/AccountScreen.kt` and `data/sync/` under the same package hold the account UI, session handling and sync worker. The debug manifest registers the callback.
- [Latest account test APK](../LensSpent-Account-test.apk) and [live offline-to-online recording](../LensSpent-Live-Sync.mp4) are outside the source checkout.
- [UAS review package](<../Fantastic Four_LensSpent-Review.zip>) is an earlier technical snapshot.

HKI applies only to groups selected by the lecturer.
