package org.umn.lensspent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rules a password reset has to obey, asserted against the source that implements them.
 *
 * Recovery is the one auth flow where getting it wrong is silent and expensive: a link that opens a
 * usable form without a session teaches the user their password changed when it did not, and an error
 * message that names which addresses exist is an account-discovery oracle. These are static checks
 * because the behaviour they guard needs a real inbox to exercise, and the shape of the code is what can
 * be pinned here.
 */
class PasswordRecoveryPolicyTest {

    private val sync = java.io.File(
        "src/main/java/org/umn/lensspent/data/sync/ExpenseSync.kt"
    ).readText()
    private val dataSource = java.io.File(
        "src/main/java/org/umn/lensspent/data/sync/SupabaseExpenseDataSource.kt"
    ).readText()
    private val account = java.io.File(
        "src/main/java/org/umn/lensspent/ui/settings/AccountScreen.kt"
    ).readText()
    private val newPassword = java.io.File(
        "src/main/java/org/umn/lensspent/ui/settings/SetNewPasswordScreen.kt"
    ).readText()
    private val activity = java.io.File("src/main/java/org/umn/lensspent/MainActivity.kt").readText()

    @Test
    fun `recovery has its own callback path, separate from sign-in`() {
        assertTrue(
            "recovery must return on its own path",
            dataSource.contains("RecoveryRedirect") && dataSource.contains("/auth/recovery")
        )
        assertTrue(
            "the recovery path must be compared explicitly",
            sync.contains("uri.path != \"/recovery\"")
        )
    }

    @Test
    fun `the recovery request uses a PKCE challenge and the recovery redirect`() {
        assertTrue(
            "the request must carry a challenge and ask for the recovery redirect",
            dataSource.contains("/auth/v1/recover") &&
                dataSource.contains("RecoveryRedirect") &&
                dataSource.contains("withChallenge")
        )
    }

    /** The confirmation must not differ between a registered and an unregistered address. */
    @Test
    fun `the reset reply is the same for every address`() {
        assertTrue(
            "the confirmation must be conditional on nothing about the account",
            sync.contains("If an account exists for that address")
        )
        // The success text is returned on the non-rate-limited path, whatever the server said.
        assertFalse(
            "no branch may name the address as unknown",
            sync.contains("no account") || sync.contains("not registered") ||
                sync.contains("user not found")
        )
    }

    /** The password screen is unlocked by an exchanged link, never by navigating to it. */
    @Test
    fun `the new password screen is gated on a completed exchange`() {
        assertTrue(
            "the screen must read the recovery gate",
            newPassword.contains("recoveryReady")
        )
        assertTrue(
            "the app root must not draw the ledger while a recovery is pending",
            activity.contains("recoveryReady") && activity.contains("SetNewPasswordScreen")
        )
        assertTrue(
            "the terminal flag is only set after a successful exchange",
            sync.contains("_recoveryReady.value = true")
        )
    }

    @Test
    fun `expired and reused links are told apart from a wrong device`() {
        assertTrue(
            "an expired or used link gets its own message",
            sync.contains("expired or was already used")
        )
        assertTrue(
            "a link opened elsewhere gets its own message",
            sync.contains("opened on a different device")
        )
    }

    @Test
    fun `the new password is confirmed before it is saved`() {
        assertTrue(
            "the screen must ask twice",
            newPassword.contains("Confirm new password") && newPassword.contains("don’t match")
        )
        assertTrue("short passwords must be refused", newPassword.contains("at least 8 characters"))
    }

    /** A reset must not hand the account to a different owner. */
    @Test
    fun `recovery respects the installation's owner binding`() {
        assertTrue(
            "the recovery exchange must check the owner",
            sync.contains("ownerMatches") && sync.contains("CloudOwnerMismatch")
        )
    }

    /**
     * Credentials must never reach the log buffer.
     *
     * Two things are checked, because either one alone gives false confidence: no log call may
     * interpolate a value into its message, and no log call may take one of these identifiers as an
     * argument. A literal that merely *mentions* a password - "password reset request was refused" - is
     * fine and must not trip this.
     */
    @Test
    fun `no password or link is logged`() {
        val logCall = Regex("""AppLog\.\w+\(([^)]*)\)""")
        listOf("ExpenseSync.kt" to sync, "SupabaseExpenseDataSource.kt" to dataSource,
            "AccountScreen.kt" to account, "SetNewPasswordScreen.kt" to newPassword,
            "MainActivity.kt" to activity).forEach { (name, source) ->
            logCall.findAll(source).forEach { match ->
                val arguments = match.groupValues[1]
                assertFalse(
                    "$name logs an interpolated value, which can carry a secret: $arguments",
                    arguments.contains("$")
                )
                // Strip string literals first: the *word* "password" in a fixed message is harmless,
                // while the *identifier* would mean a value is going out.
                val code = arguments.replace(Regex("\"[^\"]*\""), "\"\"")
                assertFalse(
                    "$name logs a credential identifier: $arguments",
                    Regex("""\b(password|accessToken|refreshToken|code|verifier|recovery_access)\b""")
                        .containsMatchIn(code)
                )
            }
        }
    }
}
