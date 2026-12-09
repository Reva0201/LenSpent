package org.umn.lensspent

import org.umn.lensspent.ui.components.entryFieldColors
import org.umn.lensspent.ui.components.LoadingPanel
import org.umn.lensspent.ui.theme.tabular
import org.umn.lensspent.ui.components.pageBarColors
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.umn.lensspent.data.model.Category
import org.umn.lensspent.ui.components.CategoryTilePicker
import org.umn.lensspent.ui.theme.Motion
import org.umn.lensspent.ui.theme.Sizes
import org.umn.lensspent.ui.theme.Spacing
import org.umn.lensspent.ui.theme.motionTween
import org.umn.lensspent.ui.theme.rememberAnimationsEnabled
private val ReceiptPreviewSamplingSize = 440.dp

/**
 * The confirmation step, and the only place an expense ever enters the ledger.
 *
 * Whatever extraction produced is shown for the user to correct - nothing is written until they press
 * save, which is what keeps a wrong OCR reading from becoming a wrong bank balance. Saving then shows
 * what was written and waits: the sheet leaves for the dashboard only once that has been read.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseReviewScreen(
    captureId: Long,
    onFinished: () -> Unit,
    onOpenExistingExpense: (Long) -> Unit = {},
    viewModel: ExpenseReviewViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val finished by viewModel.finished.collectAsStateWithLifecycle()
    val savedExpense by viewModel.savedExpense.collectAsStateWithLifecycle()

    LaunchedEffect(captureId) { viewModel.start(captureId) }
    LaunchedEffect(finished) {
        if (finished) {
            viewModel.consumeFinished()
            onFinished()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                colors = pageBarColors(),
                title = { Text(text = "Confirm expense", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            // Backing out of an unfinished review is a discard, not a silent exit:
                            // otherwise the capture row and its private photo would linger with no
                            // way to reach them. Once the expense is saved the capture is already
                            // gone, so there is nothing left to clean up and the plain callback is
                            // the correct path.
                            val state = uiState
                            if (state is ExpenseReviewUiState.Editing ||
                                state is ExpenseReviewUiState.Processing
                            ) {
                                viewModel.discard()
                            } else {
                                onFinished()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Discard and go back"
                        )
                    }
                },
                // Edge-to-edge is enabled, so the app bar keeps its status bar inset
                windowInsets = TopAppBarDefaults.windowInsets
            )
        },
        bottomBar = {
            // The actions belong to the editable state only: there is nothing to save while the
            // receipt is still being read, and nothing to discard once it has been.
            val state = uiState
            if (state is ExpenseReviewUiState.Editing) {
                ReviewActionBar(state = state, viewModel = viewModel)
            }
        }
    ) { paddingValues ->
        when (val state = uiState) {
            null, is ExpenseReviewUiState.Processing -> ProcessingPane(
                modifier = Modifier.padding(paddingValues)
            )

            is ExpenseReviewUiState.Unavailable -> UnavailablePane(
                modifier = Modifier.padding(paddingValues),
                onDismiss = onFinished
            )

            is ExpenseReviewUiState.Editing -> EditingPane(
                state = state,
                viewModel = viewModel,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }

    // Read, then gone. The confirmation replaces navigating away rather than following it: the
    // dashboard only appears once this has been dismissed - by its button, by Back, or by a tap
    // outside, all of which acknowledgeSaved() treats as the same answer.
    savedExpense?.let { saved ->
        SaveConfirmationDialog(saved = saved, onDismiss = viewModel::acknowledgeSaved)
    }

    // The duplicate warning. A dialog rather than a banner in the scroll because it must be answered
    // before the sheet can be saved again, and a banner can be scrolled past.
    (uiState as? ExpenseReviewUiState.Editing)?.duplicate?.let { duplicate ->
        PossibleDuplicateDialog(
            duplicate = duplicate,
            onViewExisting = {
                viewModel.dismissDuplicate()
                onOpenExistingExpense(duplicate.id)
            },
            onSaveAnyway = viewModel::saveAnyway,
            onCancel = viewModel::dismissDuplicate
        )
    }
}

/**
 * "Possible duplicate" - the warning shown when a saved-looking match already exists.
 *
 * Names the existing expense in full so the user can recognise it without opening it: the merchant, the
 * amount and the day is exactly enough to tell "the same receipt twice" from "two coffees". The primary
 * action is Cancel, because the common case is a double scan; Save anyway stays available for the real
 * repeat purchase, and nothing here merges or deletes.
 */
@Composable
private fun PossibleDuplicateDialog(
    duplicate: PossibleDuplicate,
    onViewExisting: () -> Unit,
    onSaveAnyway: () -> Unit,
    onCancel: () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(Sizes.icon)
                    )
                    Text(
                        text = "Possible duplicate",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "You already have an expense that looks like this one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = duplicate.merchant,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formatIDR(duplicate.amountRupiah),
                            style = MaterialTheme.typography.titleSmall.tabular,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = dayLabel(duplicate.date),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(onClick = onViewExisting, modifier = Modifier.fillMaxWidth()) {
                    Text("View existing expense")
                }
                Button(
                    onClick = onSaveAnyway,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("Save anyway")
                }
                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel")
                }
            }
        }
    }
}

