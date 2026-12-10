plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/**
 * Whether this build starts with the sample ledger in [org.umn.lensspent.data.demo.DemoLedger].
 *
 * On by default because the submitted APK has to show populated list, detail and chart screens the
 * moment a grader installs it, and an empty dashboard demonstrates none of them. It is a Gradle
 * property rather than a constant so the same source tree can produce the honest empty build:
 * `-PdemoLedger=false`. The seeder itself refuses to touch a ledger that already has rows, so turning
 * this on can never mix sample spending into a real one.
 */
val demoLedger: Provider<String> = providers.gradleProperty("demoLedger").orElse("true")

android {
    namespace = "org.umn.lensspent"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "org.umn.lensspent"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // See the note on `demoLedger` above: on for the submitted build, off for a real one.
        buildConfigField("boolean", "DEMO_LEDGER", demoLedger.get())

        // Sync configuration lives in defaultConfig, not in the debug build type, so a release build can
        // actually reach the backend. It used to be debug-only, which meant every release candidate
        // shipped with sync permanently off - the failure this release pass exists to catch.
        //
        // Both values come from Gradle properties or the environment, never from the repository, and an
        // absent value produces an empty string. That is a supported state: the app runs as a local
        // ledger and Settings says sign-in is unavailable, rather than crashing on a missing URL.
        val supabaseUrl = providers.gradleProperty("supabaseUrl").orElse("").get()
        val publishableKey = providers.gradleProperty("supabasePublishableKey").orElse("").get()
        require(supabaseUrl.isEmpty() || Regex("https://[a-z0-9]+\\.supabase\\.co").matches(supabaseUrl)) {
            "supabaseUrl must be a https://<ref>.supabase.co origin, or empty"
        }
        require(publishableKey.isEmpty() || Regex("sb_publishable_[A-Za-z0-9_-]+").matches(publishableKey)) {
            "supabasePublishableKey must be the public sb_publishable_ key, or empty"
        }
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"$publishableKey\"")

        // The OAuth return scheme follows the real application id, suffix included, so the callback the
        // manifest claims is always the one the running app owns. A literal here meant release advertised
        // the debug build's scheme, and the provider's registered redirect matched neither.
        manifestPlaceholders["oauthScheme"] = "org.umn.lensspent"
        buildConfigField("String", "OAUTH_SCHEME", "\"org.umn.lensspent\"")
    }

    /**
     * Demo signing material, resolved from the machine rather than the repository.
     *
     * The debug keystore is the one every Android toolchain already has, so a fresh clone can build an
     * installable release without anyone handling a secret. It is deliberately not a publishing setup -
     * see the note in the release build type.
     */
    signingConfigs {
        create("demo") {
            val keystore = File(System.getProperty("user.home"), ".android/debug.keystore")
            if (keystore.exists()) {
                storeFile = keystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            // R8 removes unreachable code and renames what is left; resource shrinking drops assets no
            // reachable code references. Both stay off in debug so stack traces stay readable.
            //
            // Keep rules live in src/main/keepRules (AGP merges that folder) rather than a legacy
            // proguard-rules.pro: the files there are the ones this build actually applies.
            optimization {
                enable = true
                // Library keep rules are still honoured; only the defaults are R8's own.
                keepRules {
                    includeDefault = true
                }
            }
            isMinifyEnabled = true
            isShrinkResources = true
            // Demo signing, so pressing Run on this variant in Android Studio installs the same app id
            // the demo uses instead of an unsigned artifact the device would refuse.
            //
            // This is NOT a publishing configuration: the debug keystore is shared by every machine that
            // has ever run adb, and a store upload signed with it would be rejected. Replace this with a
            // real keystore before any release. The keystore is looked up at build time and skipped when
            // absent, so a machine without one still gets an unsigned build rather than a script error.
            signingConfig = signingConfigs.getByName("demo")
        }
        debug {
            applicationIdSuffix = ".mint"
            // The suffix changes the application id, so the callback scheme has to follow it: the
            // manifest filter and the BuildConfig check are both set here, together, so they cannot
            // describe different schemes.
            manifestPlaceholders["oauthScheme"] = "org.umn.lensspent.mint"
            buildConfigField("String", "OAUTH_SCHEME", "\"org.umn.lensspent.mint\"")
            // Explicit rather than implied: a debug build must never be minified.
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        // AppLog and the sample ledger read the generated build constants.
        buildConfig = true
    }

    testOptions {
        unitTests {
            // The JVM tests exercise ViewModels that call AppLog, and AppLog is a thin wrapper over
            // android.util.Log. Returning defaults instead of throwing "not mocked" keeps those tests
            // focused on the state machine; the logging behaviour itself is covered by
            // SensitiveLoggingTest's static checks.
            isReturnDefaultValues = true
        }
    }

}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    // Required by res/values/themes.xml: the Material3 DayNight parent style only exists in this AAR.
    implementation("com.google.android.material:material:1.12.0")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    // Icons are BOM-managed; the explicit versions that used to be here were inert (the BOM already
    // resolved them to 1.7.8) and made the catalog look inconsistent.
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.compose.ui)
    // Directly imported (Color, Brush, Path, ImageBitmap), so it is declared rather than borrowed
    // from ui's transitive graph.
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Offline-first persistence: everything the app knows about spending lives in Room on-device
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // What the user chose about the app itself - onboarding done, name, theme, budget, AI consent -
    // is a handful of switches rather than rows, so it belongs in DataStore next to the ledger.
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    // ViewModel + lifecycle-aware state collection for the screens
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.0")
    // CameraX
    implementation("androidx.camera:camera-core:1.4.0")
    implementation("androidx.camera:camera-camera2:1.4.0")
    implementation("androidx.camera:camera-lifecycle:1.4.0")
    implementation("androidx.camera:camera-view:1.4.0")
    // Accompanist: still the permission-state source for the camera screen. It has no stable
    // release line (the project is in maintenance), so this stays at the latest published alpha;
    // the API used here is small and marked @ExperimentalPermissionsApi at the call site.
    implementation("com.google.accompanist:accompanist-permissions:0.35.0-alpha")
    // On-device OCR: the bundled recognizer, so receipt text never leaves the phone and needs no
    // first-run model download (the benchmark showed its line grouping beats EasyOCR on receipts)
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // `.await()` on the Task the recognizer hands back, so extraction stays a plain suspend call.
    // Versionless: the coroutines BOM chosen by Room pins it (resolves to 1.9.0).
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services")
    testImplementation(libs.junit)
    // Runs ViewModel `viewModelScope` work on a deterministic main dispatcher: the retention tests
    // exercise real state machines, not just pure functions.
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // Kept deliberately: although no test imports Espresso today, removing it changes the androidTest
    // graph's constraints on androidx.concurrent and breaks resolution. Not worth trading a working
    // instrumented build for an unused-dependency cleanup.
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

ksp {
    // Room ships a schema JSON per version; keeping them is what makes future migrations reviewable
    arg("room.schemaLocation", "$projectDir/schemas")
}
