package com.ogos.apprandomizador.core.model

enum class ListVisibility(val mask: Int) {
    DRAW(1), SHUFFLE(2), ORACLE(4);

    fun isVisible(list: ItemList): Boolean = list.hiddenModes and mask == 0
}
