package com.ogos.apprandomizador.core.entropy

import java.time.Instant

fun interface WallClock {
    fun now(): Instant
}

object SystemWallClock : WallClock {
    override fun now(): Instant = Instant.now()
}
