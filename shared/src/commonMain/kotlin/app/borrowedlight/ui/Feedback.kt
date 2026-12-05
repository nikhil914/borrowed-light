package app.borrowedlight.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import app.borrowedlight.audio.Note
import app.borrowedlight.audio.SoundDesign
import app.borrowedlight.audio.SoundOut
import app.borrowedlight.engine.Board
import app.borrowedlight.game.Progress
import app.borrowedlight.game.TapEvent

/**
 * One place for the sound and haptic answer to every input, so each one gets the same
 * response on every screen. Visual feedback lives with the thing that was touched.
 * Haptics are silently ignored where the platform has none (web, desktop).
 */
class Feedback(private val progress: Progress, private val haptics: HapticFeedback) {
    private fun sound(notes: List<Note>) {
        if (progress.sound) SoundOut.play(notes)
    }

    private fun buzz(type: HapticFeedbackType) {
        if (progress.haptics) runCatching { haptics.performHapticFeedback(type) }
    }

    fun tap(board: Board, e: TapEvent) {
        buzz(HapticFeedbackType.ContextClick)
        sound(SoundDesign.forTap(board, e))
    }

    fun undo(board: Board, e: TapEvent) {
        buzz(HapticFeedbackType.SegmentTick)
        sound(SoundDesign.forTap(board, e))
    }

    fun reset() {
        buzz(HapticFeedbackType.GestureEnd)
        sound(SoundDesign.reset())
    }

    fun reject() {
        buzz(HapticFeedbackType.Reject)
        sound(SoundDesign.reject())
    }

    fun win() {
        buzz(HapticFeedbackType.Confirm)
        sound(SoundDesign.forWin())
    }

    fun toggle(on: Boolean) {
        buzz(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        sound(SoundDesign.click())
    }

    fun click() {
        buzz(HapticFeedbackType.VirtualKey)
        sound(SoundDesign.click())
    }
}

@Composable
fun rememberFeedback(progress: Progress): Feedback {
    val haptics = LocalHapticFeedback.current
    return remember(progress, haptics) { Feedback(progress, haptics) }
}
