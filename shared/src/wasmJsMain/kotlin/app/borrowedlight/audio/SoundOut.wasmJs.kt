package app.borrowedlight.audio

@Suppress("UNUSED_PARAMETER")
private fun playTone(startHz: Double, endHz: Double, delay: Double, duration: Double, gain: Double): Unit = js(
    """(() => {
        const w = globalThis;
        if (!w.__borrowedLightAudio) {
            const C = w.AudioContext || w.webkitAudioContext;
            if (!C) return;
            w.__borrowedLightAudio = new C();
        }
        const ctx = w.__borrowedLightAudio;
        if (ctx.state === 'suspended') ctx.resume();
        const t0 = ctx.currentTime + delay;
        const o = ctx.createOscillator();
        const g = ctx.createGain();
        o.type = 'sine';
        o.frequency.setValueAtTime(startHz, t0);
        o.frequency.exponentialRampToValueAtTime(endHz, t0 + duration);
        g.gain.setValueAtTime(0.0001, t0);
        g.gain.exponentialRampToValueAtTime(gain, t0 + 0.008);
        g.gain.exponentialRampToValueAtTime(0.0001, t0 + duration);
        o.connect(g);
        g.connect(ctx.destination);
        o.start(t0);
        o.stop(t0 + duration + 0.05);
    })()"""
)

actual object SoundOut {
    actual fun play(notes: List<Note>) {
        for (n in notes) runCatching { playTone(n.startHz, n.endHz, n.delay, n.duration, n.gain) }
    }
}
