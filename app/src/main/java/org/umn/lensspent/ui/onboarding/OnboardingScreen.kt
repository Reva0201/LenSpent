package org.umn.lensspent.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.lensspent.AppViewModelProvider
import org.umn.lensspent.R
import org.umn.lensspent.ui.budgetSupportingText
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.theme.*

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val motion = rememberAnimationsEnabled()
    LaunchedEffect(state.isFinished) { if (state.isFinished) onFinished() }
    BackHandler(state.step == OnboardingStep.Profile, onBack = viewModel::onBackToAgreement)
    AnimatedContent(
        state.step,
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        transitionSpec = {
            (scaleIn(motionTween(Motion.Emphasized, motion, Motion.Decelerate), initialScale = 0.97f) +
                fadeIn(motionTween(Motion.Standard, motion))) togetherWith fadeOut(motionTween(Motion.Quick, motion))
        },
        label = "first setup"
    ) { step ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxl)) {
            when (step) {
                OnboardingStep.Agreement -> {
                    Welcome(viewModel::onAgree)
                }
                OnboardingStep.Profile -> Setup(state, viewModel)
            }
        }
    }
}

@Composable
private fun Welcome(onAgree: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    LensHeader("LensSpent")
    Box(Modifier.fillMaxWidth().registrationCorners(scheme.outline)) {
        LensPanel(Modifier.fillMaxWidth().padding(Spacing.xs)) {
            Icon(painterResource(R.drawable.lens_welcome), null,
                Modifier.align(Alignment.CenterHorizontally).size(Sizes.illustration), tint = scheme.primary)
            Text("See what’s left this month", style = LensType.screen)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text("Scan a paper receipt, check the details, then save it to see where your money went.",
            style = LensType.body)
        Text("Receipt reading and storage happen on this phone. AI Insights is optional.",
            color = scheme.onSurfaceVariant, style = LensType.supporting)
    }
    LensButton("Get started", onAgree, primary = true)
}

@Composable
private fun Setup(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    val budgetFocus = remember { FocusRequester() }
    val amount = state.monthlyBudgetIdr
    LensHeader("Set up your month", subtitle = "Add a name or a monthly budget if you’d like.",
        onBack = viewModel::onBackToAgreement)
    LensField(state.username, viewModel::onUsernameChange, "Your name (optional)",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { budgetFocus.requestFocus() }))
    LensPanel(Modifier.fillMaxWidth()) {
        Text("Monthly target", style = LensType.section)
        LensField(state.budgetText, viewModel::onBudgetChange, "Monthly budget (optional)",
            Modifier.focusRequester(budgetFocus), supporting = if (amount == null) budgetSupportingText(state.budgetText, amount) else null,
            error = amount == null, prefix = "Rp", textStyle = LensType.value,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (amount != null) viewModel.startTracking() }))
        if (amount != null && amount > 0L) MoneyReadout(amount, style = LensType.moneyCompact, animate = false)
        else if (amount != null) Text(budgetSupportingText(state.budgetText, amount), style = LensType.supporting)
    }
    LensButton("Start tracking", viewModel::startTracking, primary = true, enabled = amount != null && !state.isFinished)
}
