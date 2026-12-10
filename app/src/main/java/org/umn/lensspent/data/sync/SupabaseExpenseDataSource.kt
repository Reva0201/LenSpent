package org.umn.lensspent.data.sync

import android.net.Uri
import java.io.IOException
import java.net.URL
import java.util.UUID
import javax.net.ssl.HttpsURLConnection
import org.json.JSONArray
import org.json.JSONObject
import org.umn.lensspent.BuildConfig
import org.umn.lensspent.data.local.entity.PendingExpense
import org.umn.lensspent.data.local.entity.TransactionEntity

internal class SupabaseExpenseDataSource(private val project: String, private val publishableKey: String) {
    class Session(val accessToken: String, val refreshToken: String, val user: CloudUser)

    data class Change(val id: String, val revision: Long, val expense: TransactionEntity?)

    fun authenticate(refreshToken: String?): Session {
        val session = if (refreshToken == null) {
            JSONObject(request("/auth/v1/signup", JSONObject()))
        } else {
            JSONObject(request("/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refreshToken)))
        }
        return session.toSession()
    }

    fun signIn(email: String, password: String): Session =
        JSONObject(request("/auth/v1/token?grant_type=password", credentials(email, password))).toSession()

    fun signUp(email: String, password: String, challenge: String): Session? {
        val response = JSONObject(request("/auth/v1/signup?redirect_to=${Uri.encode(AuthRedirect)}",
            credentials(email, password).withChallenge(challenge)))
        return if (response.has("access_token")) response.toSession() else null
    }

    fun linkEmail(email: String, session: Session, challenge: String) {
        request("/auth/v1/user?redirect_to=${Uri.encode(AuthRedirect)}",
            JSONObject().put("email", email).withChallenge(challenge), session.accessToken, method = "PUT")
    }

    fun setPassword(password: String, session: Session) {
        request("/auth/v1/user", JSONObject().put("password", password), session.accessToken, method = "PUT")
    }

    fun googleUrl(challenge: String, session: Session?): Uri {
        val query = Uri.Builder()
            .appendQueryParameter("provider", "google")
            .appendQueryParameter("redirect_to", AuthRedirect)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "s256")
        if (session == null) return Uri.parse("$project/auth/v1/authorize").buildUpon()
            .encodedQuery(query.build().encodedQuery)
            .build()
        query.appendQueryParameter("skip_http_redirect", "true")
        val path = "/auth/v1/user/identities/authorize?${query.build().encodedQuery}"
        val uri = Uri.parse(JSONObject(request(path, accessToken = session.accessToken)).getString("url"))
        if (uri.scheme != "https" || uri.host != "accounts.google.com" || uri.userInfo != null) {
            throw IOException("Unexpected Google authorization address")
        }
        return uri
    }

    fun exchange(code: String, verifier: String): Session =
        JSONObject(request("/auth/v1/token?grant_type=pkce",
            JSONObject().put("auth_code", code).put("code_verifier", verifier))).toSession()

    /**
     * Asks the project to send a recovery email.
     *
     * The PKCE challenge travels with the request so only this device can exchange the code the link
     * carries: a link forwarded to someone else cannot be completed without the verifier that stays on
     * the phone that asked. Supabase answers 200 for unknown addresses too, which is what keeps the
     * caller's reply identical either way.
     */
    fun requestPasswordReset(email: String, challenge: String) {
        request(
            "/auth/v1/recover?redirect_to=${Uri.encode(RecoveryRedirect)}",
            JSONObject().put("email", email.trim()).withChallenge(challenge)
        )
    }

    private fun credentials(email: String, password: String): JSONObject =
        JSONObject().put("email", email).put("password", password)

    private fun JSONObject.withChallenge(challenge: String): JSONObject =
        put("code_challenge", challenge).put("code_challenge_method", "s256")

    private fun JSONObject.toSession(): Session {
        val user = getJSONObject("user")
        val email = user.optString("email").takeIf { !user.isNull("email") && it.isNotBlank() }
        return Session(getString("access_token"), getString("refresh_token"),
            CloudUser(user.getString("id"), email, user.optBoolean("is_anonymous")))
    }

    fun send(expense: PendingExpense, accessToken: String) {
        val row = expense.expense
        val payload = JSONObject()
            .put("expense_id", expense.entry.remoteId)
            .put("expense_revision", expense.entry.revision)
            .put("expense_deleted", row == null)
            .put("expense_merchant", row?.merchant ?: JSONObject.NULL)
            .put("expense_amount", row?.amount ?: JSONObject.NULL)
            .put("expense_category_id", row?.categoryId ?: JSONObject.NULL)
            .put("expense_occurred_at", row?.occurredAt ?: JSONObject.NULL)
            .put("expense_note", row?.note ?: JSONObject.NULL)
        request("/rest/v1/rpc/apply_expense_change", payload, accessToken)
    }

    fun readPage(after: String?, accessToken: String): List<Change> {
        val columns = "id,revision,deleted,merchant,amount,category_id,occurred_at,note"
        val cursor = after?.let { "&id=gt.$it" }.orEmpty()
        val response = JSONArray(request("/rest/v1/expenses?select=$columns&order=id.asc&limit=100$cursor",
            accessToken = accessToken))
        return List(response.length()) { index ->
            val row = response.getJSONObject(index)
            val id = UUID.fromString(row.getString("id")).toString()
            val expense = if (row.getBoolean("deleted")) null else TransactionEntity(
                merchant = row.getString("merchant"),
                amount = row.getLong("amount"),
                categoryId = row.getLong("category_id"),
                occurredAt = row.getLong("occurred_at"),
                note = if (row.isNull("note")) null else row.getString("note")
            )
            Change(id, row.getLong("revision"), expense)
        }
    }

    private fun request(
        path: String,
        body: JSONObject? = null,
        accessToken: String? = null,
        method: String = if (body == null) "GET" else "POST"
    ): String {
        val connection = URL(project + path).openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.requestMethod = method
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("apikey", publishableKey)
            if (accessToken != null) connection.setRequestProperty("Authorization", "Bearer $accessToken")
            if (body != null) {
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            if (connection.responseCode !in 200..299) {
                val error = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                val parsed = error?.let { runCatching { JSONObject(it) }.getOrNull() }
                throw AuthRequestException(parsed?.optString("error_code").orEmpty())
            }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

/**
 * Where the OAuth provider sends the browser back to.
 *
 * Built from the built-in application id rather than a literal so the debug and release artifacts each
 * claim their own scheme - they have different app ids, so they must have different callbacks. The
 * manifest declares the same value through a placeholder; a literal in both places was how the debug
 * build's scheme ended up compiled into a release that could never receive it.
 */
internal val AuthRedirect: String get() = "${BuildConfig.OAUTH_SCHEME}://auth/callback"

/**
 * Where a password-recovery link returns to.
 *
 * A separate path from [AuthRedirect] on purpose. A recovery exchange produces a session that may set a
 * new password, so it must never arrive on the same door as an ordinary sign-in: conflating them would
 * let a recovery link drop the user straight into the app with the old password still in place, and
 * would make "we only open the password screen after a valid recovery exchange" impossible to enforce.
 */
internal val RecoveryRedirect: String get() = "${BuildConfig.OAUTH_SCHEME}://auth/recovery"
internal class AuthRequestException(val key: String) : IOException("Supabase rejected a request")
