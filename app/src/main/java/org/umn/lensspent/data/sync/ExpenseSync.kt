package org.umn.lensspent.data.sync

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.umn.lensspent.BuildConfig
import org.umn.lensspent.data.local.TransactionDao

class ExpenseSync(
    private val context: Context,
    private val dao: TransactionDao
) {
    private val preferences = context.getSharedPreferences("expense_sync", Context.MODE_PRIVATE)
    private val project = BuildConfig.SUPABASE_URL
    private val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    private val remote = SupabaseExpenseDataSource(project, publishableKey)
    val configured = !BuildConfig.DEMO_LEDGER && project.isNotBlank() && publishableKey.isNotBlank() &&
        preferences.getString("project", project) == project
    private val scheduler = context.getSystemService(JobScheduler::class.java)
    private val mutex = Mutex()
    private val mutableEnabled = MutableStateFlow(configured && preferences.getBoolean("enabled", false))
    val enabled = mutableEnabled.asStateFlow()
    val active: Boolean get() = enabled.value
    val pendingCount = dao.observePendingCount()
    private val mutableProblem = MutableStateFlow(false)
    val hasProblem = mutableProblem.asStateFlow()
    private val mutableSyncing = MutableStateFlow(false)
    val syncing = mutableSyncing.asStateFlow()
    private val mutableAccount = MutableStateFlow(readAccount())
    val account = mutableAccount.asStateFlow()
    private val mutableAccountMessage = MutableStateFlow<String?>(null)
    val accountMessage = mutableAccountMessage.asStateFlow()

    /**
     * Whether this device has an account that can hold synced expenses.
     *
     * A guest does not count. Guest sync is backed by an anonymous Supabase identity, which is real but
     * cannot be signed into from another phone and is invisible in the dashboard, so offering it as
     * "sync" would promise a restore that does not exist. Sync is therefore gated on a named account,
     * and the settings screen uses this to say what is missing rather than showing a switch that only
     * half works.
     */
    val hasAccount: Boolean get() = account.value.email != null && !account.value.guest

    /** [hasAccount] as a flow, for screens that need to recompose when the account changes. */
    val hasAccountFlow = account.map { it.email != null && !it.guest }

    suspend fun signIn(email: String, password: String) = accountAction {
        // A pre-account build stored the refresh token without its owner ID.
        if (preferences.getString("user_id", null) == null) refreshExisting()
        val session = remote.signIn(email, password)
        acceptAccount(session)
        "Signed in"
    }

    suspend fun signUp(email: String, password: String?) = accountAction {
        val existing = refreshExisting()
        val verifier = newPkceVerifier()
        val challenge = pkceChallenge(verifier)
        when {
            existing?.user?.anonymous == true -> {
                remote.linkEmail(email, existing, challenge)
                if (!preferences.edit().putString("link_email", email).putString("pkce", verifier).commit()) {
                    throw IOException("Unable to save email verification")
                }
                mutableAccount.value = readAccount()
                "Open the verification link in your inbox, then set a password here."
            }
            existing != null -> "This installation already has a cloud account."
            password != null -> {
                val session = remote.signUp(email, password, challenge)
                if (session == null) {
                    storeVerifier(verifier)
                    "Check your inbox to confirm your email, then sign in."
                } else {
                    acceptAccount(session)
                    "Account created"
                }
            }
            else -> "Enter a password to create your account."
        }
    }

    suspend fun refreshAccount() = accountAction {
        refreshExisting()
        if (account.value.needsPassword) "Email verified. Choose a password."
        else "Open the verification link in your inbox first."
    }

    suspend fun finishEmailAccount(password: String) = accountAction {
        val session = refreshExisting() ?: throw IOException("Missing account session")
        if (!readAccount().needsPassword) return@accountAction "Verify your email first."
        remote.setPassword(password, session)
        if (!preferences.edit().remove("link_email").remove("pkce").commit()) {
            throw IOException("Unable to save linked account")
        }
        mutableAccount.value = readAccount()
        schedule()
        "Email account ready"
    }

    suspend fun startGoogle(): Uri? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!configured) return@withLock null
            mutableAccountMessage.value = null
            try {
                val knownPermanent = preferences.getString("user_id", null) != null &&
                    !preferences.getBoolean("guest", false)
                val existing = if (knownPermanent) null else refreshExisting()?.takeIf { it.user.anonymous }
                val verifier = newPkceVerifier()
                val url = remote.googleUrl(pkceChallenge(verifier), existing)
                storeVerifier(verifier)
                url
            } catch (error: IOException) {
                mutableAccountMessage.value = accountError(error)
                null
            } catch (_: JSONException) {
                mutableAccountMessage.value = "Couldn’t start Google sign-in. Try again."
                null
            }
        }
    }

    suspend fun finishAuthRedirect(uri: Uri) {
        if (uri.scheme != "org.umn.lensspent.mint" || uri.host != "auth" || uri.path != "/callback") return
        accountAction {
            val verifier = preferences.getString("pkce", null)
                ?: return@accountAction "Start sign-in on this device before opening the link."
            val code = uri.getQueryParameter("code")?.takeIf { it.isNotBlank() }
                ?: return@accountAction "Sign-in was interrupted. Try again from Settings."
            val session = remote.exchange(code, verifier)
            acceptAccount(session)
            if (account.value.needsPassword) "Email verified. Choose a password." else "Signed in"
        }
    }

    private suspend fun accountAction(action: () -> String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!configured) return@withLock
            mutableAccountMessage.value = try {
                action()
            } catch (error: IOException) {
                accountError(error)
            } catch (_: JSONException) {
                "Couldn’t complete sign-in. Try again."
            }
        }
    }

    private fun accountError(error: IOException): String = when (error) {
        is CloudOwnerMismatch -> "This device’s sync is linked to a different account. Use the original account here."
        is AuthRequestException -> when (error.key) {
            "invalid_credentials" -> "Check your email and password and try again."
            "email_not_confirmed" -> "Confirm your email before signing in."
            "email_address_not_authorized" -> "Email delivery is restricted for this app. Try a different address or contact support."
            "email_exists", "identity_already_exists" -> "This identity already belongs to an account."
            "weak_password" -> "Choose a longer, less common password."
            "over_email_send_rate_limit", "over_request_rate_limit" -> "Too many attempts. Try again later."
            "manual_linking_disabled" -> "Linking is disabled in the Supabase project."
            "flow_state_not_found" ->
                "Sign-in expired before it came back. Start again from this screen, and keep the browser tab open until LensSpent reopens."
            else -> "The account service couldn’t complete this request. Try again."
        }
        else -> "Couldn’t reach the account service. Check your connection and try again."
    }

    private fun readAccount(): CloudAccount {
        val email = preferences.getString("email", null)
        val linkEmail = preferences.getString("link_email", null)
        return CloudAccount(
            email = email,
            guest = preferences.getBoolean("guest", false),
            emailToVerify = linkEmail,
            needsPassword = linkEmail != null && linkEmail.equals(email, ignoreCase = true) &&
                !preferences.getBoolean("guest", false)
        )
    }

    private fun storeVerifier(verifier: String) {
        if (!preferences.edit().putString("pkce", verifier).commit()) {
            throw IOException("Unable to save verification state")
        }
    }

    private fun refreshExisting(): SupabaseExpenseDataSource.Session? {
        val refresh = preferences.getString("refresh", null) ?: return null
        return remote.authenticate(refresh).also(::persistSession)
    }

    private fun persistSession(session: SupabaseExpenseDataSource.Session) {
        val user = session.user
        if (!ownerMatches(preferences.getString("user_id", null), user.id)) throw CloudOwnerMismatch()
        if (!preferences.edit().putString("project", project).putString("refresh", session.refreshToken)
                .putString("user_id", user.id).putString("email", user.email).putBoolean("guest", user.anonymous)
                .commit()
        ) throw IOException("Unable to save sync session")
        mutableAccount.value = readAccount()
    }

    private fun acceptAccount(session: SupabaseExpenseDataSource.Session) {
        persistSession(session)
        if (!preferences.edit().remove("pkce").putBoolean("enabled", true).commit()) {
            throw IOException("Unable to enable account sync")
        }
        mutableEnabled.value = true
        mutableProblem.value = false
        schedule()
    }

    /**
     * Drops the session and turns syncing off, but leaves the ledger on the device.
     *
     * The stored `user_id` is deliberately kept. It is what [persistSession] checks to refuse a
     * session for a different account, so clearing it would let the next person to sign in adopt
     * expenses they did not enter. A guest cannot sign out at all: an anonymous identity has no
     * credentials, so losing it would strand the expenses already uploaded under it.
     */
    suspend fun signOut(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            scheduler.cancel(UploadJob)
            scheduler.cancel(RecoveryJob)
            val cleared = preferences.edit()
                .remove("refresh")
                .remove("email")
                .remove("guest")
                .remove("pkce")
                .remove("link_email")
                .putBoolean("enabled", false)
                .commit()
            if (cleared) {
                mutableEnabled.value = false
                mutableAccount.value = readAccount()
                mutableAccountMessage.value = "Signed out. Your expenses stay on this device."
            }
            cleared
        }
    }

    /** Clears a leftover message so a fresh screen does not open on an old failure. */
    fun clearAccountMessage() {
        mutableAccountMessage.value = null
    }

    suspend fun setEnabled(value: Boolean): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!configured) return@withLock false
            // Turning sync on needs somewhere for the rows to belong. Off is always allowed, so a
            // signed-out device can still stop uploads.
            if (value && !hasAccount) return@withLock false
            val saved = preferences.edit().putString("project", project).putBoolean("enabled", value).commit()
            if (!saved) return@withLock false
            mutableEnabled.value = value
            mutableProblem.value = false
            if (value) schedule() else {
                scheduler.cancel(UploadJob)
                scheduler.cancel(RecoveryJob)
            }
            true
        }
    }

    fun schedule() {
        if (!active) return
        val component = ComponentName(context, ExpenseSyncJob::class.java)
        if (scheduler.getPendingJob(RecoveryJob) == null) {
            scheduler.schedule(
                JobInfo.Builder(RecoveryJob, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .setPeriodic(15 * 60 * 1000L)
                    .build()
            )
        }
        if (scheduler.getPendingJob(UploadJob) == null) {
            scheduler.schedule(
                JobInfo.Builder(UploadJob, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .build()
            )
        }
    }

    internal suspend fun synchronize(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!active) return@withLock false
            mutableSyncing.value = true
            try {
                val session = remote.authenticate(preferences.getString("refresh", null))
                persistSession(session)
                var pending = dao.nextPendingExpense()
                for (index in 0 until 50) {
                    val current = pending ?: break
                    ensureActive()
                    remote.send(current, session.accessToken)
                    dao.acknowledgeExpense(current.entry.localId, current.entry.revision)
                    pending = dao.nextPendingExpense()
                }
                var after: String? = null
                do {
                    ensureActive()
                    val page = remote.readPage(after, session.accessToken)
                    for (change in page) {
                        dao.mergeRemoteExpense(change.id, change.revision, change.expense)
                    }
                    after = page.lastOrNull()?.id
                } while (after != null)
                mutableProblem.value = false
                pending != null
            } catch (_: IOException) {
                mutableProblem.value = true
                true
            } catch (_: JSONException) {
                mutableProblem.value = true
                true
            } finally {
                mutableSyncing.value = false
            }
        }
    }

    private companion object {
        const val UploadJob = 7340
        const val RecoveryJob = 7341
    }
}

private class CloudOwnerMismatch : IOException()
