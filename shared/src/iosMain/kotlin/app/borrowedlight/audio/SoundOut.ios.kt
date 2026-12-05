package app.borrowedlight.audio

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.Foundation.NSData
import platform.Foundation.create

actual object SoundOut {
    private const val RATE = 22050
    private val playing = mutableListOf<AVAudioPlayer>()
    private var sessionReady = false

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    actual fun play(notes: List<Note>) {
        if (notes.isEmpty()) return
        try {
            if (!sessionReady) {
                AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, null)
                sessionReady = true
            }
            val wav = PcmSynth.toWav(PcmSynth.render(notes, RATE), RATE)
            val data = wav.usePinned { NSData.create(bytes = it.addressOf(0), length = wav.size.toULong()) }
            val player = AVAudioPlayer(data = data, error = null)
            playing.removeAll { !it.playing }
            playing += player
            player.prepareToPlay()
            player.play()
        } catch (_: Exception) {
            // Sound is never essential.
        }
    }
}
