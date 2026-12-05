package com.ogos.apprandomizador.core.model

import kotlinx.serialization.Serializable

@Serializable
data class RaffleItem(
    val name: String,
    val color: Long,
    val enabled: Boolean = true,
    val quantity: Int = 1,
    val itemId: String = "",
) {
    fun isBlank(): Boolean {
        return name.isBlank() || color == 0L
    }
}

