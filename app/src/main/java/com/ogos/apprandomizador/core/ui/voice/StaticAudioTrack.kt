package com.ogos.apprandomizador.core.ui.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

internal fun createStaticAudioTrack(samples: ShortArray, sampleRate: Int): AudioTrack? {
    val track = try {
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
            .build()
    } catch (_: UnsupportedOperationException) {
        return null
    }
    if (track.write(samples, 0, samples.size) == samples.size) return track
    track.release()
    return null
}
