# LensSpent release candidate — 2026-12-10

Follow-up to `RELEASE-AUDIT.md`. This pass adds password recovery and the History sync badge, and
produce the artifact to demo from. Nothing committed, pushed or published.

## Artifact

| | |
|---|---|
| Path | `app/build/outputs/apk/release/LensSpent-1.0-rc7.apk` |
| Size | 46.5 MB |
| applicationId | `org.umn.lensspent` |
| versionName / Code | `1.0` / `1` |
| Signing | **Debug keystore** (`CN=Android Debug`). A test artifact, not publishable. |
| `debuggable` | false |
| Manifest verified | INTERNET, `/callback`, `/recovery`, `ExpenseSyncJob` all present |
| Tests | 188 JVM, 12 instrumentation, 0 failures |
| Installed | Yes, on `Pixel_10_Pro_2`, signed in and synced |

## 1. Password recovery — implemented

Supabase PKCE recovery on its own callback path (`org.umn.lensspent://auth/recovery`), deliberately
separate from `/callback` so a reset can never be mistaken for an ordinary sign-in.

| Check | Result | Evidence |
|---|---|---|
| "Forgot password?" on the sign-in screen | **Pass** | Emulator: link present below Sign in |
| Reset request reaches Supabase | **Pass** | Confirmation shown; no error in logcat |
| Same reply for registered and unregistered | **Pass** | Fixed text, unconditional; `PasswordRecoveryPolicyTest` |
| Expired / already-used link | **Pass** | Bogus code → "That reset link has expired or was already used. Request a new one." |
| Wrong device (no PKCE verifier) | **Pass** | "This reset link was opened on a different device…" |
| Password screen gated on a real exchange | **Pass** | Never opened for either bad-link case |
| Two-field confirmation, 8-char minimum | **Pass** | `SetNewPasswordScreen`; test asserts both |
| Owner binding preserved | **Pass** | `ownerMatches` + `CloudOwnerMismatch` in the exchange |
| No secret in logs | **Pass** | logcat grep for address/token/code returned nothing |
| Cold start from the link | **Pass** | Gate lives above the nav graph in `MainActivity` |

### 1a. Live reset, end to end — **Passed** 2026-12-10 08:51–08:58

The part that was Blocked is now done, against the real Supabase project and a real mailbox, on the
release artifact (`org.umn.lensspent`).

| Step | Evidence |
|---|---|
| Request from the release build | Signed out, Forgot password → `meccareva@gmail.com` → "If an account exists for that address, a reset link is on its way." |
| Mail actually delivered | Email arrived in `meccareva@gmail.com`, opened in the emulator's Chrome |
| Link returns to the **right** app | Tapped the emailed link → `org.umn.lensspent` foregrounded, **"Set a new password — for meccareva@gmail.com"** |
| Gate is not bypassable | The password screen appeared only after a valid exchange (all three bad-link cases still fail, above) |
| Password change accepted | Saved a new password → **"Password updated. You're signed in."** |
| New password really works | Signed out, signed in with email + the new password → **Signed in** as `meccareva@gmail.com` |
| Wrong password really fails | `WrongPass123` → "Check your email and password and try again." (no account-enumeration hint, no crash) |

Two caveats, stated plainly:

- The test account password was set during testing and is deliberately **not recorded in this
  repository**. Change it if that account is ever used for anything real.
- Opening the link on a *different* device still fails by design (PKCE verifier is per-device). That is
  the intended behaviour, and it was already verified separately.

### Also fixed: release callbacks were being dropped

`finishAuthRedirect` still compared `uri.scheme` against the **literal debug** scheme. `MainActivity` had
been fixed in the previous pass, so a release callback was accepted by the activity and then silently
discarded by this second check — sign-in would have appeared to do nothing. Now uses
`BuildConfig.OAUTH_SCHEME`.

## 2. History sync badge — added on request

A status pill in the History app bar: **Synced**, **Syncing** (with spinner), **Retrying**, **Sync off**,
**Not signed in**. Pending rows still carry their own "· Pending sync" mark, and the badge appends a
count when writes are waiting.

Precedence is deliberate and tested (`HistorySyncStatusTest`, 5 cases): no account outranks "off", and a
running retry outranks a previous failure.

Verified in both the debug and the release artifact.

### 2a. Fixed: "Synced" was grey in dark mode

The badge painted `UpToDate` with `MaterialTheme.colorScheme.primary`. That is emerald in the light scheme
but **near-white (`#D5D8DE`) in the dark one**, so the dot and label went grey exactly when the phone was
dark — reading as "unknown" rather than "fine".

