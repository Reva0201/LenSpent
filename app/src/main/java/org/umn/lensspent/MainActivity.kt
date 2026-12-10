package org.umn.lensspent

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.umn.lensspent.data.local.ThemePreference
import org.umn.lensspent.ui.AppRoutes
import org.umn.lensspent.ui.LensSpentNavHost
import org.umn.lensspent.ui.launchRoute
import org.umn.lensspent.ui.settings.SetNewPasswordScreen
import org.umn.lensspent.ui.theme.LensSpentTheme

/**
 * The root of the app: it reads the stored settings, themes the window with them, and decides whether
 * this launch starts at onboarding or at the dashboard.
 *
 * The whole navigation graph hangs off here, but the decisions do not: they are made once, against the
 * stored values, and handed down to [LensSpentNavHost].
 */
class MainActivity : ComponentActivity() {

    /**
     * True once a recovery link has been handed to the sync layer.
     *
     * The screen for a link is either the password form (a valid exchange) or the account page (the
     * message explaining why it could not be used), so a link the app cannot honour still says so
     * instead of dropping the user on the dashboard with no explanation.
     */
    private val recoveryAttempted = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        receiveAuthRedirect(intent)
        // The platform defaults, for the frames before the first composition: the stored theme has not
        // been read yet, so anything more specific here would be a guess - and a guess is the flash the
        // effect in setContent exists to prevent.
        enableEdgeToEdge()

        val container = (application as LensSpentApplication).container
        val preferences = container.userPreferencesRepository

        setContent {
            // Null until the first read lands. The snapshot flow is collected rather than the individual
            // keys because a key can only answer with its default, and a default is indistinguishable
            // from a stored default - which is exactly the question this screen has to answer.
            val stored by preferences.preferences.collectAsStateWithLifecycle(initialValue = null)

            val darkTheme = themeIsDark(
                preference = stored?.themePreference ?: ThemePreference.Default,
                systemInDarkTheme = isSystemInDarkTheme()
            )

            // Re-applied on every theme change, which is the only way the bar icons can follow a theme
            // the user forced: `enableEdgeToEdge()` above ran before DataStore answered, and a forced
            // Dark on a phone left in light mode is exactly the case its own defaults get wrong. See
            // `systemBarStyle`.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = systemBarStyle(darkTheme),
                    navigationBarStyle = systemBarStyle(darkTheme)
                )
                onDispose { }
            }

            LensSpentTheme(
                darkTheme = darkTheme,
                dynamicColor = false
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // The graph is built once the store has answered, and not a frame earlier: the
                    // answer decides whether this launch is a first run, and a first run is the one
                    // thing an unread store looks exactly like. The surface above is what fills those
                    // few milliseconds, so waiting costs a frame of background rather than a decision.
                    val snapshot = stored
                    val startRoute = launchRoute(snapshot)

                    if (snapshot != null && startRoute != null) {
                        // A recovery link can arrive before the ledger is even drawn, including on a cold
                        // start from the email app. Gating the whole graph on it means the password screen
                        // wins over whatever route this launch would otherwise have opened, and can only
                        // appear once a link has actually been exchanged.
                        val recoveryReady by container.expenseSync.recoveryReady
                            .collectAsStateWithLifecycle()
                        val attempted by recoveryAttempted.collectAsStateWithLifecycle()

                        // A link that could not be exchanged still needs to say so. The explanation lives
                        // on the account page, so a failed recovery opens there rather than the dashboard -
                        // otherwise the user taps the link and sees only Home, with no reason why.
                        val initialRoute = remember(startRoute, attempted) {
                            if (attempted && !recoveryReady) AppRoutes.Account else startRoute
                        }

                        if (recoveryReady) {
                            SetNewPasswordScreen(onDone = { })
                        } else {
                            LensSpentNavHost(
                                startDestination = initialRoute,
                                username = snapshot.username,
                                offerAccountSetup = container.expenseSync.configured
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receiveAuthRedirect(intent)
    }

    private fun receiveAuthRedirect(intent: Intent) {
        val uri = intent.data ?: return
        if (intent.action != Intent.ACTION_VIEW || uri.scheme != BuildConfig.OAUTH_SCHEME) return
        intent.data = null
        val sync = (application as LensSpentApplication).container.expenseSync
        if (uri.path == "/recovery") recoveryAttempted.value = true
        lifecycleScope.launch {
            // The path decides which flow this is. A recovery link must never be treated as a sign-in:
            // it may set a new password, and its screen is only unlocked by a successful exchange.
            when (uri.path) {
                "/recovery" -> sync.finishRecoveryRedirect(uri)
                else -> sync.finishAuthRedirect(uri)
            }
        }
    }
}

/**
 * Turns the stored preference into the boolean the theme wants.
 *
 * The phone's own setting is passed in rather than read here, which keeps this function pure: the one
 * input that does not come from DataStore arrives as an argument, so the mapping can be checked
 * without a device.
 */
internal fun themeIsDark(preference: ThemePreference, systemInDarkTheme: Boolean): Boolean =
    when (preference) {
        ThemePreference.SYSTEM -> systemInDarkTheme
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

/**
 * A transparent system bar whose icons contrast with [darkTheme].
 *
 * `SystemBarStyle.auto` decides icon colour from its `detectDarkMode` argument, and the default for that
 * asks the *resources* - which is the phone's own night mode. That is the wrong question here: once the
 * user picks Light or Dark in Settings, the app draws a theme the phone knows nothing about, so an app
 * forced dark on a phone left in light mode kept black icons over the dark background it had just
 * painted behind them. Answering with the theme actually on screen is the whole of the fix, and it is
 * why the caller has to reapply this whenever the theme changes rather than leave it to `onCreate`.
 *
 * Transparent rather than tinted: the app draws its own background edge to edge, so a scrim would only
 * be a second, slightly different shade of it sitting behind the bars.
 */
private fun systemBarStyle(darkTheme: Boolean): SystemBarStyle =
    SystemBarStyle.auto(
        lightScrim = Color.TRANSPARENT,
        darkScrim = Color.TRANSPARENT,
        detectDarkMode = { darkTheme }
    )
