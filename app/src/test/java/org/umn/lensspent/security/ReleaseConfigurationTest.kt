package org.umn.lensspent.security

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Release hardening, asserted against the module's build script.
 *
 * This is a static test because the properties live in Gradle, not in the APK's behaviour: shrinking
 * and R8 are build-time facts. The assertions are deliberately narrow - they check what can silently
 * regress (someone turning optimization off, or deleting the keep rules) and nothing they cannot
 * prove.
 */
class ReleaseConfigurationTest {

    private val buildScript: String = File("build.gradle.kts").readText()

    @Test
    fun `release builds enable code and resource shrinking`() {
        val releaseBlock = releaseBlock()

        assertTrue("optimization must stay on for release", releaseBlock.contains("enable = true"))
        assertTrue(releaseBlock.contains("isMinifyEnabled = true"))
        assertTrue(releaseBlock.contains("isShrinkResources = true"))
    }

    @Test
    fun `debug builds are never minified`() {
        val debugBlock = debugBlock()

        assertTrue(debugBlock.contains("isMinifyEnabled = false"))
        assertTrue(debugBlock.contains("isShrinkResources = false"))
    }

    /**
     * The manifest must declare the network permission rather than remove it.
     *
     * This test used to assert the opposite - that INTERNET was `tools:node="remove"` - because the app
     * began life as an offline-only ledger. Cloud sync then arrived, the permission was added back by
     * the *debug* manifest alone, and this assertion kept passing while every release artifact shipped
     * with no network at all. It now checks the shipped truth instead of the original intent.
     */
    @Test
    fun `the main manifest declares internet access for sync`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val permissionLine: String = manifest.lineSequence()
            .firstOrNull { it.contains("android.permission.INTERNET") }
            ?: ""

        assertTrue(
            "INTERNET must be declared in src/main, not only in a build-type manifest",
            permissionLine.isNotBlank()
        )
        // The declaration itself must not be a removal. The comment above it is allowed to mention the
        // old `tools:node="remove"` form; the permission line is not.
        assertFalse(
            "INTERNET must be granted, not removed: $permissionLine",
            permissionLine.contains("tools:node=\"remove\"")
        )
        assertEquals(
            "INTERNET must be granted plainly, with no node override",
            "<uses-permission android:name=\"android.permission.INTERNET\" />",
            permissionLine.trim()
        )
    }

    @Test
    fun `the oauth callback and sync service are in the main manifest`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()

        assertTrue("the callback intent filter ships in release too", manifest.contains("auth\"") ||
            manifest.contains("android:host=\"auth\""))
        assertTrue("the callback scheme comes from the build, not a literal",
            manifest.contains("\${oauthScheme}"))
        assertTrue(
            "the sync service must be declared once, in main",
            manifest.contains("ExpenseSyncJob")
        )
        // Recovery returns on its own path, so it needs its own filter; sharing the sign-in filter
        // would let a reset link be treated as an ordinary sign-in.
        assertTrue(
            "password recovery must have its own callback path",
            manifest.contains("android:path=\"/recovery\"")
        )
    }

    /**
     * The debug manifest must not be the only place the app becomes usable.
     *
     * Its whole past failure was that INTERNET, the service and the intent filter lived there alone.
     */
    @Test
    fun `the debug manifest declares no capability the release lacks`() {
        val debug = File("src/debug/AndroidManifest.xml").readText()

        assertFalse("no permission belongs only in debug", debug.contains("uses-permission"))
        assertFalse("no activity belongs only in debug", debug.contains("<activity"))
        assertFalse("no service belongs only in debug", debug.contains("<service"))
    }

    @Test
    fun `no signing material is configured`() {
        assertFalse(
            "signing must not be configured from checked-in files",
            buildScript.contains("storeFile") || buildScript.contains("storePassword")
        )
        assertFalse(buildScript.contains("keyPassword"))
    }

    @Test
    fun `the keep-rule file exists and is not the empty template`() {
        val rules = File("src/main/keepRules/rules.keep")
        assertTrue("keep rules live in src/main/keepRules", rules.isFile)
        val text = rules.readText()
        assertFalse("the R8 rules must not be the sample placeholder", text.contains("fqcn.of.javascript"))
        assertTrue(text.contains("Room"))
    }

    /** Keep the generated and reflection-sensitive runtime entry points. */
    @Test
    fun `reflection-sensitive entry points are kept`() {
        val text = File("src/main/keepRules/rules.keep").readText()

        listOf(
            "androidx.room",
            "com.google.mlkit",
            "Compose"
        ).forEach { subject ->
            assertTrue("the keep rules must mention $subject:\n$text", text.contains(subject))
        }
    }

    private fun releaseBlock(): String = blockAfter("release {")

    private fun debugBlock(): String = blockAfter("debug {")

    /** Takes the text between the first `marker` and the matching brace, tolerating nested blocks. */
    private fun blockAfter(marker: String): String {
        val start = buildScript.indexOf(marker)
        assertTrue("the build script must contain '$marker'", start >= 0)
        var depth = 0
        val builder = StringBuilder()
        for (index in start until buildScript.length) {
            val char = buildScript[index]
            when (char) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        builder.append(char)
                        return builder.toString()
                    }
                }
            }
            builder.append(char)
        }
        return builder.toString()
    }
}
