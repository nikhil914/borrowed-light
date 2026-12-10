package app.borrowedlight

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import app.borrowedlight.ui.PlatformHooks
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

/** Play priority (0-5, set per release) at which the update blocks play until installed. */
private const val IMMEDIATE_PRIORITY = 4

/**
 * Google Play in-app updates. A normal release is offered once per version as a background
 * download, and the game shows a restart bar when it is ready. A release uploaded with high
 * priority asks for the full-screen update instead. Play does the downloading and installing;
 * the game only asks.
 */
class PlayUpdates(private val activity: ComponentActivity) {
    // Created on first use: the activity has no context yet while it is being constructed.
    private val manager by lazy { AppUpdateManagerFactory.create(activity) }
    private val prefs by lazy { activity.getSharedPreferences("updates", Context.MODE_PRIVATE) }
    private val launcher: ActivityResultLauncher<IntentSenderRequest> =
        activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}

    private val listener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) PlatformHooks.updateReady = true
    }

    fun start(checkForUpdate: Boolean) {
        manager.registerListener(listener)
        PlatformHooks.installUpdate = { manager.completeUpdate() }
        if (checkForUpdate) manager.appUpdateInfo.addOnSuccessListener(::offer)
    }

    /** Picks up a download that finished, or a blocking update left part way, while away. */
    fun resume() {
        manager.appUpdateInfo.addOnSuccessListener { info ->
            when {
                info.installStatus() == InstallStatus.DOWNLOADED -> PlatformHooks.updateReady = true
                // A background download also reports in progress; only reopen the blocking kind.
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
                    blocking(info) -> launch(info, AppUpdateType.IMMEDIATE)
            }
        }
    }

    fun stop() {
        manager.unregisterListener(listener)
        PlatformHooks.installUpdate = null
    }

    private fun offer(info: AppUpdateInfo) {
        if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) return
        val version = info.availableVersionCode()
        when {
            blocking(info) -> launch(info, AppUpdateType.IMMEDIATE)
            // Asking at every launch would nag; a player who says no is asked again at the next version.
            prefs.getInt(KEY_OFFERED, 0) < version && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> {
                prefs.edit().putInt(KEY_OFFERED, version).apply()
                launch(info, AppUpdateType.FLEXIBLE)
            }
        }
    }

    private fun blocking(info: AppUpdateInfo) =
        info.updatePriority() >= IMMEDIATE_PRIORITY && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)

    private fun launch(info: AppUpdateInfo, type: Int) {
        if (activity.isFinishing) return
        manager.startUpdateFlowForResult(info, launcher, AppUpdateOptions.newBuilder(type).build())
    }

    private companion object {
        const val KEY_OFFERED = "offered_version"
    }
}
