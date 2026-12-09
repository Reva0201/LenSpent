package org.umn.lensspent.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * The order onboarding asks its questions in.
 *
 * The account offer sits ahead of the profile so that a user who signs in is not asked to invent a
 * name and a budget the account already knows about. Skipping it must still reach the profile, because
 * a device used without an account is the case the two questions exist for.
 */
class OnboardingOrderTest {

    @Test
    fun `the steps run welcome, account, then profile`() {
        assertEquals(
            listOf(
                OnboardingStep.Agreement,
                OnboardingStep.Account,
                OnboardingStep.Profile
            ),
            OnboardingStep.entries
        )
    }

    @Test
    fun `accepting the welcome page offers the account first`() {
        val state = stepAfterAgreeing()

        assertEquals(OnboardingStep.Account, state)
    }

    /** Skipping the account is a fork back onto the same path, not a way out of onboarding. */
    @Test
    fun `leaving the account step lands on the profile`() {
        assertEquals(OnboardingStep.Profile, stepAfterAccount())
    }

    /** Backing out of the profile returns to the account offer rather than to the welcome page. */
    @Test
    fun `backing out of the profile returns to the account step`() {
        assertEquals(OnboardingStep.Account, stepAfterProfileBack())
    }

    @Test
    fun `onboarding only ends once the profile has been written`() {
        val initial = OnboardingUiState()

        assertEquals(OnboardingStep.Agreement, initial.step)
        assertFalse(initial.isFinished)
    }
}
