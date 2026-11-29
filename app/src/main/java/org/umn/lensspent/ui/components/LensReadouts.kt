package org.umn.lensspent.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.delay
import kotlin.math.roundToLong
import org.umn.lensspent.categoryIcon
import org.umn.lensspent.data.model.Category
import org.umn.lensspent.data.model.Transaction
import org.umn.lensspent.formatCompactIDR
import org.umn.lensspent.formatIDR
import org.umn.lensspent.formatTransactionDate
import org.umn.lensspent.formatTransactionTime
import org.umn.lensspent.ui.theme.*

/** Measures the stable endpoints once so a counter keeps its size even across digit boundaries. */
@Composable
fun MoneyReadout(
    amount: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LensType.money,
    animate: Boolean = true
) {
    val enabled = animate && rememberAnimationsEnabled()
    var visibleAmount by remember { mutableLongStateOf(if (enabled) 0L else amount) }
    var endpoint by remember { mutableLongStateOf(amount) }
    val target = remember(amount) { formatIDR(amount) }
    val measurer = rememberTextMeasurer()
    LaunchedEffect(amount, enabled) {
        val start = visibleAmount
        endpoint = start
        if (enabled && start != amount) {
            Animatable(0f).animateTo(1f, motionTween(Motion.Deliberate, easing = Motion.Decelerate)) {
                visibleAmount = if (value >= 1f) amount
                else (start.toDouble() * (1 - value.toDouble()) + amount.toDouble() * value).roundToLong()
            }
        }
        visibleAmount = amount
    }
    BoxWithConstraints(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = target }) {
        val reserve = remember(endpoint, target) {
            val from = formatIDR(endpoint)
            if (from.length > target.length) from else target
        }
        val resolved = remember(reserve, style, measurer, constraints.maxWidth) {
            val roles = if (style == LensType.money) listOf(style, LensType.moneyShort, LensType.moneyCompact)
            else listOf(style)
            roles.firstOrNull {
                measurer.measure(AnnotatedString(reserve), it, softWrap = false, maxLines = 1).size.width <=
                    constraints.maxWidth
            } ?: roles.last()
        }
        val frame = if (enabled) visibleAmount else amount
        Text(
            formatIDR(frame).replace(".", ".\u200B"),
            style = resolved.copy(textDirection = TextDirection.Ltr)
        )
    }
}

/** Identifies even overridden or low-contrast hues by pairing them with the original glyph. */
@Composable
fun LensCategoryMarker(category: Category, modifier: Modifier = Modifier) {
    val dark = LocalLensDarkTheme.current
    val tint = remember(category, dark) { CategoryPalette.forScheme(category, dark) }
    Box(
        modifier.size(Spacing.xxxl).clip(LensShape.capsule)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(Sizes.stroke, tint, LensShape.capsule),
        contentAlignment = Alignment.Center
    ) {
        Icon(categoryIcon(category.iconKey), contentDescription = null, Modifier.size(Sizes.iconSmall),
            tint = MaterialTheme.colorScheme.onSurface)
    }
}

/** Each entry reads as a feed item, with its category and full amount in the same tap target. */
@Composable
fun LensExpenseRow(transaction: Transaction, onClick: () -> Unit, modifier: Modifier = Modifier) {
    LensAction(onClick, modifier.fillMaxWidth()) {
        LensCategoryMarker(transaction.category)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(transaction.merchant, style = LensType.row)
            Text(transaction.category.name, style = LensType.supporting,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatTransactionDate(transaction.occurredAt) + " · " + formatTransactionTime(transaction.occurredAt),
                style = LensType.axis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatIDR(transaction.amount).replace(".", ".\u200B"), style = LensType.value)
        }
    }
}

