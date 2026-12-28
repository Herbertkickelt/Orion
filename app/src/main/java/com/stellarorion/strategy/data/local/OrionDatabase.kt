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

@Entity(tableName = "custom_races")
data class CustomRaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val serializedConfig: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

/** Roadmap #16/#39: persistent between-campaign meta progression. */
@Entity(tableName = "meta_stats")
data class MetaStatEntity(
    @PrimaryKey val id: String,
    val label: String,
    val value: Int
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

    @Query("SELECT * FROM custom_races ORDER BY updatedAt DESC")
    fun observeCustomRaces(): Flow<List<CustomRaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomRace(race: CustomRaceEntity)

    @Query("DELETE FROM custom_races WHERE id = :id")
    suspend fun deleteCustomRace(id: String)

    @Query("SELECT * FROM achievements ORDER BY unlockedAt DESC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM meta_stats")
    fun observeMetaStats(): Flow<List<MetaStatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetaStat(stat: MetaStatEntity)

    @Query("SELECT * FROM meta_stats WHERE id = :id LIMIT 1")
    suspend fun getMetaStat(id: String): MetaStatEntity?
}

/** v2 -> v3: new meta_stats table (roadmap #16); no existing table changes. */
val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS meta_stats (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`label` TEXT NOT NULL, " +
                "`value` INTEGER NOT NULL)"
        )
    }
}

@Database(
    entities = [
        SaveSlotEntity::class,
        EventLogEntity::class,
        CustomRaceEntity::class,
        AchievementEntity::class,
        MetaStatEntity::class
    ],
    version = 3,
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
                )
                    // Roadmap #16 + #46: v3 adds meta_stats (explicit migration,
                    // saves and trophies survive the upgrade untouched).
                    .addMigrations(MIGRATION_2_3)
                    // Roadmap #46: never wipe user saves on upgrade. Schema bumps MUST
                    // ship a Migration; only downgrades may rebuild from scratch.
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
