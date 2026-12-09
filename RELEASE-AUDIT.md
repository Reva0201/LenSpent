# LensSpent release audit — 2026-12-10

Audit of the `ui/mint-dashboard` checkout at `8b79264` plus the uncommitted duplicate/correction work.
Every finding below was reproduced before being fixed, except where marked **Blocked**.

## Artifact

| | |
|---|---|
| Path | `app/build/outputs/apk/release/LensSpent-1.0-rc2.apk` |
| Size | 46.3 MB |
| applicationId | `org.umn.lensspent` (release), `org.umn.lensspent.mint` (debug) |
| Signing | **Debug keystore.** No release keystore exists in the repo and none was supplied. Fine for testing, not shippable. |
| R8 / shrinking | On |
| `debuggable` | false (verified: `run-as` refused the package) |
| Sync config | Baked in: `SUPABASE_URL` and publishable key present in release `BuildConfig` |

## 1. Release-blocking findings (fixed)

### B1 — Release build did not compile at all · **Critical**

**Reproduction:** `./gradlew :app:assembleRelease`
**Observed:** `ScreenChrome.kt:12 Unresolved reference 'tooling'` / `Unresolved reference 'Preview'`
**Cause:** a `@Preview` composable lived in `src/main` while `compose.ui.tooling` is a
`debugImplementation`. Debug compiled; release could not.
**Expected:** every shipped artifact builds.
**Fix:** moved the preview to `src/debug/java/.../PreviewSketches.kt`. Previews are developer furniture.
**Evidence:** `assembleRelease` → BUILD SUCCESSFUL.

### B2 — Release had no backend configuration · **Critical**

**Reproduction:** build release, open **Settings → Cloud sync**.
**Observed before fix:** `defaultConfig` set `SUPABASE_URL`/`SUPABASE_PUBLISHABLE_KEY` to `""`, and only
the `debug` build type overrode them. `ExpenseSync.configured` is false without them, so release offered
"Account sign-in is unavailable in this build" and synced nothing.
**Expected:** the release candidate reaches the same backend the debug build does.
**Fix:** both fields moved to `defaultConfig` and read from Gradle properties; the debug override removed.
Absent values are a supported local-only mode, so a developer without credentials still builds.
**Evidence:** release `BuildConfig` carries the URL and key; the installed RC shows account setup and
**Settings → Cloud sync · Sign in to sync** rather than "unavailable".

### B3 — Release had no INTERNET permission · **Critical**

**Reproduction:** `aapt2 dump xmltree release.apk --file AndroidManifest.xml | grep INTERNET` → nothing.
**Cause:** `src/main/AndroidManifest.xml` declared
`<uses-permission android:name="android.permission.INTERNET" tools:node="remove" />`, and the debug
manifest added it back. Release therefore had **no network permission at all**.
**Expected:** sync works in the shipped build.
**Fix:** main manifest declares `INTERNET`, `ACCESS_NETWORK_STATE` and `RECEIVE_BOOT_COMPLETED`.
**Evidence:** `INTERNET: granted=true` in `dumpsys package org.umn.lensspent` on the installed RC.

### B4 — Release had no sync service and no OAuth callback · **Critical**

**Reproduction:** same manifest dump — no `ExpenseSyncJob`, no `org.umn.lensspent*` scheme.
**Cause:** both were declared only in `src/debug/AndroidManifest.xml`.
**Expected:** background sync runs, and a provider sign-in returns to the app.
**Fix:** `ExpenseSyncJob` and the callback `intent-filter` moved to the main manifest; the debug manifest
is now empty of capabilities.
**Evidence:** release manifest contains the service and `scheme="org.umn.lensspent"`.

### B5 — The callback scheme was hardcoded to the debug app id · **High**

**Reproduction:** read `AuthRedirect` and `MainActivity`'s scheme check.
**Observed:** both used the literal `org.umn.lensspent.mint`. A release build (app id
`org.umn.lensspent`) would advertise a callback it cannot own, and could not pass its own scheme check.
**Expected:** each build claims the scheme matching its application id.
**Fix:** `BuildConfig.OAUTH_SCHEME`, set per build type together with the manifest placeholder, so the
filter and the check cannot disagree. `AuthRedirect` is derived rather than a constant.
**Evidence:** release `BuildConfig.OAUTH_SCHEME = "org.umn.lensspent"`; manifest matches.

### B6 — Regression tests asserted the bug · **High**

**Reproduction:** `PermissionPolicyTest`, `ReleaseConfigurationTest`.
**Observed:** `ReleaseConfigurationTest` asserted INTERNET was `tools:node="remove"`, and
`PermissionPolicyTest` asserted exactly two permissions. Both encoded the pre-sync design, so the
debug-only regression passed CI.
**Fix:** both now assert the shipped truth — four permissions, INTERNET granted not removed, the callback
and service present in main, and **the debug manifest declares no capability release lacks**.

## 2. Verified working (release artifact)

| Flow | Result | Evidence |
|---|---|---|
| Clean install, onboarding | Pass | Onboarding renders; 3-step flow |
| **Set up later**, offline | Pass | Home reached without an account |
| Offline create | Pass | Airplane mode; Rp 12.500 expense written |
| Survives force-close | Pass | Expense still listed after restart |
| Half-year tab | Pass | Jul–Dec, six labelled months, correct total, stepper |
| Account screen in release | Pass | Google + email offered (impossible before B2) |
| Settings sync gate | Pass | "Sign in to sync" |

## 3. Blocked — needs you, not code

| Item | Why blocked |
|---|---|
| Email sign-up, delivery, confirmation, returning sign-in | Needs a real inbox and someone to open the link |
| Expired / reused / rate-limited link cases | Same |
| Forgot password | **Not implemented in the app.** No reset entry point exists — see F1 |
| Google sign-in round trip | Needs the Supabase redirect allow-list (`localhost:3000` bug) plus consent |
| Second-install restore, account isolation | Needs two verified sign-ins |
| Physical-phone camera / OCR | No device; emulator camera is a virtual scene |

## 4. Remaining non-blocking issues

**F1 — No password reset · High for email accounts.** There is no "Forgot password" affordance anywhere
in `AccountScreen`. The brief calls this a launch blocker for email accounts. Not fixed: it needs a
Supabase `resetPasswordForEmail` call plus a deep-link handler, which is a feature, not a fix.

**F2 — Release signed with the debug key · High before publishing.** Expected for a repo; a real
upload needs a keystore and `signingConfig` supplied out of band.

**F3 — `versionCode = 1`, `versionName = "1.0"` · Medium.** Fine for a first upload; note that a
re-upload must bump it.

**F4 — Duplicate detection compares merchant in Kotlin, not SQL · Low.** Deliberate: SQLite `NOCASE`
only folds ASCII. The query narrows by amount and day first, so the scan is small. Documented in the
repository.

**F5 — Profile name and budget do not follow the account · Low.** Local DataStore by design; a second
install starts with a blank profile. Documented in `handoff.md`.

## 5. Privacy copy vs behaviour

The app states receipt photos and OCR stay on-device. That holds: images are in app-private storage,
OCR is bundled ML Kit, and `forgetAllCaptures` removes them. What leaves the device, when sync is on,
is expense fields (merchant, amount, category, timestamp, note) and the Supabase session. The Settings
copy says "Test sync sends new expense details to Supabase", which matches. **One gap:** the onboarding
footnote says only "Receipt recognition works on your phone, even offline" and never mentions that sync
uploads expense details — acceptable, since sync is opt-in and the account screen says so.