/**
 * What the sheet says once the expense is in the ledger, before the dashboard appears.
 *
 * A saved expense that instantly becomes a dashboard is indistinguishable from one that never saved,
 * so the values the row was written from are read back to the user first: the merchant and the amount
 * as stored, the category it was filed under, and the day it landed on in [dayLabel]'s wording - the
 * same label the stepper above used, so the two cannot describe one date two different ways.
 *
 * `internal` rather than private so an instrumented test can render it on a real device and read it
 * the way a user would, with the row already written and nothing left to do but acknowledge it.
 */
@Composable
internal fun SaveConfirmationDialog(saved: SavedExpense, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        // The card sizes itself: the platform's default dialog width would leave a narrow column of
        // text in the middle of a wide phone.
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val cardScale = remember { Animatable(0.94f) }
        val contentAlpha = remember { Animatable(0f) }
        val tickProgress = remember { Animatable(0f) }
        val animationsEnabled = rememberAnimationsEnabled()

        LaunchedEffect(Unit) {
            if (!animationsEnabled) {
                cardScale.snapTo(1f)
                contentAlpha.snapTo(1f)
                tickProgress.snapTo(1f)
                return@LaunchedEffect
            }
            // The card grows into place on the standard curve, then the tick draws while the copy
            // fades up. No overshoot: this is a confirmation, and a card that bounces before settling
            // reads as decoration rather than as an answer.
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = motionTween(Motion.Standard, easing = Motion.Decelerate)
            )
            launch { contentAlpha.animateTo(1f, motionTween(Motion.Standard)) }
            tickProgress.animateTo(
                targetValue = 1f,
                animationSpec = motionTween(
                    durationMillis = Motion.Emphasized,
                    easing = Motion.Decelerate
                )
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl)
                .graphicsLayer {
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                SavedCheck(progress = { tickProgress.value })

                Spacer(modifier = Modifier.height(Spacing.sm))

                Column(
                    modifier = Modifier.alpha(contentAlpha.value),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Text(
                        text = "Expense saved",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${saved.merchant} - ${formatIDR(saved.amountRupiah)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = saved.categoryName?.let { "Added to $it spending." }
                            ?: "Saved without a category name.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = dayLabel(saved.date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "It's in your recent transactions now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.sm))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/**
 * The tick, drawn rather than shown.
 *
 * A check mark that appears already finished is a picture of a tick; one that draws itself is the app
 * confirming something. Two layers: a translucent halo that gives the mark weight against the card, and
 * the tick stroked along a measured path so it grows from the first point to the last.
 */
@Composable
private fun SavedCheck(progress: () -> Float) {
    // Read outside the draw scope: a Canvas lambda is not composable, so the role has to be resolved
    // before the drawing starts.
    val tickColor = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = Modifier.size(76.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer)
        )
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(28.dp)) {
                val tick = Path().apply {
                    moveTo(size.width * 0.14f, size.height * 0.54f)
                    lineTo(size.width * 0.41f, size.height * 0.80f)
                    lineTo(size.width * 0.88f, size.height * 0.22f)
                }
                val measure = PathMeasure().apply { setPath(tick, false) }
                val drawn = Path()
                measure.getSegment(
                    startDistance = 0f,
                    stopDistance = measure.length * progress().coerceIn(0f, 1f),
                    destination = drawn,
                    startWithMoveTo = true
                )
                drawPath(
                    path = drawn,
                    // The tick sits on `primary`, so it is drawn in `onPrimary` rather than white: the
                    // two roles are the same in light mode and different in dark, which is exactly why
                    // the role exists.
                    color = tickColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

/**
 * First stage: the brief on-device work that happens before anything is editable.
 *
 * It disappears the moment there is something to edit, so the machinery that read the photo is never
 * the last thing on screen - what the photo became is.
 */
@Composable
private fun ProcessingPane(modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(Spacing.xl), contentAlignment = Alignment.Center) {
        LoadingPanel(
            title = "Reading your receipt",
            supporting = "The receipt is read on this device. Its photo stays in app-private storage."
        )
    }
}

/** Shown when the capture behind a navigation argument no longer exists. */
@Composable
private fun UnavailablePane(modifier: Modifier, onDismiss: () -> Unit) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "This capture is no longer available.",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onDismiss) { Text(text = "Go back") }
        }
    }
}

/**
 * The editable draft.
 *
 * The order is the order it is read in: what was photographed, then the number, then who and which
 * category, then when. The amount is the first field and the biggest, because it is the one value a
 * receipt is opened to check. Save stays disabled until there is a merchant, a positive amount and a
 * category, so the ledger can only ever receive complete rows.
 */
@Composable
private fun EditingPane(
    state: ExpenseReviewUiState.Editing,
    viewModel: ExpenseReviewViewModel,
    modifier: Modifier
) {
    val context = LocalContext.current
    var preview by remember(state.imageUri) { mutableStateOf<ImageBitmap?>(null) }
    var previewLoaded by remember(state.imageUri) { mutableStateOf(false) }
    var showReceipt by remember(state.imageUri) { mutableStateOf(false) }
    val previewTargetPx = with(LocalDensity.current) { ReceiptPreviewSamplingSize.roundToPx() }

    LaunchedEffect(state.imageUri) {
        preview = withContext(Dispatchers.IO) {
            decodeSampledBitmap(context, Uri.parse(state.imageUri), previewTargetPx)
        }
        previewLoaded = true
    }

    val receipt = preview
    if (showReceipt && receipt != null) {
        ReceiptPhotoDialog(receipt, onClose = { showReceipt = false })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl)
    ) {
        CaptureReference(receipt, previewLoaded) { showReceipt = true }

        OutlinedTextField(
            colors = entryFieldColors(),
            value = state.amountText,
            onValueChange = viewModel::onAmountChange,
            label = { Text(text = "Total") },
            prefix = {
                Text(
                    text = "Rp",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            singleLine = true,
            isError = state.amountError,
            supportingText = {
                val amount = state.amountRupiah
                Text(
                    text = when {
                        state.amountError -> "Enter the total printed on the receipt"
                        amount != null && amount > 0L -> "Saves as ${formatIDR(amount)}"
                        else -> "Whole Rupiah, digits only"
                    }
                )
            },
            textStyle = MaterialTheme.typography.headlineSmall.tabular,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            colors = entryFieldColors(),
            value = state.merchant,
            onValueChange = viewModel::onMerchantChange,
            label = { Text(text = "Merchant") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    modifier = Modifier.size(Sizes.iconSmall)
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        )

        CategoryPicker(
            categories = state.categories,
            selectedCategoryId = state.selectedCategoryId,
            onSelect = viewModel::onCategorySelected
        )

        // Offered only once the user has actually changed what OCR read: a checkbox on an untouched
        // draft invites saving a correction that corrects nothing.
        if (state.hasCorrectedSomething) {
            RememberCorrectionRow(
                checked = state.rememberCorrection,
                merchant = state.merchant.trim(),
                onCheckedChange = viewModel::onRememberCorrectionChange
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = "Date",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // The shared stepper, so this screen and analytics step dates identically
            StepperHeader(
                label = dayLabel(state.selectedDate),
                // Same rule as analytics: an expense can be dated in the past, never in the future
                nextEnabled = state.canStepForward,
                onStep = { viewModel.onDayStep(it.toLong()) }
            )
        }

        Spacer(modifier = Modifier.height(Spacing.xl))
    }
}

/**
 * The opt-in to remember a correction.
 *
 * A checkbox rather than a switch because it is one opt-in for this receipt, not a setting with an
 * immediate effect: the correction is written only if the expense saves, and the text says so.
 */
@Composable
private fun RememberCorrectionRow(
    checked: Boolean,
    merchant: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Column(Modifier.weight(1f)) {
            Text(
                text = "Remember for future scans",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (merchant.isNotBlank()) {
                    "Next time a receipt from this shop is scanned, suggest \"$merchant\" and this category."
                } else {
                    "Next time a receipt from this shop is scanned, suggest this category."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Save and Discard, always reachable.
 *
 * The pair used to be two elements at the end of the scrolling panel: a full-width button and a text
 * button under it. On a phone that pushed Discard off screen and left Save under the keyboard. One bar
 * with the destructive-ish choice demoted to text and the primary action on the right keeps both
 * visible and makes the safe choice the obvious one.
 */
@Composable
private fun ReviewActionBar(
    state: ExpenseReviewUiState.Editing,
    viewModel: ExpenseReviewViewModel
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = Spacing.xl, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = viewModel::discard,
                enabled = !state.isSaving
            ) {
                Text(
                    text = "Discard",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = viewModel::save,
                enabled = state.canSave,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(Sizes.iconSmall),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(Sizes.iconSmall)
                    )
                    Spacer(modifier = Modifier.size(Spacing.sm))
                    Text(
                        text = "Save expense",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CaptureReference(preview: ImageBitmap?, loaded: Boolean, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(enabled = preview != null, role = Role.Button, onClick = onOpen)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            if (preview != null) {
                Image(preview, null, Modifier.fillMaxSize().padding(3.dp), contentScale = ContentScale.Fit)
            } else {
                Icon(Icons.AutoMirrored.Filled.ReceiptLong, null)
            }
        }
        Column(Modifier.weight(1f)) {
            Text("Receipt photo", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
            val caption = when {
                preview != null -> "Open to check the original"
                loaded -> "Photo unavailable"
                else -> "Loading photo"
            }
            Text(caption, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        if (preview != null) Icon(Icons.Default.ZoomIn, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun ReceiptPhotoDialog(preview: ImageBitmap, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.82f),
            color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Receipt photo", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close photo") }
                }
                Image(preview, "Captured receipt", Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Fit)
            }
        }
    }
}

/** The taxonomy as the same tile row the manual form uses for the same choice. */
@Composable
private fun CategoryPicker(
    categories: List<Category>,
    selectedCategoryId: Long?,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = "Category",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CategoryTilePicker(
            categories = categories,
            selectedId = selectedCategoryId,
            onSelect = onSelect
        )
    }
}
