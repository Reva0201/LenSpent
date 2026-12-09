package org.umn.lensspent.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.umn.lensspent.ui.theme.LensSpentTheme

/**
 * Design-time previews for the shared loading panel.
 *
 * In the debug source set rather than next to the component: `compose.ui.tooling` is a
 * `debugImplementation`, so a `@Preview` living in `src/main` compiles in a debug build and breaks the
 * release build outright. Previews are developer furniture and have no business in a shipped artifact.
 */
@Preview(fontScale = 1.3f)
@Composable
private fun LoadingPanelPreview() {
    LensSpentTheme {
        LoadingPanel("Reading the receipt", supporting = "This happens on your phone.")
    }
}
