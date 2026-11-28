package com.ogos.apprandomizador.core.entropy

import android.os.SystemClock

fun interface MonotonicClock {
    fun nowMillis(): Long
}

object AndroidMonotonicClock : MonotonicClock {
    override fun nowMillis(): Long = SystemClock.elapsedRealtime()
}

fun interface MonotonicNanosClock {
    fun nowNanos(): Long
}

object SystemNanoClock : MonotonicNanosClock {
    override fun nowNanos(): Long = System.nanoTime()
}
