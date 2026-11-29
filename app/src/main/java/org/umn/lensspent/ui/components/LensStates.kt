package org.umn.lensspent.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import org.umn.lensspent.R
import org.umn.lensspent.ui.theme.*

/** An open or interrupted aperture gives empty and recovery states a concrete next action. */
@Composable
fun LensState(
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    error: Boolean = false,
    content: (@Composable () -> Unit)? = null
) {
    LensPanel(modifier.fillMaxWidth()) {
        Icon(painterResource(if (error) R.drawable.lens_unavailable else R.drawable.lens_empty),
            contentDescription = null, Modifier.size(Sizes.illustration),
            tint = MaterialTheme.colorScheme.outline)
        Text(title, style = LensType.section)
        Text(detail, style = LensType.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content?.invoke()
    }
}

/** A bounded highlight marks loading while TalkBack gets a single readable status. */
@Composable
fun LensLoading(label: String, modifier: Modifier = Modifier) {
    var appeared by remember { mutableStateOf(false) }
    val alpha = animateFloatAsState(if (appeared) 1f else 0.35f,
        motionTween(Motion.Emphasized, rememberAnimationsEnabled()), label = "placeholder")
    val tone = MaterialTheme.colorScheme.surfaceContainerHighest
    LaunchedEffect(Unit) { appeared = true }
    LensPanel(modifier.fillMaxWidth()) {
        Text(label, style = LensType.label)
        Column(Modifier.clearAndSetSemantics { }.graphicsLayer { this.alpha = alpha.value },
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.fillMaxWidth(0.74f).height(Spacing.xxl).clip(LensShape.capsule).background(tone))
            Box(Modifier.fillMaxWidth(0.46f).height(Spacing.lg).clip(LensShape.capsule).background(tone))
        }
    }
}

/** A decision remains in context and its buttons can reflow at large font sizes. */
@Composable
fun LensDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    cancelLabel: String? = "Cancel",
    enabled: Boolean = true,
    destructive: Boolean = false,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = LensShape.field,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = Elevation.raised,
        title = { Text(title, style = LensType.section) },
        text = content,
        confirmButton = { LensButton(confirmLabel, onConfirm, primary = !destructive,
            enabled = enabled, destructive = destructive) },
        dismissButton = cancelLabel?.let { label -> { LensButton(label, onDismiss) } }
    )
}

@Preview
@Composable
private fun StatePreview() {
    LensSpentTheme { LensState("No expenses this week", "Try another week.") }
}
