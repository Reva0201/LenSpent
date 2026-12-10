# LensSpent — compacted state (2026-12-10)

Single source of truth for resuming. Supersedes the older handoff prose; `RELEASE-AUDIT.md` and
`RELEASE-CANDIDATE.md` remain as the detailed evidence logs.

## Where

- Checkout: `C:\Users\sepsurei\Documents\Codex\2026-11-29\lo\outputs\LensSpent-Mint`
- Branch `ui/mint-dashboard`, HEAD `84a3f82`, in sync with `origin/ui/mint-dashboard`.
- **Everything after `84a3f82` is uncommitted by request.** Do not commit/push/publish without an explicit ask.
- Other checkout `AndroidStudioProjects\LensSpent` is a *different* tree on `main`; not this work.

## Build (PowerShell, from the checkout)

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = 'C:\Users\sepsurei\AppData\Local\Android\Sdk'
$env:ORG_GRADLE_PROJECT_supabaseUrl = 'https://dkozoxmnghmqwpceyiuc.supabase.co'
$env:ORG_GRADLE_PROJECT_supabasePublishableKey = '<sb_publishable_ key from Supabase → Settings → API Keys>'
.\gradlew.bat -PdemoLedger=false :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --offline --no-daemon --no-configuration-cache --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process'
```

- Never write the publishable key into a tracked file. Env/property only.
- Release is unsigned by design. Test-sign:
  `zipalign -f -p 4 app-release-unsigned.apk a.apk` then
  `apksigner sign --ks %USERPROFILE%\.android\debug.keystore --ks-pass pass:android --key-pass pass:android --ks-key-alias androiddebugkey --out LensSpent-1.0-rcN.apk a.apk`
- App ids: release `org.umn.lensspent`, debug `org.umn.lensspent.mint`. Different apps; both can be installed.
- Emulator: `emulator -avd Pixel_10_Pro_2 -gpu swiftshader_indirect -no-audio`. **`-gpu swiftshader_indirect` is required** — with the default GPU, Chrome paints blank pages (`GpuChannel: Failed to create SharedImageStub`) and Google sign-in looks broken when it isn't.

## Current test state

188 JVM tests, 12 instrumentation tests, 0 failures (last full run).
Run: `:app:testDebugUnitTest`, `:app:connectedDebugAndroidTest`.

## Shipped in this session (uncommitted)

1. **Password recovery (Supabase PKCE).**
   - `SupabaseExpenseDataSource.requestPasswordReset` → `/auth/v1/recover` with a code challenge.
   - `ExpenseSync.requestPasswordReset / finishRecoveryRedirect / completePasswordReset / cancelPasswordReset`, plus `recoveryReady` gate and `recoveryEmail`.
   - `RecoveryRedirect = "{OAUTH_SCHEME}://auth/recovery"` — a **separate path** from `/callback` on purpose.
   - `SetNewPasswordScreen.kt`: two-field confirm, 8-char min, gated on a completed exchange.
   - `AccountScreen`: "Forgot password?" on the sign-in form + a reset-request screen.
   - `MainActivity`: routes `/recovery`; gates the nav graph on `recoveryReady`; now also opens the account page when a link **failed**, so the reason is visible instead of a silent Home.
   - Same confirmation for registered and unregistered addresses; rate limits get their own message.
2. **History sync badge.** Pill in the History app bar: Synced / Syncing / Retrying / Sync off / Not signed in, with pending count. Mapping is the pure `historySyncStatus(...)` in `AnalyticsViewModel`, covered by `HistorySyncStatusTest`.
3. **Half-year** replaces Quarterly in Trends (six labelled months, steppable, crosses years).
4. **Earlier this session:** duplicate-receipt warning + remember-my-corrections (Room v3 migration).

## Release blockers fixed (see RELEASE-AUDIT.md for repro steps)

- Release build did not compile: a `@Preview` sat in `src/main` using a debug-only library.
- Release had **no** Supabase config (it was `debug`-only), **no INTERNET** (main manifest had `tools:node="remove"`), **no sync service**, **no OAuth filter**.
- Callback scheme was hardcoded to the debug app id; now `BuildConfig.OAUTH_SCHEME` per build type.
- `finishAuthRedirect` compared the literal debug scheme even after MainActivity was fixed — release callbacks were silently dropped.
- Two tests *asserted* the broken arrangement; rewritten to assert the shipped truth.
- Manifest now carries `/callback`, `/recovery`, `ExpenseSyncJob`, INTERNET/ACCESS_NETWORK_STATE/RECEIVE_BOOT_COMPLETED.

## Verified working (emulator)

Onboarding → Set up later → Home; offline create; survives force-close; half-year Trends; scan → review →
save; duplicate warning + Save anyway + draft preserved; remembered corrections; settings; sync badge;
forgot-password screens; expired/reused link message; wrong-device message; release manifest contents;
release artifact runs.

**Live Google sign-in on the release artifact — PASSED 2026-12-10 08:47.** Signed in as
`meccareva@gmail.com`; Settings shows "Signed in" and Cloud sync "Up to date"; History badge shows
"● Synced" with 5 expenses and no pending marks. The authorize URL in logcat carries
`redirect_to=org.umn.lensspent%3A%2F%2Fauth%2Fcallback`, proving `BuildConfig.OAUTH_SCHEME` is used.
Supabase URL Configuration now has all four redirect URLs, so the earlier localhost dead end is gone.

**Live password reset on the release artifact — PASSED 2026-12-10 08:51–08:58.** Real mail delivered;
the emailed link opened **Set a new password for meccareva@gmail.com**; saving a new password produced
"Password updated. You're signed in."; signing out and back in with email + that password works, and
`WrongPass123` is rejected with "Check your email and password and try again." The test account now has a password of its own,
held outside this repository.

**Sync badge green in dark mode — FIXED.** `primary` is emerald in light but near-white in dark, so
"Synced" went grey on a dark phone. Now uses `syncOkColor()` (`SyncOkLight`/`SyncOkDark` via
`LocalLensDarkTheme`). Verified with `cmd uimode night yes` on the release artifact.

## Blocked — needs the user, or impossible here

| Item | Exact need |
|---|---|
| **Release OAuth config** | **DONE 2026-12-10 08:45.** Site URL `https://dkozoxmnghmqwpceyiuc.supabase.co`; Redirect URLs hold all four: `org.umn.lensspent://auth/callback`, `org.umn.lensspent://auth/recovery`, `org.umn.lensspent.mint://auth/callback`, `org.umn.lensspent.mint://auth/recovery`. |
| ~~Email delivery / reset end-to-end~~ | **DONE 08:58** (see above). |
| Email **sign-up + confirmation** on a brand-new address | Untested sibling path; needs a fresh address and its inbox. The reset path proves the plumbing. |
| Reused/expired link with a **real** token | Re-open a real link (bad-code and wrong-device cases are covered). |
| Second-install restore, account isolation | A second install with a completed sign-in. |
| Physical-phone camera/OCR | **Impossible here: the user has an iPhone and this is an Android app.** Emulator camera is a virtual scene. Do not claim it as verified. |
| Publishing | A real keystore; current RC is debug-signed. |

