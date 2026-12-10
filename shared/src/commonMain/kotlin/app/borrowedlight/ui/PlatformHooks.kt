package app.borrowedlight.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.borrowedlight.game.Progress

/**
 * Services only some platforms have. The Android app fills these in; elsewhere they stay
 * null and the game falls back (copy to clipboard, no review sheet).
 */
object PlatformHooks {
    /** Opens the system share sheet with plain text. */
    var share: ((String) -> Unit)? = null

    /** Shows the store's own rating sheet. The store decides whether it actually appears. */
    var requestReview: (() -> Unit)? = null

    /** Set once a newer version has downloaded from the store and only needs a restart. */
    var updateReady by mutableStateOf(false)

    /** Installs the downloaded version. The store restarts the game. */
    var installUpdate: (() -> Unit)? = null
}

/** Streets solved before the review sheet may be offered. */
private const val REVIEW_AFTER_SOLVES = 8

/**
 * Offers the review sheet once, after a clean win: no hints and at most one tap over the
 * shortest answer, once the player has settled in.
 */
fun shouldAskForReview(progress: Progress, hints: Int, taps: Int, shortest: Int): Boolean =
    PlatformHooks.requestReview != null &&
        !progress.reviewAsked &&
        progress.solved.size >= REVIEW_AFTER_SOLVES &&
        hints == 0 &&
        shortest > 0 &&
        taps <= shortest + 1

fun askForReview(progress: Progress) {
    val ask = PlatformHooks.requestReview ?: return
    progress.reviewAsked = true
    ask()
}
