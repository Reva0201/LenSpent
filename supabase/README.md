# LensSpent Supabase test sync

Apply both SQL migrations in filename order and enable anonymous sign-ins in the test project's Authentication settings.

Build the debug variant with `-PdemoLedger=false` and supply the `supabaseUrl` and `supabasePublishableKey` Gradle properties. They can also be set through `ORG_GRADLE_PROJECT_supabaseUrl` and `ORG_GRADLE_PROJECT_supabasePublishableKey`. Use the public project URL and a key starting with `sb_publishable_`.

In the app, open **Settings → Cloud sync · Test → Enable test sync**. Save a synthetic expense in airplane mode, verify **1 pending** in Settings, then reconnect and wait for **Up to date**. The expense should appear once in the Supabase `public.expenses` table. Editing it updates the same row. Deleting it clears its expense fields and records the deletion revision so delayed uploads cannot bring it back.

The test build syncs with an anonymous account tied to this installation. Keep its app data for the duration of testing. New expenses created while test sync is enabled are enrolled. Receipt images and raw OCR stay on-device.

Room remains the UI's source of truth. A transaction and its queued revision are saved together. Retrying the same UUID and revision has no effect on the server. A higher revision wins, and Supabase keeps the first accepted write for an equal revision. Pulls preserve pending local changes and reconcile confirmed entries against the server. A remote deletion clears the expense details and retains a revision so delayed writes cannot restore it.

The background job runs automatically once Android reports connectivity and refreshes periodically while sync is enabled. It also runs when the app starts or a local expense changes. Settings shows the overall status and History labels individual pending expenses.

## Account setup

The configured build offers account setup after onboarding. Choose **Set up later** to go to the offline ledger, then open **Settings → My account** whenever you want sync. A fresh installation can sign in with Google or create an email account, confirm the inbox link, and return to LensSpent. Returning email users can sign in with their email and password. On a second installation, signing in with the same account pulls its synced expenses into Room. Offline-only expenses stay on their original device.

For the hosted Google flow, create a **Web application** OAuth client in Google Auth Platform. Set its authorized redirect URI to the Supabase Google provider callback shown in the project dashboard. Enter the Google client ID and secret directly in Supabase Authentication → Sign In / Providers → Google. In Authentication → URL Configuration add `org.umn.lensspent.mint://auth/callback` to Redirect URLs. Keep email confirmation enabled for email sign-up. Configure an SMTP provider to send confirmation links to recipients outside the project's team.

Turn on **Allow manual linking** to upgrade existing guest users without changing their expense owner. Guests can link an unused Google account or verify a new email and then set a password. An installation with an existing cloud owner accepts sessions only for that owner. To test restore, use a second installation or device with the same account.
