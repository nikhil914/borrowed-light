package app.borrowedlight.audio

import java.util.concurrent.Executors
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem

actual object SoundOut {
    private const val RATE = 44100
    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "borrowed-light-audio").apply { isDaemon = true } }

    actual fun play(notes: List<Note>) {
        if (notes.isEmpty()) return
        pool.execute {
            try {
                val bytes = PcmSynth.toPcm16(PcmSynth.render(notes, RATE))
                val format = AudioFormat(RATE.toFloat(), 16, 1, true, false)
                val line = AudioSystem.getSourceDataLine(format)
                line.open(format)
                line.start()
                line.write(bytes, 0, bytes.size)
                line.drain()
                line.close()
            } catch (_: Exception) {
                // No audio device: stay silent.
            }
        }
    }
}
