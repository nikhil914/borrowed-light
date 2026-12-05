package app.borrowedlight.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

actual object SoundOut {
    private const val RATE = 22050

    actual fun play(notes: List<Note>) {
        if (notes.isEmpty()) return
        Thread {
            runCatching {
                val pcm = PcmSynth.toShorts(PcmSynth.render(notes, RATE))
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(pcm.size * 1000L / RATE + 50)
                track.release()
            }
        }.start()
    }
}
