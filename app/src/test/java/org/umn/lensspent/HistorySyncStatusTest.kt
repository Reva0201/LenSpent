package org.umn.lensspent

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Which sync word the History badge shows.
 *
 * The precedence is the whole point: several of these facts can be true at once, and the badge is one
 * label. An installation with no account cannot meaningfully be "sync off" - it is not signed in - and a
 * retry that is running right now is not a failure yet.
 */
class HistorySyncStatusTest {

    @Test
    fun `no account is reported as not signed in, never as simply off`() {
        assertEquals(
            HistorySyncStatus.SignInRequired,
            historySyncStatus(hasAccount = false, enabled = false, syncing = false, failed = false)
        )
        // Even mid-retry: without an account there is nothing to retry.
        assertEquals(
            HistorySyncStatus.SignInRequired,
            historySyncStatus(hasAccount = false, enabled = true, syncing = true, failed = true)
        )
    }

    @Test
    fun `an account with sync switched off says so`() {
        assertEquals(
            HistorySyncStatus.Off,
            historySyncStatus(hasAccount = true, enabled = false, syncing = false, failed = false)
        )
    }

    /** A running retry must not read as a failure, or the badge would flicker between the two. */
    @Test
    fun `syncing outranks a previous failure`() {
        assertEquals(
            HistorySyncStatus.Syncing,
            historySyncStatus(hasAccount = true, enabled = true, syncing = true, failed = true)
        )
    }

    @Test
    fun `a settled sync with a past failure says retrying`() {
        assertEquals(
            HistorySyncStatus.Failed,
            historySyncStatus(hasAccount = true, enabled = true, syncing = false, failed = true)
        )
    }

    @Test
    fun `a quiet, healthy sync is up to date`() {
        assertEquals(
            HistorySyncStatus.UpToDate,
            historySyncStatus(hasAccount = true, enabled = true, syncing = false, failed = false)
        )
    }
}
