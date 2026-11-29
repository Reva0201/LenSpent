package org.umn.lensspent.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** A fast press, an ordered reveal, and a stable end state. */
object Motion {
    const val Stagger = 28
    const val Quick = 80
    const val Standard = 200
    const val Emphasized = 280
    const val Deliberate = 460

    val StandardEasing = CubicBezierEasing(0.27f, 0f, 0.26f, 1f)
    val Decelerate = CubicBezierEasing(0.12f, 0.62f, 0.28f, 1f)
    val Accelerate = CubicBezierEasing(0.52f, 0f, 0.87f, 0.39f)
}

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var enabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) enabled = ValueAnimator.areAnimatorsEnabled()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return enabled
}

fun <T> motionTween(
    durationMillis: Int,
    enabled: Boolean = true,
    easing: Easing = Motion.StandardEasing,
    delayMillis: Int = 0
): TweenSpec<T> = tween(
    durationMillis = if (enabled) durationMillis else 0,
    delayMillis = if (enabled) delayMillis else 0,
    easing = easing
)
