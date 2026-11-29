package org.umn.lensspent.ui

import android.os.Build
import androidx.compose.animation.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.umn.lensspent.*
import org.umn.lensspent.data.local.UserPreferences
import org.umn.lensspent.ui.onboarding.OnboardingScreen
import org.umn.lensspent.ui.settings.SettingsScreen
import org.umn.lensspent.ui.theme.Motion
import org.umn.lensspent.ui.theme.motionTween
import org.umn.lensspent.ui.theme.rememberAnimationsEnabled

private const val CaptureIdArg = "captureId"
private const val TransactionIdArg = "transactionId"

object AppRoutes {
    const val Onboarding = "onboarding"
    const val Home = "home"
    const val Camera = "camera"
    const val Analytics = "analytics"
    const val AiInsights = "ai-insights"
    const val Settings = "settings"
    const val AddExpense = "add-expense"
    const val Review = "review/{$CaptureIdArg}"
    const val Transaction = "transaction/{$TransactionIdArg}"
    const val EditExpense = "edit-expense/{$TransactionIdArg}"

    fun review(captureId: Long): String = "review/$captureId"
    fun transaction(transactionId: Long): String = "transaction/$transactionId"
    fun editExpense(transactionId: Long): String = "edit-expense/$transactionId"
}

/** Wait for preferences before deciding whether the welcome screen belongs in this stack. */
internal fun launchRoute(stored: UserPreferences?): String? = when {
    stored == null -> null
    stored.hasCompletedOnboarding -> AppRoutes.Home
    else -> AppRoutes.Onboarding
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun LensSpentNavHost(startDestination: String, username: String, modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val motion = rememberAnimationsEnabled()
    val shareBounds = motion && Build.VERSION.SDK_INT >= 33
    SharedTransitionLayout(modifier) {
        val shared = this
        NavHost(
            nav,
            startDestination,
            enterTransition = {
                if (!motion) EnterTransition.None else when (targetState.destination.route) {
                    AppRoutes.Camera -> scaleIn(motionTween(Motion.Emphasized, easing = Motion.Decelerate),
                        initialScale = 0.82f, transformOrigin = TransformOrigin(0.8f, 0.9f)) +
                        fadeIn(motionTween(Motion.Standard))
                    AppRoutes.Review -> expandVertically(motionTween(Motion.Emphasized, easing = Motion.Decelerate)) +
                        fadeIn(motionTween(Motion.Standard))
                    AppRoutes.Transaction -> scaleIn(motionTween(Motion.Emphasized, easing = Motion.Decelerate),
                        initialScale = 0.96f) + fadeIn(motionTween(Motion.Standard))
                    AppRoutes.AddExpense, AppRoutes.EditExpense ->
                        slideInVertically(motionTween(Motion.Emphasized, easing = Motion.Decelerate)) { it / 7 } +
                            fadeIn(motionTween(Motion.Standard))
                    else -> fadeIn(motionTween(Motion.Standard))
                }
            },
            exitTransition = {
                if (motion) fadeOut(motionTween(Motion.Standard)) else ExitTransition.None
            },
            popEnterTransition = {
                if (motion) fadeIn(motionTween(Motion.Standard)) else EnterTransition.None
            },
            popExitTransition = {
                if (!motion) ExitTransition.None else when (initialState.destination.route) {
                    AppRoutes.Camera -> scaleOut(motionTween(Motion.Standard, easing = Motion.Accelerate),
                        targetScale = 0.92f, transformOrigin = TransformOrigin(0.8f, 0.9f)) +
                        fadeOut(motionTween(Motion.Standard))
                    AppRoutes.AddExpense, AppRoutes.EditExpense ->
                        slideOutVertically(motionTween(Motion.Standard, easing = Motion.Accelerate)) { it / 7 } +
                            fadeOut(motionTween(Motion.Standard))
                    else -> fadeOut(motionTween(Motion.Standard))
                }
            }
        ) {
            composable(AppRoutes.Onboarding) {
                OnboardingScreen(onFinished = {
                    nav.navigate(AppRoutes.Home) { popUpTo(AppRoutes.Onboarding) { inclusive = true } }
                })
            }
            composable(AppRoutes.Home) {
                val visibility = this
                HomeScreen(
                    username = username,
                    onNavigateToCamera = { nav.navigate(AppRoutes.Camera) },
                    onNavigateToAnalytics = { nav.navigate(AppRoutes.Analytics) },
                    onNavigateToAiInsights = { nav.navigate(AppRoutes.AiInsights) },
                    onNavigateToSettings = { nav.navigate(AppRoutes.Settings) },
                    onNavigateToAddExpense = { nav.navigate(AppRoutes.AddExpense) },
                    onOpenTransaction = { nav.navigate(AppRoutes.transaction(it)) },
                    expenseBounds = { id -> shared.expenseBounds(id, visibility, shareBounds) }
                )
            }
            composable(AppRoutes.AddExpense) {
                AddExpenseScreen(onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack(AppRoutes.Home, inclusive = false) })
            }
            composable(AppRoutes.Transaction, listOf(navArgument(TransactionIdArg) { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong(TransactionIdArg) ?: return@composable
                TransactionDetailScreen(
                    transactionId = id,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate(AppRoutes.editExpense(id)) },
                    onNavigateToHome = { nav.popBackStack(AppRoutes.Home, inclusive = false) },
                    heroModifier = shared.expenseBounds(id, this, shareBounds)
                )
            }
            composable(AppRoutes.EditExpense, listOf(navArgument(TransactionIdArg) { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong(TransactionIdArg) ?: return@composable
                AddExpenseScreen(onBack = { nav.popBackStack() }, onSaved = { nav.popBackStack() }, transactionId = id)
            }
            composable(AppRoutes.Camera) {
                CameraScreen(onBack = { nav.popBackStack() },
                    onNavigateToReview = { nav.navigate(AppRoutes.review(it)) })
            }
            composable(AppRoutes.Review, listOf(navArgument(CaptureIdArg) { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong(CaptureIdArg) ?: return@composable
                ExpenseReviewScreen(id, onFinished = { nav.popBackStack(AppRoutes.Home, inclusive = false) })
            }
            composable(AppRoutes.Analytics) {
                val visibility = this
                AnalyticsScreen(
                    onNavigateBack = { nav.popBackStack() },
                    onOpenTransaction = { nav.navigate(AppRoutes.transaction(it)) },
                    expenseBounds = { id -> shared.expenseBounds(id, visibility, shareBounds) }
                )
            }
            composable(AppRoutes.AiInsights) { AiChatScreen(onNavigateBack = { nav.popBackStack() }) }
            composable(AppRoutes.Settings) { SettingsScreen(onNavigateBack = { nav.popBackStack() }) }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.expenseBounds(
    id: Long,
    visibility: AnimatedVisibilityScope,
    enabled: Boolean
): Modifier {
    if (!enabled) return Modifier
    return Modifier.sharedBounds(
        rememberSharedContentState("expense-$id"),
        visibility,
        boundsTransform = { _, _ -> motionTween(Motion.Emphasized, easing = Motion.Decelerate) }
    )
}
