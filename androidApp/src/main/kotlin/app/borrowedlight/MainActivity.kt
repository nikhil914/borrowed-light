package app.borrowedlight

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.borrowedlight.ui.App
import app.borrowedlight.ui.Navigator
import app.borrowedlight.ui.PlatformHooks
import com.google.android.play.core.review.ReviewManagerFactory

class MainActivity : ComponentActivity() {
    private val navigator = Navigator(onExit = { finish() })
    private val updates = PlayUpdates(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        installHooks()
        // Rotation and theme changes recreate the activity; only a fresh launch asks Play.
        updates.start(checkForUpdate = savedInstanceState == null)
        setContent {
            // Back walks the game's own screens first. It asks before ending an unfinished
            // street, and before leaving the app from Home. Registered from Compose so it
            // sits above any handler the UI toolkit adds.
            BackHandler { if (!navigator.systemBack()) finish() }
            App(navigator = navigator)
        }
    }

    override fun onResume() {
        super.onResume()
        updates.resume()
    }

    override fun onDestroy() {
        updates.stop()
        PlatformHooks.share = null
        PlatformHooks.requestReview = null
        super.onDestroy()
    }

    private fun installHooks() {
        PlatformHooks.share = { text ->
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            startActivity(Intent.createChooser(send, null))
        }
        // Play's own rating sheet. Play decides whether it shows; nothing comes back to the app.
        PlatformHooks.requestReview = {
            val manager = ReviewManagerFactory.create(this)
            manager.requestReviewFlow().addOnCompleteListener { task ->
                if (task.isSuccessful && !isFinishing) manager.launchReviewFlow(this, task.result)
            }
        }
    }
}
