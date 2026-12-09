package org.umn.lensspent.ui

import org.umn.lensspent.ui.theme.motionTween
import org.umn.lensspent.ui.theme.rememberAnimationsEnabled
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.umn.lensspent.AddExpenseScreen
import org.umn.lensspent.AnalyticsScreen
import org.umn.lensspent.LedgerHistoryScreen
import org.umn.lensspent.CameraScreen
import org.umn.lensspent.ExpenseReviewScreen
import org.umn.lensspent.HomeScreen
import org.umn.lensspent.TransactionDetailScreen
import org.umn.lensspent.data.local.UserPreferences
import org.umn.lensspent.ui.onboarding.OnboardingScreen
import org.umn.lensspent.ui.settings.AccountScreen
import org.umn.lensspent.ui.settings.SettingsScreen
import org.umn.lensspent.ui.theme.Motion

/**
 * The capture a review screen was opened for, as it appears in the route.
 */
private const val CaptureIdArg = "captureId"

/** The expense a detail screen was opened for, as it appears in the route. */
private const val TransactionIdArg = "transactionId"

/** Screen transition timing: the same standard step the tab pill and pager use. */
private const val ScreenFadeInMillis = Motion.Standard
private const val ScreenFadeOutMillis = Motion.Quick

/**
 * Every destination in the app, named once.
 *
 * The routes used to be string literals spread across the graph, which is how a `popBackStack("home")`
 * quietly rots the day someone renames a screen. Naming them here means the compiler has something to
 * check, and the argument-taking routes have exactly one builder for their one shape.
 */
object AppRoutes {
    const val Onboarding = "onboarding"
    const val Home = "home"
    const val Camera = "camera"
    const val Analytics = "analytics"
    const val LedgerHistory = "ledger-history"
    const val Settings = "settings"
    const val Account = "account"
    const val AddExpense = "add-expense"
    const val Review = "review/{$CaptureIdArg}"
    const val Transaction = "transaction/{$TransactionIdArg}"
    const val EditExpense = "edit-expense/{$TransactionIdArg}"

    fun review(captureId: Long): String = "review/$captureId"

    fun transaction(transactionId: Long): String = "transaction/$transactionId"

    fun editExpense(transactionId: Long): String = "edit-expense/$transactionId"
}

/**
 * The screen a launch opens at, or null while the stored answers have not arrived.
 *
 * The null is the whole point of this function. A DataStore read is asynchronous, so until it lands
 * the app is holding what a *fresh install* holds - onboarding not finished, no name - because that is
 * what "nothing stored yet" looks like from here. Deciding against those defaults is how a returning
 * user was walked through the welcome pages again on every cold start, with their name and their theme
 * still on disk. So the question is answered only once there is something to answer it with, and the
 * null means "not yet" rather than "no".
 */
internal fun launchRoute(stored: UserPreferences?): String? = when {
    stored == null -> null
    stored.hasCompletedOnboarding -> AppRoutes.Home
    else -> AppRoutes.Onboarding
}

/**
 * The navigation graph: onboarding and the dashboard at the top, everything else pushed onto it.
 *
 * The root resolves [startDestination] after the profile loads. Onboarding can offer account
 * setup over Home so skipping it leaves a normal dashboard back stack.
 */
