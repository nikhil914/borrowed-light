package app.borrowedlight.audio

import app.borrowedlight.engine.Board
import app.borrowedlight.game.TapEvent
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/** One sine voice that glides from [startHz] to [endHz]. Times in seconds. */
data class Note(val startHz: Double, val endHz: Double, val delay: Double, val duration: Double, val gain: Double)

/** Plays notes on the platform's audio output. Failures are silent: sound is never essential. */
expect object SoundOut {
    fun play(notes: List<Note>)
}

/**
 * Sound design: the tapped lantern answers at once with a soft wooden knock (so every tap
 * is heard within a frame), then each neighbour sings as the light arrives, rising when it
 * lights and falling when it goes dark. The street gets quieter as it darkens, and
 * resolves when every light is out.
 */
object SoundDesign {
    private val scale = listOf(0, 2, 4, 7, 9, 12, 14, 16, 19, 21).map { 196.0 * 2.0.pow(it / 12.0) }
    const val TRAVEL_SECONDS = 0.16

    /** The knock of a finger on a lantern: immediate, short and quiet. */
    fun press(): List<Note> = listOf(Note(520.0, 340.0, 0.0, 0.07, 0.07))

    fun forTap(board: Board, e: TapEvent): List<Note> {
        val fractionLit = e.after.countOneBits().toDouble() / board.size
        val gain = 0.10 * (0.35 + 0.65 * fractionLit)
        val notes = press().toMutableList()
        var k = 0
        for (j in 0 until board.size) {
            if ((e.toggled shr j) and 1L == 0L) continue
            val t = board.tiles[j]
            val f = scale[(t.row * 3 + t.col * 2) % scale.size]
            val nowLit = (e.after shr j) and 1L == 1L
            val end = if (nowLit) f * 1.12 else f / 1.12
            notes += Note(f, end, TRAVEL_SECONDS + 0.018 * k, 0.32, gain)
            k++
        }
        return notes
    }

    /** A tap that the rules refuse: two low, falling knocks. */
    fun reject(): List<Note> = listOf(
        Note(220.0, 180.0, 0.0, 0.08, 0.08),
        Note(200.0, 160.0, 0.09, 0.1, 0.07),
    )

    /** The street rolls back to its first lights: a quick falling sweep. */
    fun reset(): List<Note> = listOf(Note(660.0, 330.0, 0.0, 0.18, 0.06))

    /** A soft click for buttons that move between screens or open help. */
    fun click(): List<Note> = listOf(Note(880.0, 760.0, 0.0, 0.04, 0.035))

    fun forWin(): List<Note> =
        listOf(392.0, 329.63, 261.63, 196.0, 130.81).mapIndexed { i, f ->
            Note(f, f, TRAVEL_SECONDS + 0.13 * i, 1.6 - 0.1 * i, 0.09)
        }
}

/** Renders notes to mono PCM for platforms without a synthesiser (JVM, Android, iOS). */
object PcmSynth {
    fun render(notes: List<Note>, sampleRate: Int): FloatArray {
        val end = notes.maxOf { it.delay + it.duration } + 0.05
        val out = FloatArray((end * sampleRate).toInt())
        for (n in notes) {
            val start = (n.delay * sampleRate).toInt()
            val len = (n.duration * sampleRate).toInt()
            val ratio = ln(n.endHz / n.startHz)
            var phase = 0.0
            for (s in 0 until len) {
                val t = s.toDouble() / len
                val freq = n.startHz * exp(ratio * t)
                phase += 2 * PI * freq / sampleRate
                val attack = (s / (0.008 * sampleRate)).coerceAtMost(1.0)
                val env = attack * exp(-4.5 * t) * (1 - t)
                val idx = start + s
                if (idx < out.size) out[idx] += (sin(phase) * env * n.gain).toFloat()
            }
        }
        return out
    }

    fun toPcm16(samples: FloatArray): ByteArray {
        val bytes = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val v = (samples[i].coerceIn(-1f, 1f) * 32767).toInt()
            bytes[2 * i] = (v and 0xFF).toByte()
            bytes[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
        }
        return bytes
    }

    fun toShorts(samples: FloatArray): ShortArray =
        ShortArray(samples.size) { (samples[it].coerceIn(-1f, 1f) * 32767).toInt().toShort() }

    /** A complete 16-bit mono WAV file. */
    fun toWav(samples: FloatArray, sampleRate: Int): ByteArray {
        val pcm = toPcm16(samples)
        val out = ByteArray(44 + pcm.size)
        fun str(at: Int, s: String) = s.forEachIndexed { i, c -> out[at + i] = c.code.toByte() }
        fun int32(at: Int, v: Int) { for (i in 0..3) out[at + i] = ((v shr (8 * i)) and 0xFF).toByte() }
        fun int16(at: Int, v: Int) { for (i in 0..1) out[at + i] = ((v shr (8 * i)) and 0xFF).toByte() }
        str(0, "RIFF"); int32(4, 36 + pcm.size); str(8, "WAVE")
        str(12, "fmt "); int32(16, 16); int16(20, 1); int16(22, 1)
        int32(24, sampleRate); int32(28, sampleRate * 2); int16(32, 2); int16(34, 16)
        str(36, "data"); int32(40, pcm.size)
        pcm.copyInto(out, 44)
        return out
    }
}
