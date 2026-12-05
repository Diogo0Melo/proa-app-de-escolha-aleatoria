package com.ogos.apprandomizador.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.Instant
import java.security.MessageDigest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ListConfiguration(val listId: Long, val topic: String, val items: List<RaffleItem>) {
    companion object {
        fun from(list: ItemList) = ListConfiguration(list.id, list.topic, list.items.toList())
    }
}

@Entity(tableName = "list_snapshots")
data class ListSnapshot(@PrimaryKey val id: String, val configurationJson: String) {
    companion object {
        fun from(configuration: ListConfiguration, domain: String = "list"): ListSnapshot {
            val json = Json.encodeToString(configuration)
            val id = MessageDigest.getInstance("SHA-256").digest("$domain:$json".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
            return ListSnapshot(id, json)
        }
    }
}

@Entity(tableName = "shuffle_history", foreignKeys = [ForeignKey(entity = ItemList::class,
    parentColumns = ["id"], childColumns = ["itemListId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("itemListId")])
data class ShuffleHistoryEntry(
    @PrimaryKey val executionId: String,
    val itemListId: Long,
    val snapshotId: String,
    val resultJson: String,
    val drawnAt: Instant
)
