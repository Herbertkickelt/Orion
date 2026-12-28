package com.stellarorion.strategy.data.local

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OrionDatabaseMigrationTest {
    @Test
    fun v1SavesAndLogsSurviveAndTheNewTablesAreWritable() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-test-${System.nanoTime()}.db"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                db.execSQL("CREATE TABLE save_slots (slotId INTEGER NOT NULL PRIMARY KEY, empireName TEXT NOT NULL, raceName TEXT NOT NULL, turn INTEGER NOT NULL, treasuryBc INTEGER NOT NULL, updatedAt INTEGER NOT NULL, serializedState TEXT NOT NULL)")
                db.execSQL("CREATE TABLE event_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, turn INTEGER NOT NULL, category TEXT NOT NULL, message TEXT NOT NULL, timestamp INTEGER NOT NULL)")
                db.execSQL("INSERT INTO save_slots VALUES (2, 'Orion', 'Terran', 8, 320, 100, 'old campaign')")
                db.execSQL("INSERT INTO event_logs VALUES (7, 8, 'TURN', 'old log', 101)")
                db.version = 1
            }
            val db = OrionDatabase.open(context, name)
            try {
                val dao = db.orionDao()
                assertEquals("old campaign", dao.getSaveSlot(2)?.serializedState)
                assertEquals(EventLogEntity(7, 8, "TURN", "old log", 101), dao.observeEventLogs().first().single())
                val race = CustomRaceEntity("r", "Orion", "{}", 200)
                val achievement = AchievementEntity("a", "First light", 201)
                dao.upsertCustomRace(race)
                dao.unlockAchievement(achievement)
                assertEquals(listOf(race), dao.observeCustomRaces().first())
                assertEquals(listOf(achievement), dao.observeAchievements().first())
            } finally {
                db.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
