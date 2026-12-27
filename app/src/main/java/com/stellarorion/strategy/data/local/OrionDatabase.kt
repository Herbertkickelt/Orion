package com.stellarorion.strategy.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val slotId: Int,
    val empireName: String,
    val raceName: String,
    val turn: Int,
    val treasuryBc: Int,
    val updatedAt: Long,
    val serializedState: String
)

@Entity(tableName = "event_logs")
data class EventLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val turn: Int,
    val category: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface OrionDao {
    @Query("SELECT * FROM save_slots ORDER BY slotId ASC")
    fun observeSaveSlots(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    suspend fun getSaveSlot(slotId: Int): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSaveSlot(slot: SaveSlotEntity)

    @Query("SELECT * FROM event_logs ORDER BY id DESC LIMIT 200")
    fun observeEventLogs(): Flow<List<EventLogEntity>>

    @Insert
    suspend fun insertLogs(logs: List<EventLogEntity>)

    @Query("DELETE FROM event_logs")
    suspend fun clearLogs()
}

@Database(
    entities = [SaveSlotEntity::class, EventLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class OrionDatabase : RoomDatabase() {
    abstract fun orionDao(): OrionDao

    companion object {
        @Volatile
        private var INSTANCE: OrionDatabase? = null

        fun getInstance(context: Context): OrionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OrionDatabase::class.java,
                    "stellar_orion_native.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
