package app.borrowedlight

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.borrowedlight.ui.App
import app.borrowedlight.ui.Navigator

class MainActivity : ComponentActivity() {
    private val navigator = Navigator(onExit = { finish() })

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Back walks the game's own screens first. It asks before leaving an unfinished
        // street, and before leaving the app from Home.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!navigator.systemBack()) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
        setContent { App(navigator = navigator) }
    }
}
