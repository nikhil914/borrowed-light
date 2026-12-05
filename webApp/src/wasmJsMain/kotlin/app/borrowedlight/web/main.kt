package app.borrowedlight.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import app.borrowedlight.ui.App
import app.borrowedlight.ui.screenFromName

private fun screenParam(): String = js("new URLSearchParams(window.location.search).get('screen') || ''")

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val start = screenFromName(screenParam())
    ComposeViewport {
        App(start)
    }
}
