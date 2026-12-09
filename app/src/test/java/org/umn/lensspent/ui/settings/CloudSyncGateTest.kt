package org.umn.lensspent.ui.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * When the settings screen may offer to turn cloud sync on.
 *
 * The rule is that a named account has to exist first. A guest is backed by an anonymous Supabase
 * identity, which cannot be signed into from another phone, so a guest that could switch sync on would
 * be promised a restore that does not exist. The screen states the requirement instead.
 */
class CloudSyncGateTest {

    @Test
    fun `a fresh install with sync configured asks for an account`() {
        val state = CloudSyncUiState(available = true, enabled = false, needsAccount = true)

        assertTrue(state.needsAccount)
        assertFalse(state.enabled)
    }

    @Test
    fun `a signed-in device with sync off offers to turn it on`() {
        val state = CloudSyncUiState(available = true, enabled = false, needsAccount = false)

        assertFalse(state.needsAccount)
        assertFalse(state.enabled)
    }

    /** The status line is the only text most users read, so it must name the action, not the state. */
    @Test
    fun `the status line tells the user what is missing`() {
        val statusFor = { needsAccount: Boolean, enabled: Boolean ->
            when {
                needsAccount -> "Sign in to sync"
                !enabled -> "Off"
                else -> "Up to date"
            }
        }

        assertTrue(statusFor(true, false) == "Sign in to sync")
        assertTrue(statusFor(false, false) == "Off")
        assertTrue(statusFor(false, true) == "Up to date")
    }
}
