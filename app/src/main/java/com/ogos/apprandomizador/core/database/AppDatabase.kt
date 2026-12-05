package com.ogos.apprandomizador.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ogos.apprandomizador.core.database.dao.DrawHistoryDao
import com.ogos.apprandomizador.core.database.dao.ItemDao
import com.ogos.apprandomizador.core.database.dao.OracleDao
import com.ogos.apprandomizador.core.model.DrawHistoryEntry
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.ListSnapshot
import com.ogos.apprandomizador.core.model.ShuffleHistoryEntry
import com.ogos.apprandomizador.core.database.dao.ListSnapshotDao

@Database(
    entities = [ItemList::class, DrawHistoryEntry::class, OracleReadingEntity::class, ListSnapshot::class, ShuffleHistoryEntry::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun drawHistoryDao(): DrawHistoryDao
    abstract fun oracleDao(): OracleDao
    abstract fun listSnapshotDao(): ListSnapshotDao

    companion object {
        // Cleanup only after the last reference disappears, including cascades on list deletion.
        private fun installSnapshotCleanup(db: SupportSQLiteDatabase) {
            for (table in listOf("draw_history", "shuffle_history", "oracle_readings")) {
                db.execSQL("""CREATE TRIGGER IF NOT EXISTS cleanup_snapshot_$table AFTER DELETE ON $table
                    WHEN OLD.snapshotId IS NOT NULL BEGIN
                    DELETE FROM list_snapshots WHERE id = OLD.snapshotId
                    AND NOT EXISTS (SELECT 1 FROM draw_history WHERE snapshotId = OLD.snapshotId)
                    AND NOT EXISTS (SELECT 1 FROM shuffle_history WHERE snapshotId = OLD.snapshotId)
                    AND NOT EXISTS (SELECT 1 FROM oracle_readings WHERE snapshotId = OLD.snapshotId);
                    END""")
            }
        }

        val snapshotCleanupCallback = object : RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                installSnapshotCleanup(db)
            }
        }

        @Volatile private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "app_database")
                .addCallback(snapshotCleanupCallback)
                .build()
                .also { INSTANCE = it }
        }
    }
}
