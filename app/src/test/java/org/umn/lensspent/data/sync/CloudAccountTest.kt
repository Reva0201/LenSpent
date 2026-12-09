package org.umn.lensspent.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudAccountTest {
    @Test
    fun pkceUsesTheStandardS256EncodingAndFreshVerifiers() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", pkceChallenge(verifier))
        val generated = newPkceVerifier()
        assertTrue(generated.matches(Regex("[A-Za-z0-9_-]{43}")))
        assertNotEquals(generated, newPkceVerifier())
    }

    @Test
    fun existingLedgerRejectsSessionsForAnotherAccount() {
        assertTrue(ownerMatches(null, "first"))
        assertTrue(ownerMatches("first", "first"))
        assertFalse(ownerMatches("first", "second"))
    }
}
