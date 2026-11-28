package com.ogos.apprandomizador.core.ai.domain

/**
 * Corta e neutraliza delimitadores de bloco antes de embutir texto do usuário em prompts.
 * O corte vem antes da substituição para preservar o limite de caracteres do texto original.
 */
internal fun String.asUntrustedInput(maxChars: Int): String =
    take(maxChars).replace("<<<", "‹‹‹").replace(">>>", "›››")
