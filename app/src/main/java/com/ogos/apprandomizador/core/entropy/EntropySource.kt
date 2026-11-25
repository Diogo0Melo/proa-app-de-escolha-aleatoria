package com.ogos.apprandomizador.core.entropy

/**
 * Abstração pública para fornecer uma semente criptográfica por operação.
 * A interface não expõe detalhes de plataforma e permite fontes determinísticas em testes.
 */
interface EntropySource {
    fun nextSeed(): ByteArray

    /**
     * Fonte de fallback para gerar inteiros aleatórios quando o fluxo de entropia
     * criptográfico não consegue produzir um valor.
     * Deve retornar valores uniformemente distribuídos no intervalo [0, bound).
     *
     * @param bound limite superior exclusivo (deve ser > 0)
     * @return inteiro aleatório uniformemente distribuído entre 0 (inclusive) e bound (exclusive)
     */
    fun fallbackNextInt(bound: Int): Int
}