@Composable
fun LensSpentNavHost(
    startDestination: String,
    username: String,
    offerAccountSetup: Boolean,
    modifier: Modifier = Modifier
) {
    // The old saved stack could include a destination removed from this graph.
    val navController = key("offline-ledger") { rememberNavController() }
    val displayName = rememberUpdatedState(username)
    val motion = rememberAnimationsEnabled()
    val selectTab: (String) -> Unit = { route ->
        if (route != navController.currentDestination?.route) {
            navController.navigate(route) {
                launchSingleTop = true
                if (route != AppRoutes.Camera) {
                    popUpTo(AppRoutes.Home) { saveState = true }
                    restoreState = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        // A short fade with a few dp of horizontal travel. Long enough that pushing a screen reads as
        // a transition rather than a cut, short enough that the back stack never feels laggy. The
        // distance is deliberately small: this is a ledger, and a slide that travels the full width
        // makes every tap feel like a bigger event than opening one expense.
        enterTransition = {
            val incoming = fadeIn(motionTween(ScreenFadeInMillis, motion, Motion.Decelerate))
            if (targetState.destination.route == AppRoutes.Camera) {
                incoming + scaleIn(motionTween(Motion.Emphasized, motion), initialScale = 0.97f)
            } else incoming + slideInHorizontally(
                    animationSpec = motionTween(ScreenFadeInMillis, motion, Motion.Decelerate),
                    initialOffsetX = { it / 12 }
                )
        },
        exitTransition = {
            fadeOut(animationSpec = motionTween(ScreenFadeOutMillis, motion, Motion.Accelerate))
        },
        popEnterTransition = {
            fadeIn(animationSpec = motionTween(ScreenFadeInMillis, motion, Motion.Decelerate))
        },
        popExitTransition = {
            fadeOut(animationSpec = motionTween(ScreenFadeOutMillis, motion, Motion.Accelerate)) +
                slideOutHorizontally(
                    animationSpec = motionTween(ScreenFadeOutMillis, motion, Motion.Accelerate),
                    targetOffsetX = { it / 12 }
                )
        }
    ) {
        composable(AppRoutes.Onboarding) {
            OnboardingScreen(
                offerAccountSetup = offerAccountSetup,
                // Onboarding is the bottom of the stack, so finishing it replaces that entry instead of
                // stacking the dashboard on a page the user has no way back to. The account offer now
                // lives inside onboarding, ahead of the profile, so there is nothing left to push.
                onFinished = {
                    navController.navigate(AppRoutes.Home) {
                        popUpTo(AppRoutes.Onboarding) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoutes.Home) {
            HomeScreen(
                username = displayName.value,
                onNavigateToHistory = { selectTab(AppRoutes.LedgerHistory) },
                onNavigateToSettings = { navController.navigate(AppRoutes.Settings) },
                onNavigateToAddExpense = { navController.navigate(AppRoutes.AddExpense) },
                onOpenTransaction = { transactionId ->
                    navController.navigate(AppRoutes.transaction(transactionId))
                },
                bottomBar = { LedgerNavigation(AppRoutes.Home, selectTab) }
            )
        }

        composable(AppRoutes.AddExpense) {
            AddExpenseScreen(
                onBack = { navController.popBackStack() },
                // Home rather than a pop, so the row that was just written is on screen instead of the
                // dashboard's position in the stack being whatever happened to be beneath this form.
                onSaved = { navController.popBackStack(route = AppRoutes.Home, inclusive = false) }
            )
        }

        composable(
            route = AppRoutes.Transaction,
            arguments = listOf(navArgument(TransactionIdArg) { type = NavType.LongType })
        ) { entry ->
            val transactionId = entry.arguments?.getLong(TransactionIdArg) ?: return@composable
            TransactionDetailScreen(
                transactionId = transactionId,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(AppRoutes.editExpense(transactionId)) },
                onNavigateToHome = {
                    navController.popBackStack(route = AppRoutes.Home, inclusive = false)
                }
            )
        }

        composable(
            route = AppRoutes.EditExpense,
            arguments = listOf(navArgument(TransactionIdArg) { type = NavType.LongType })
        ) { entry ->
            val transactionId = entry.arguments?.getLong(TransactionIdArg) ?: return@composable
            AddExpenseScreen(
                transactionId = transactionId,
                onBack = { navController.popBackStack() },
                // Back to the detail screen that opened this form, which is observing the row and
                // therefore already showing the corrected values.
                onSaved = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.Camera) {
            CameraScreen(
                onBack = { navController.popBackStack() },
                onNavigateToReview = { captureId -> navController.navigate(AppRoutes.review(captureId)) }
            )
        }

        composable(
            route = AppRoutes.Review,
            arguments = listOf(navArgument(CaptureIdArg) { type = NavType.LongType })
        ) { entry ->
            val captureId = entry.arguments?.getLong(CaptureIdArg) ?: return@composable
            ExpenseReviewScreen(
                captureId = captureId,
                onFinished = {
                    // Land on the dashboard, past the camera, so the saved row is visible.
                    navController.popBackStack(route = AppRoutes.Home, inclusive = false)
                }
            )
        }

        composable(AppRoutes.Analytics) {
            AnalyticsScreen(
                onOpenTransaction = { transactionId ->
                    navController.navigate(AppRoutes.transaction(transactionId))
                },
                bottomBar = { LedgerNavigation(AppRoutes.Analytics, selectTab) }
            )
        }

        composable(AppRoutes.LedgerHistory) {
            LedgerHistoryScreen(
                onOpenTransaction = { transactionId ->
                    navController.navigate(AppRoutes.transaction(transactionId))
                },
                bottomBar = { LedgerNavigation(AppRoutes.LedgerHistory, selectTab) }
            )
        }

        composable(AppRoutes.Settings) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenAccount = { navController.navigate(AppRoutes.Account) }
            )
        }

        composable(AppRoutes.Account) {
            AccountScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun LedgerNavigation(selected: String, onSelect: (String) -> Unit) {
    NavigationBar {
        listOf(
            Triple(AppRoutes.Home, "Home", Icons.Default.Home),
            Triple(AppRoutes.Camera, "Scan", Icons.Default.CameraAlt),
            Triple(AppRoutes.LedgerHistory, "History", Icons.Default.History),
            Triple(AppRoutes.Analytics, "Trends", Icons.Default.BarChart)
        ).forEach { (route, label, icon) ->
            NavigationBarItem(
                selected = route == selected,
                onClick = { onSelect(route) },
                icon = { Icon(icon, null) },
                label = { Text(label) }
            )
        }
    }
}
