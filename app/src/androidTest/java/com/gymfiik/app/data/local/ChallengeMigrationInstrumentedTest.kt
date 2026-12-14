package com.gymfiik.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChallengeMigrationInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationCreatesChallengeTables() {
        helper.createDatabase(DB_NAME, 9).use { /* schema v9 sem as tabelas novas */ }
        helper.runMigrationsAndValidate(DB_NAME, 10, true, MIGRATION_9_10).use { db ->
            db.execSQL(
                "INSERT INTO daily_challenges (title, type, target, durationDays, startDate, createdAt) " +
                    "VALUES ('Meta da semana','SESSIONS',3,7,20819,1)",
            )
            db.execSQL(
                "INSERT INTO challenge_milestones (challengeId, percent, xpAwarded, claimedAt) " +
                    "VALUES (1,25,25,1)",
            )
            db.execSQL(
                "INSERT INTO weekly_chests (weekStart, rewardLabel, rewardXp, openedAt) " +
                    "VALUES (20812,'Baú de Prata',50,1)",
            )

            db.query("SELECT COUNT(*) FROM daily_challenges").use {
                assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0))
            }
            db.query("SELECT xpAwarded FROM challenge_milestones WHERE challengeId = 1").use {
                assertTrue(it.moveToFirst()); assertEquals(25, it.getInt(0))
            }
            db.query("SELECT rewardXp FROM weekly_chests WHERE weekStart = 20812").use {
                assertTrue(it.moveToFirst()); assertEquals(50, it.getInt(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "challenge_migration_test.db"
    }
}
