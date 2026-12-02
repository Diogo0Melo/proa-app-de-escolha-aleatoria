package com.ogos.apprandomizador.features.tarot.ui

import com.ogos.apprandomizador.features.tarot.domain.TarotCardAssets

internal object TarotCardImages {
    const val CARD_BACK_PATH = "tarot/card-back.webp"

    fun assetPathFor(cardId: String): String? = TarotCardAssets.assetPathFor(cardId)

    fun assetUri(path: String): String = "file:///android_asset/$path"
}
