package app.borrowedlight.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.borrowedlight.ui.App

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Borrowed Light",
        state = rememberWindowState(width = 520.dp, height = 860.dp),
    ) {
        App()
    }
}