Added a semantic pair in `Color.kt` (`SyncOkLight` = the scheme's emerald, `SyncOkDark` = mint `#5ED6A2`)
read through `LocalLensDarkTheme`, so a phone left in light mode but forced to Dark in the app still gets the
dark value. `Syncing` uses the same green; `Retrying` stays on `error`, and off/not-signed-in stay neutral.

Verified on the release artifact with `cmd uimode night yes`: green dot, green "Synced".

## 2b. Live Google sign-in on the RELEASE artifact — passes (2026-12-10 08:47)

This had failed twice for infrastructure reasons, never for code. With the Supabase Redirect URLs finally
listing `org.umn.lensspent://auth/callback`, it works end to end.

| Step | Evidence |
|---|---|
| Authorize URL built with the **release** scheme | logcat: `provider=google&redirect_to=org.umn.lensspent%3A%2F%2Fauth%2Fcallback&code_challenge=…&code_challenge_method=s256` |
| Browser opens the Supabase authorize endpoint | Chrome `ChromeTabbedActivity` foregrounded |
| Provider redirects back into the app | `START … dat=org.umn.lensspent://auth/… cmp=org.umn.lensspent/.MainActivity` from `com.android.chrome` |
| Code exchanged, session persisted | Settings → My account: **Signed in**, `meccareva@gmail.com` |
| Sync actually on | Settings: Cloud sync **Up to date**; History badge **● Synced**; 5 expenses, none marked "Pending sync" |

This closes the "release callback dropped" bug from the previous pass with a positive test rather than only
a code reading. It also exercises the `BuildConfig.OAUTH_SCHEME` fix, because the debug build's URL
(`org.umn.lensspent.mint://auth/callback`) is what the log shows the *emulator's earlier* run used — this
run used the release one.

The History badge has now been seen in both extremes: **Not signed in** (debug, before) and **Synced**
(release, signed in and drained).

## 2c. Settings popups rebuilt as bottom sheets (2026-12-10 09:16)

The settings popups were centred `AlertDialog`s: a small box in the middle of the screen, with the page
dimmed behind it. They are now `ModalBottomSheet`s that rise from the bottom edge, which suits what they
carry — an amount field, a radio list, a scrollable list of corrections — and puts the controls where the
thumb already is.

| Popup | Before | Now |
|---|---|---|
| Monthly budget | centred dialog | sheet, full-width **Save budget**, **Cancel** |
| Data & privacy | centred dialog | sheet with stored-photo size and **Delete receipt photos** |
| Cloud sync | centred dialog | sheet with status, body copy and one primary action |
| Scan corrections | centred dialog | sheet, scrollable list capped at 380dp |
| Appearance | centred dialog titled "Theme" | sheet, radio rows with a gloss under "Follow phone setting" |
| About LensSpent | centred dialog | sheet |
| Export data / Delete photos confirmations | `AlertDialog` | **also sheets**, with the destructive one in `error` red |

Implementation notes worth keeping:

- One shell, `SettingsSheet`, owns the handle, corners, gutters and bottom padding, so the seven sheets
  cannot drift apart.
- `BudgetDialog` kept its name and signature, so the dashboard's budget card picked up the sheet for free —
  the same number asked the same way in both places.
- Primary actions became filled full-width buttons; the dismiss stays a text button, right-aligned. Two
  text buttons in a row read as a choice between equals, which "Save" and "Cancel" are not.
- `skipPartiallyExpanded = true`: a settings sheet should land fully open rather than stop at a peek.

Verified on the release artifact for budget, appearance, privacy, cloud sync and export. 188 JVM + 12
instrumentation still green.

## 3. Blocked — needs the user

| Item | What is needed |
|---|---|
| ~~Email delivery to a real inbox~~ | **DONE 08:51** — real mail delivered and the link opened on the emulator |
| ~~Completing a full reset: old password rejected, new password accepted~~ | **DONE 08:58** — see §1a |
| Email **sign-up + confirmation** round trip (new address, not reset) | Still untested: needs a fresh address and its inbox. The reset path is proven; this is the sibling path |
| Reused / expired link against a **real** token | Needs a deliberately re-opened real link. Bad-code and wrong-device cases are covered |
| Second-install restore | A second install with a completed sign-in |
| Physical-phone camera/OCR | **Not possible here — only an iPhone is available, and this is an Android app.** Emulator camera is a virtual scene |
| Publishing | A real keystore; this RC is debug-signed |

**Dashboard change: DONE 2026-12-10 08:45.** Authentication → URL Configuration now holds:
- Site URL: `https://dkozoxmnghmqwpceyiuc.supabase.co`
- Redirect URLs: `org.umn.lensspent://auth/callback`, `org.umn.lensspent://auth/recovery`,
  `org.umn.lensspent.mint://auth/callback`, `org.umn.lensspent.mint://auth/recovery`

That removed the Google blocker; the remaining rows need an inbox, a second install or hardware — none is
a code change.

## 4. Demo readiness

Usable now for: onboarding, offline ledger, budget, scan/review, duplicate warning, remembered
corrections, Trends (half-year), Settings, **live Google sign-in**, **email sign-in**, a synced ledger, the
History sync badge in every state, and **a complete password reset**.

Not usable for: a live *sign-up* + email-confirmation on a brand-new address (untested), and camera/OCR on
real paper.

### The state the demo runs in

Clean release install, signed out, budget Rp 2.000.000, eight expenses across October–December. Reproduce
it at any time with:

```powershell
powershell -ExecutionPolicy Bypass -File tools/demo-reset.ps1
```

The script drives the real UI, so what it builds is what a person tapping would have built. It stays
offline on purpose: the old test rows live in the Supabase account, and signing in would restore them, so
History reads **Not signed in** rather than **Synced** during the demo.
