package com.ogos.apprandomizador.core.ui.navigation

import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import com.ogos.apprandomizador.core.entropy.EntropyStream
import com.ogos.apprandomizador.core.ui.voice.createStaticAudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

private const val WHOOSH_MILLIS = 380
private const val SAMPLE_RATE = 24_000

internal suspend fun createSurpriseWhoosh() = withContext(Dispatchers.Default) {
    val noise = EntropyStream(ByteArray(32) { it.toByte() })
    val frames = SAMPLE_RATE * WHOOSH_MILLIS / 1_000
    var slow = 0.0
    var fast = 0.0
    ShortArray(frames) { frame ->
        val progress = frame.toDouble() / frames
        val white = noise.nextDouble() * 2 - 1
        val cutoff = 0.04 + 0.40 * progress
        slow += cutoff * 0.20 * (white - slow)
        fast += cutoff * (white - fast)
        val envelope = minOf(progress / 0.70, (1 - progress) / 0.30)
        ((fast - slow) * envelope * envelope * Short.MAX_VALUE * 0.55).toInt().toShort()
    }
}

internal suspend fun playSurpriseWhoosh(samples: ShortArray) = withContext(Dispatchers.IO) {
    val track = createStaticAudioTrack(samples, SAMPLE_RATE) ?: return@withContext
    try {
        withTimeoutOrNull((WHOOSH_MILLIS + 500).milliseconds) {
            suspendCancellableCoroutine { completion ->
                track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(track: AudioTrack) = completion.resume(Unit)
                    override fun onPeriodicNotification(track: AudioTrack) = Unit
                }, Handler(Looper.getMainLooper()))
                track.notificationMarkerPosition = samples.size
                track.play()
            }
        }
    } finally {
        track.release()
    }
}
