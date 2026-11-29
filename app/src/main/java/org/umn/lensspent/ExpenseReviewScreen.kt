package org.umn.lensspent

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.theme.*

@Composable
fun ExpenseReviewScreen(
    captureId: Long,
    onFinished: () -> Unit,
    viewModel: ExpenseReviewViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val finished by viewModel.finished.collectAsStateWithLifecycle()
    val saved by viewModel.savedExpense.collectAsStateWithLifecycle()
    LaunchedEffect(captureId) { viewModel.start(captureId) }
    LaunchedEffect(finished) {
        if (finished) {
            viewModel.consumeFinished()
            onFinished()
        }
    }

    val discard: () -> Unit = {
        when (val current = state) {
            is ExpenseReviewUiState.Editing -> if (!current.isSaving) viewModel.discard()
            is ExpenseReviewUiState.Processing -> viewModel.discard()
            else -> onFinished()
        }
    }
    BackHandler(enabled = saved == null, onBack = discard)

    Scaffold(
        modifier = Modifier.imePadding(),
        bottomBar = {
            val current = state
            if (current is ExpenseReviewUiState.Editing && saved == null) {
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .navigationBarsPadding().padding(horizontal = Spacing.xl, vertical = Spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    LensButton("Discard", discard, enabled = !current.isSaving)
                    LensButton(if (current.isSaving) "Saving" else "Save expense", viewModel::save,
                        primary = true, enabled = current.canSave && !current.isSaving)
                }
            }
        }
    ) { inset ->
        Column(
            Modifier.fillMaxSize().padding(inset).verticalScroll(rememberScrollState()).padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            LensHeader("Confirm expense", subtitle = "Check the draft against your photo.")
            when (val current = state) {
                null, is ExpenseReviewUiState.Processing -> {
                    LensLoading("Reading the receipt on this device")
                    LensButton("Discard", discard)
                }
                is ExpenseReviewUiState.Unavailable ->
                    LensState("Receipt unavailable", "Return to the dashboard and scan again.", error = true) {
                        LensButton("Go back", onFinished)
                    }
                is ExpenseReviewUiState.Editing -> ReviewDraft(current, viewModel)
            }
        }
    }
    saved?.let { SaveConfirmationDialog(it, viewModel::acknowledgeSaved) }
}

@Composable
private fun ReviewDraft(state: ExpenseReviewUiState.Editing, viewModel: ExpenseReviewViewModel) {
    val context = LocalContext.current
    val target = with(LocalDensity.current) { (Sizes.portrait * 2).roundToPx() }
    val decoded by produceState<Pair<Boolean, ImageBitmap?>>(false to null, state.imageUri, target) {
        value = true to withContext(Dispatchers.IO) { decodeSampledBitmap(context, Uri.parse(state.imageUri), target) }
    }
    val (loaded, bitmap) = decoded
    val enabled = rememberAnimationsEnabled()
    val sweep = remember(state.imageUri) { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(bitmap != null, enabled) {
        if (bitmap != null && enabled && sweep.value < 1f) {
            sweep.animateTo(1f, motionTween(Motion.Deliberate, easing = Motion.Decelerate))
        } else if (!enabled) sweep.snapTo(1f)
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= Sizes.wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                ReviewImage(bitmap, loaded, { if (bitmap == null) -1f else sweep.value }, Modifier.weight(1f))
                Column(Modifier.weight(1f)) { ReviewFields(state, viewModel) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                ReviewImage(bitmap, loaded, { if (bitmap == null) -1f else sweep.value })
                LensReveal(1) { ReviewFields(state, viewModel) }
            }
        }
    }
}

@Composable
private fun ReviewImage(bitmap: ImageBitmap?, loaded: Boolean, sweep: () -> Float, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth().clip(LensShape.panel).background(scheme.surfaceContainer)
            .registrationCorners(scheme.primary, sweep).padding(Spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        if (!loaded) {
            LensLoading("Opening receipt photo", Modifier.heightIn(min = Sizes.portrait))
        } else if (bitmap == null) {
            Text("Receipt preview unavailable", Modifier.padding(Spacing.lg), style = LensType.supporting)
        } else {
            Image(bitmap, "Original receipt image", Modifier.fillMaxWidth().height(Sizes.portrait),
                contentScale = ContentScale.Fit)
        }
    }
}

@Composable
private fun ReviewFields(state: ExpenseReviewUiState.Editing, viewModel: ExpenseReviewViewModel) {
    val focus = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        LensSection("Extracted values")
        LensField(state.amountText, viewModel::onAmountChange, "Total",
            supporting = if (state.amountRupiah == null || state.amountError) "Enter the total printed on the receipt."
                else "Whole Rupiah",
            error = state.amountError, enabled = !state.isSaving,
            prefix = "Rp", textStyle = LensType.moneyCompact,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
        LensField(state.merchant, viewModel::onMerchantChange, "Merchant",
            supporting = if (state.merchant.isBlank()) "Enter the merchant printed on the receipt." else null,
            enabled = !state.isSaving,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next))
        LensSection("Category")
        LensCategoryPicker(state.categories, state.selectedCategoryId, viewModel::onCategorySelected, enabled = !state.isSaving)
        LensSection("Date")
        StepperHeader(dayLabel(state.selectedDate), state.canStepForward && !state.isSaving,
            { if (!state.isSaving) viewModel.onDayStep(it.toLong()) })
    }
}

/** The receipt remains in view until the user has acknowledged exactly what was saved. */
@Composable
internal fun SaveConfirmationDialog(saved: SavedExpense, onDismiss: () -> Unit) {
    LensDialog("Expense saved", onDismiss, "Done", onDismiss, cancelLabel = null) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            LensReveal(0) {
                Icon(LensIcons.Check, null, Modifier.size(Sizes.iconLarge),
                    tint = MaterialTheme.colorScheme.tertiary)
            }
            Text(buildAnnotatedString {
                append(saved.merchant)
                append(" - ")
                withStyle(LensType.value.toSpanStyle()) { append(formatIDR(saved.amountRupiah)) }
            }, style = LensType.body)
            Text(saved.categoryName?.let { "Added to $it spending." } ?: "Saved without a category name.",
                style = LensType.supporting)
            Text(dayLabel(saved.date), style = LensType.axis)
            Text("It's in your recent transactions now.", style = LensType.supporting)
        }
    }
}