## Design decisions — do not undo casually

- Settings popups are **ModalBottomSheets**, not centred dialogs: one SettingsSheet shell in ui/settings/SettingsScreen.kt owns the handle, corners and gutters for all seven. BudgetDialog keeps its name/signature so the Home budget card uses the same sheet.


- **Anonymous sign-ins must stay enabled.** `authenticate()` mints a guest via `POST /auth/v1/signup {}`; guest→account linking depends on it. Disabling breaks first-run sync with "Set up later".
- **Sync requires a named account.** `setEnabled(true)` refuses without one; Settings says "Sign in to sync".
- **`user_id` is kept on sign-out** so another account can't inherit the local ledger.
- Profile name/budget are **local-only** (DataStore); they do not follow the account.
- Duplicate detection compares merchant in **Kotlin**, not SQL (SQLite `NOCASE` folds ASCII only); the query narrows by amount + day first.
- Recovery failure messages are deliberately distinct: expired/used vs. wrong device.
- Release manifest is the only place capabilities are declared; `src/debug/AndroidManifest.xml` must stay free of permissions/activities/services (`ReleaseConfigurationTest` enforces this).

## Demo state (2026-12-10)

The demo is presented from a **clean release install, signed out**. `tools/demo-reset.ps1` reproduces
exactly that:

