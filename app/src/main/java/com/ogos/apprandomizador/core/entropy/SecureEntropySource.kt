package com.ogos.apprandomizador.core.entropy

import java.security.SecureRandom

/** Implementação Android/JVM: SecureRandom + relógio monotônico + relógio de parede + thread. */
internal class SecureEntropySource(
    private val secureRandom: SecureRandom = SecureRandom(),
    private val nanoTime: () -> Long = System::nanoTime,
    private val wallClockMillis: () -> Long = System::currentTimeMillis,
    // threadId() só existe a partir da API 36; getId() segue disponível no minSdk 27.
    @Suppress("DEPRECATION")
    private val threadId: () -> Long = { Thread.currentThread().id },
) : EntropySource {
    override fun nextSeed(): ByteArray =
        spinSeedMaterial(
            secureBytes = ByteArray(SECURITY_SEED_BYTES).also(secureRandom::nextBytes),
            nanoTime = nanoTime(),
            wallClockMillis = wallClockMillis(),
            threadId = threadId(),
        )

    override fun fallbackNextInt(bound: Int): Int = secureRandom.nextInt(bound)

    private companion object {
        const val SECURITY_SEED_BYTES = 32
    }
}
