package org.umn.lensspent.ui

import org.umn.lensspent.ui.theme.motionTween
import org.umn.lensspent.ui.theme.rememberAnimationsEnabled
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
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
import org.umn.lensspent.R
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
                onOpenExistingExpense = { transactionId ->
                    // Pushed on top of the review rather than replacing it, so Back returns to the
                    // still-edited draft: the ViewModel outlives the push because the entry does.
                    navController.navigate(AppRoutes.transaction(transactionId))
                },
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

/**
 * The floating pill at the bottom of the ledger screens.
 *
 * Five destinations with Scan raised in a filled circle at the centre: scanning is what the app is for,
 * and giving it the one filled shape on the bar says so without a second colour or a longer label. The
 * bar floats clear of the page behind it because a full-bleed bar competed with the receipt card's torn
 * edge, which is the one place the design wants a hard horizontal line.
 */
@Composable
private fun LedgerNavigation(selected: String, onSelect: (String) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 10.dp)
            .navigationBarsPadding(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavPillItem(AppRoutes.Home, "Home", Icons.Default.Home, selected, onSelect)
            NavPillItem(AppRoutes.LedgerHistory, "History", Icons.Default.History, selected, onSelect)
            ScanPillItem(selected == AppRoutes.Camera) { onSelect(AppRoutes.Camera) }
            NavPillItem(AppRoutes.Analytics, "Trends", Icons.Default.BarChart, selected, onSelect)
            NavPillItem(AppRoutes.Settings, "Settings", Icons.Default.Settings, selected, onSelect)
        }
    }
}

/**
 * One plain destination: icon over label, tinted when it is the current one.
 *
 * The settings gear now lives here rather than only behind the dashboard's top-right button, because the
 * bar has a slot for it and reaching a whole screen from a 24dp icon in a corner is a smaller target than
 * the rest of the app offers.
 */
@Composable
private fun RowScope.NavPillItem(
    route: String,
    label: String,
    icon: ImageVector,
    selected: String,
    onSelect: (String) -> Unit
) {
    val active = route == selected
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(selected = active, role = Role.Tab, onClick = { onSelect(route) }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The raised centre: a filled circle with the lens mark, and the word under it. */
@Composable
private fun RowScope.ScanPillItem(active: Boolean, onScan: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(selected = active, role = Role.Tab, onClick = onScan),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.lens_mark),
                contentDescription = "Scan a receipt",
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = "Scan",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