/** Compares the used share to a visible threshold with a thin registration cursor. */
@Composable
fun LensBudgetMeter(fraction: Float, description: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val progress = animateFloatAsState(fraction.coerceIn(0f, 1f),
        motionTween(Motion.Emphasized, rememberAnimationsEnabled(), Motion.Decelerate), label = "budget meter")
    Canvas(
        modifier.fillMaxWidth().height(Sizes.meter).clearAndSetSemantics {
            contentDescription = description
        }
    ) {
        val baseline = size.height / 2f
        val end = size.width - Sizes.stroke.toPx()
        val marker = (end * progress.value).coerceAtLeast(Sizes.stroke.toPx())
        drawLine(scheme.outline, Offset(0f, baseline), Offset(end, baseline), Sizes.stroke.toPx())
        drawLine(scheme.onSurface, Offset(0f, baseline), Offset(marker, baseline), Spacing.xs.toPx(),
            cap = StrokeCap.Round)
        drawLine(scheme.primary, Offset(marker, 0f), Offset(marker, size.height), Sizes.stroke.toPx())
        drawLine(scheme.onSurface, Offset(end, baseline / 2), Offset(end, baseline * 1.5f), Sizes.stroke.toPx())
    }
}

/** A contact-sheet baseline anchors the selected stem and keeps exact values in real text. */
@Composable
fun LensPlot(
    points: List<Long>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    initialSelection: Int = 0
) {
    if (points.isEmpty() || labels.size != points.size) return
    val scheme = MaterialTheme.colorScheme
    var selected by remember(points, labels, initialSelection) {
        mutableIntStateOf(initialSelection.coerceIn(points.indices))
    }
    val maximum = remember(points) { points.maxOrNull()?.coerceAtLeast(1L) ?: 1L }
    val enabled = rememberAnimationsEnabled()
    val reveal = remember(points, enabled) { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(reveal) {
        if (enabled) reveal.animateTo(1f, motionTween(Motion.Deliberate, easing = Motion.Decelerate))
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(labels[selected], style = LensType.label)
        MoneyReadout(points[selected], style = LensType.moneyCompact)
        Text(formatCompactIDR(maximum.toFloat()), color = scheme.onSurfaceVariant, style = LensType.axis)
        Canvas(
            Modifier.fillMaxWidth().height(Sizes.chart)
                .pointerInput(points.size) {
                    detectTapGestures { point ->
                        selected = (point.x / size.width * points.size).toInt().coerceIn(points.indices)
                    }
                }.clearAndSetSemantics { }
        ) {
            val stroke = Sizes.stroke.toPx()
            val radius = Spacing.xs.toPx()
            val baseline = size.height - radius
            val step = size.width / points.size
            drawLine(scheme.outline, Offset(0f, baseline), Offset(size.width, baseline), stroke)
            points.forEachIndexed { index, value ->
                val x = step * (index + 0.5f)
                val delay = index.coerceAtMost(6) * Motion.Stagger.toFloat() / Motion.Deliberate
                val progress = ((reveal.value - delay) / (1f - delay)).coerceIn(0f, 1f)
                val top = baseline - ((baseline - radius) * (value.toDouble() / maximum) * progress).toFloat()
                val active = index == selected
                val color = if (active) scheme.primary else scheme.onSurfaceVariant
                drawLine(color, Offset(x, baseline), Offset(x, top), stroke, cap = StrokeCap.Round)
                drawCircle(color, if (active) radius else stroke, Offset(x, top))
            }
        }
        Text(formatIDR(0), color = scheme.onSurfaceVariant, style = LensType.axis)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(labels.first(), style = LensType.axis)
            if (labels.size > 2) Text(labels[labels.size / 2], style = LensType.axis)
            if (labels.size > 1) Text(labels.last(), style = LensType.axis)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            LensButton("Previous point", { selected-- }, Modifier.weight(1f), enabled = selected > 0)
            LensButton("Next point", { selected++ }, Modifier.weight(1f), enabled = selected < points.lastIndex)
        }
    }
}

/** Staggers a first appearance without applying layout-changing motion. */
@Composable
fun LensReveal(step: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val enabled = rememberAnimationsEnabled()
    val reveal = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(enabled) {
        if (enabled && reveal.value < 1f) {
            delay(Motion.Stagger.toLong() * step)
            reveal.animateTo(1f, motionTween(Motion.Emphasized, easing = Motion.Decelerate))
        } else reveal.snapTo(1f)
    }
    Box(modifier.then(Modifier.graphicsLayer {
        alpha = reveal.value
        translationY = (1f - reveal.value) * Spacing.sm.toPx()
    })) { content() }
}

@Preview
@Composable
private fun ReadoutPreview() {
    LensSpentTheme(darkTheme = true) {
        LensPanel { MoneyReadout(1_245_000L, animate = false); LensBudgetMeter(0.62f, "62 percent used") }
    }
}
