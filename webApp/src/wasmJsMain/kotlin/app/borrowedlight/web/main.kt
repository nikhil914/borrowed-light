package app.borrowedlight.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import app.borrowedlight.ui.App
import app.borrowedlight.ui.screenFromName

private fun screenParam(): String = js("new URLSearchParams(window.location.search).get('screen') || ''")
private fun themeParam(): String = js("new URLSearchParams(window.location.search).get('theme') || ''")
private fun hideSplash(): Unit = js("(() => { const s = document.getElementById('splash'); if (s) s.remove(); })()")

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val start = screenFromName(screenParam())
    val theme = themeParam().takeIf { it == "dark" || it == "light" }
    ComposeViewport {
        App(start, forcedTheme = theme)
    }
    hideSplash()
}