```powershell
powershell -ExecutionPolicy Bypass -File tools/demo-reset.ps1
```

It uninstalls, installs `LensSpent-1.0-rc7.apk`, onboards offline (name "Reva", budget Rp 2.000.000) and
adds eight expenses through the real UI — Kantin Teknik, Indomaret, Kopi Kenangan, Gojek, Gramedia,
Bioskop XXI (December), Toko Buku (November), Servis Laptop (October).

State on the device now: Rp 452.500 total, Rp 237.500 of it in December, Half-year showing Oct/Nov/Dec bars.

**"Clean" and "signed in" are mutually exclusive here.** The Supabase account holds the old test rows, so a
fresh install that signs in pulls them straight back. The demo therefore stays offline, and History reads
**Not signed in** rather than **Synced**. Signing in with Google mid-demo is still possible if the synced
badge is wanted, but the ledger will then show the account's rows.

## Running from Android Studio

Press Run and the app comes up **online**: `gradle.properties` now carries `supabaseUrl` and the
publishable key, so the IDE's build no longer compiles with an empty backend. Those values used to be
passed only as `ORG_GRADLE_PROJECT_*` environment variables, which the IDE never sees — every Run from
Studio produced an offline-only ledger.

`gradle.properties` also sets `demoLedger=false`, so a Run starts empty rather than seeding the sample
ledger into whatever account is signed in.

Two variants, two different installs:

| Variant | Application id | What it is |
|---|---|---|
| `debug` | `org.umn.lensspent.mint` | What Run uses by default. Online, separate app, own data. |
| `release` | `org.umn.lensspent` | The demo artifact's app id. R8-minified, signed with the demo config below. |

The release variant now signs itself with the debug keystore via `signingConfigs.demo`, resolved from
`~/.android/debug.keystore` at build time and skipped when absent. That makes Run-on-release installable,
and it is **not** a publishing configuration — replace it with a real keystore before any store upload.

## Artifacts

- Release RC: `app/build/outputs/apk/release/LensSpent-1.0-rc7.apk` (debug-signed, 46.5 MB), installed on
  `Pixel_10_Pro_2` and signed in. rc3–rc5 are superseded.
- Detailed logs: `RELEASE-AUDIT.md`, `RELEASE-CANDIDATE.md`.

## Key files

- `data/sync/ExpenseSync.kt` — auth, recovery, sync gate, session persistence.
- `data/sync/SupabaseExpenseDataSource.kt` — REST + GoTrue calls, `AuthRedirect`/`RecoveryRedirect`.
- `ui/settings/AccountScreen.kt`, `ui/settings/SetNewPasswordScreen.kt` — account + recovery UI.
- `MainActivity.kt` — deep-link routing, recovery and post-recovery routing.
- `ui/AppNavigation.kt` — routes, floating 5-item bar (Scan raised).
- `AnalyticsViewModel.kt` / `AnalyticsScreen.kt` — Trends (incl. half-year) and the History badge.
- `ExpenseReviewViewModel.kt` / `ExpenseReviewScreen.kt` — duplicate warning, corrections.
- `data/local/LensSpentDatabase.kt` — schema v3, migrations 1→2→3.

## Next steps, in order

1. ~~Release build, re-sign, install~~ — done: `rc5`.
2. ~~Supabase URL configuration~~ — done by the user, all four redirects.
3. ~~Google round-trip on the release artifact~~ — **passed 08:47**, see above.
4. Email **sign-up + confirmation** on a fresh address (different code path from reset; still untested).
5. Second-install restore: install on a second device/profile with the same account.
6. Physical-phone camera check — **not possible with an iPhone**; note it as untested, not failed.
7. Only then consider commit/push.
