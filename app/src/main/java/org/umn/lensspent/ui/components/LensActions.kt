package org.umn.lensspent.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import org.umn.lensspent.ui.theme.*

/** Operable surfaces compress quickly under the finger and keep a generous hit area. */
@Composable
fun LensAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    selected: Boolean? = null,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (pressed) 0.96f else 1f,
        motionTween(Motion.Quick, rememberAnimationsEnabled()),
        label = "control press"
    )
    val scheme = MaterialTheme.colorScheme
    val fill = when {
        !enabled -> scheme.surfaceContainerLow
        pressed -> scheme.surfaceContainerHighest
        primary -> scheme.inverseSurface
        selected == true -> scheme.secondaryContainer
        else -> scheme.surfaceContainer
    }
    val ink = when {
        !enabled -> scheme.onSurfaceVariant
        destructive -> scheme.error
        primary && !pressed -> scheme.inverseOnSurface
        else -> scheme.onSurface
    }
    val haptic = LocalHapticFeedback.current
    val activate = {
        if (primary) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        onClick()
    }
    val interaction = if (selected == null) {
        Modifier.clickable(interactions, null, enabled = enabled, role = Role.Button, onClick = activate)
    } else {
        Modifier.selectable(selected, interactions, null, enabled, Role.Tab, activate)
    }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
        Row(
            modifier.defaultMinSize(minWidth = Sizes.touchTarget, minHeight = Sizes.touchTarget)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .clip(LensShape.capsule).background(fill)
                .then(if (selected == true) Modifier.border(Sizes.stroke, scheme.primary, LensShape.capsule) else Modifier)
                .then(interaction).padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
            content = content
        )
    }
}

/** A text action uses the same physical response as the shutter and other controls. */
@Composable
fun LensButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    destructive: Boolean = false
) = LensAction(onClick, modifier, primary, enabled, destructive = destructive) {
    Text(label, style = LensType.action)
}

/** Icon-only buttons remain labelled for TalkBack. */
@Composable
fun LensIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified
) = LensAction(onClick, modifier, primary, enabled) {
    Icon(icon, label, Modifier.size(Sizes.icon), tint = if (tint == Color.Unspecified)
        androidx.compose.material3.LocalContentColor.current else tint)
}

/** Material's auto-mirrored back arrow is a platform utility affordance. */
@Composable
fun LensBack(onBack: () -> Unit, modifier: Modifier = Modifier) {
    LensAction(onBack, modifier) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, Modifier.size(Sizes.iconSmall))
        Text("Back", style = LensType.action)
    }
}

/** A wrapping control keeps every choice available without sideways scrolling. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LensChoices(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        labels.forEachIndexed { index, label ->
            LensAction({ onSelect(index) }, selected = selected == index) {
                Text(label, style = LensType.action)
            }
        }
    }
}

@Preview
@Composable
private fun ActionsPreview() {
    LensSpentTheme { LensChoices(listOf("Daily", "Weekly", "Yearly", "Categories"), 1, {}) }
}
