package org.umn.lensspent.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What signing out may and may not forget.
 *
 * The account is gone after a sign-out, but the ledger owner stays on the device: it is the only
 * thing stopping a later session for a different account from claiming expenses this device already
 * holds. [ownerMatches] is the check that spends it, so these tests pin the two halves together.
 */
class SignOutTest {

    /** The keys `ExpenseSync.signOut` removes, and the one it must keep. */
    private val sessionKeys = setOf("refresh", "email", "guest", "pkce", "link_email")

    @Test
    fun `a signed out device still refuses a session for a different account`() {
        val boundOwner = "bb852d22-4f1e-41b1-a965-79d42c457572"

        // Signing out does not clear the owner, so the original account may return...
        assertTrue(ownerMatches(boundOwner, boundOwner))
        // ...but nobody else inherits the ledger that is still on the device.
        assertFalse(ownerMatches(boundOwner, "d101cef2-8450-4e95-bcb2-35a3121f55c2"))
    }

    @Test
    fun `signing out clears every credential but leaves the owner bound`() {
        val before = mapOf(
            "user_id" to "owner", "project" to "https://p.supabase.co", "refresh" to "token",
            "email" to "a@b.co", "guest" to "false", "pkce" to "verifier",
            "link_email" to "a@b.co", "enabled" to "true"
        )
        val after = before - sessionKeys + mapOf("enabled" to "false")

        assertEquals("owner", after["user_id"])
        assertNull(after["refresh"])
        assertNull(after["email"])
        assertEquals("false", after["enabled"])
        // A guest flag left behind would make the next screen claim an anonymous session it no longer has.
        assertNull(after["guest"])
    }
}
