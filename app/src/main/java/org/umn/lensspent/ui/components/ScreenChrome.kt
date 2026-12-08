package org.umn.lensspent.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import org.umn.lensspent.ui.theme.*

/** App bars sit directly on the page so a secondary screen has one continuous reading surface. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun pageBarColors(): TopAppBarColors {
    val colors = MaterialTheme.colorScheme
    return TopAppBarDefaults.topAppBarColors(
        containerColor = colors.background,
        scrolledContainerColor = colors.surface,
        titleContentColor = colors.onBackground,
        navigationIconContentColor = colors.primary
    )
}

/** A light fill distinguishes editable values from explanatory text in both themes. */
@Composable
internal fun entryFieldColors(): TextFieldColors {
    val colors = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        errorContainerColor = colors.surface,
        disabledContainerColor = colors.surfaceContainerLow,
        unfocusedBorderColor = colors.outline,
        focusedBorderColor = colors.primary
    )
}

/** A brief, stationary placeholder gives data loading a readable shape. */
@Composable
internal fun LoadingPanel(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null
) {
    val enabled = rememberAnimationsEnabled()
    var visible by remember { mutableStateOf(!enabled) }
    val alpha = animateFloatAsState(if (visible) 1f else 0.45f,
        motionTween(Motion.Standard, enabled), label = "load panel")
    val scheme = MaterialTheme.colorScheme
    LaunchedEffect(Unit) { visible = true }
    LensCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant)
            Column(Modifier.clearAndSetSemantics { }.graphicsLayer { this.alpha = alpha.value },
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Box(Modifier.fillMaxWidth(0.68f).height(Spacing.lg).clip(MaterialTheme.shapes.extraSmall)
                    .background(scheme.surfaceContainerHighest))
                Box(Modifier.fillMaxWidth(0.44f).height(Spacing.md).clip(MaterialTheme.shapes.extraSmall)
                    .background(scheme.surfaceContainerHigh))
            }
        }
    }
}

@Preview(fontScale = 1.3f)
@Composable
private fun LoadingPanelPreview() {
    LensSpentTheme { LoadingPanel("Reading the receipt", supporting = "This happens on your phone.") }
}
