package com.ogos.apprandomizador.core.model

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
    val createdAt: Instant = Instant.now(),
) {
    val enabledItems: List<RaffleItem>
        get() = items.filter { it.enabled }

    fun canDisable(index: Int): Boolean =
        index in items.indices && items[index].enabled && enabledItems.size > 1
}
