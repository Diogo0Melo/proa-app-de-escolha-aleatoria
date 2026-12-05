package com.ogos.apprandomizador.core.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "item_list")
data class ItemList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topic: String = "",
    val items: List<RaffleItem> = listOf(),
    val uses: Int = 0,
    val lastUsedAt: Instant? = null,
    val createdAt: Instant,
    @ColumnInfo(defaultValue = "0") val hiddenModes: Int = 0,
    @ColumnInfo(defaultValue = "0") val shuffleUses: Int = 0,
    val shuffleLastUsedAt: Instant? = null,
) {
    val enabledItems: List<RaffleItem>
        get() = items.filter { it.enabled }

    /** Itens ativos expandidos pela quantidade para sorteio proporcional uniforme. */
    val drawPool: List<RaffleItem>
        get() = enabledItems.flatMap { item -> List(item.quantity.coerceAtLeast(1)) { item } }

    fun canDisable(index: Int): Boolean =
        index in items.indices && items[index].enabled && enabledItems.size > 1
}
