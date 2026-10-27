package com.vibedevs3.netnest.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Proves the v6 → v7 upgrade against the real exported schema.
 *
 * The dashboard traffic cache is rebuildable, but the upgrade must never cost a
 * family their devices, profiles, policies or schedules. This test inserts a
 * representative row before migrating and asserts it survives, and that the new
 * cache tables are created empty rather than pre-filled with invented data.
 */
@RunWith(AndroidJUnit4::class)
class Migration6To7Test {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        NetNestDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate6To7_preservesExistingRowsAndAddsEmptyTrafficCache() {
        helper.createDatabase(TEST_DB, 6).use { db ->
            db.execSQL(
                """
                INSERT INTO devices (
                    id, name, customName, brand, model, deviceCategory,
                    confidenceScore, ipAddress, networkIdentifier, profileId,
                    overridePolicyId, enabled, lastSeen, createdAt, updatedAt
                ) VALUES (
                    1, 'Ayan', 'Ayan''s tablet', 'Samsung', 'Galaxy Tab', 'tablet',
                    0.82, '192.168.0.20', 'aa:bb:cc:dd:ee:ff', NULL,
                    NULL, 1, NULL, '2026-01-01T00:00:00Z', '2026-01-01T00:00:00Z'
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO profiles (id, name, description, enabled, policyId, createdAt, updatedAt)
                VALUES (1, 'Family', NULL, 1, NULL, '2026-01-01T00:00:00Z', '2026-01-01T00:00:00Z')
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(TEST_DB, 7, true, MIGRATION_6_7).use { db ->
            db.query("SELECT name, customName, deviceCategory FROM devices WHERE id = 1")
                .use { cursor ->
                    assertTrue("device row must survive the migration", cursor.moveToFirst())
                    assertEquals("Ayan", cursor.getString(0))
                    assertEquals("Ayan's tablet", cursor.getString(1))
                    assertEquals("tablet", cursor.getString(2))
                }

            db.query("SELECT name FROM profiles WHERE id = 1").use { cursor ->
                assertTrue("profile row must survive the migration", cursor.moveToFirst())
                assertEquals("Family", cursor.getString(0))
            }

            db.query("SELECT COUNT(*) FROM traffic_buckets").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("traffic cache must start empty", 0, cursor.getInt(0))
            }

            db.query("SELECT COUNT(*) FROM traffic_series_meta").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("traffic metadata must start empty", 0, cursor.getInt(0))
            }
        }
    }

    @Test
    fun migrate6To7_supportsIdempotentBucketUpsertPerWindow() {
        helper.createDatabase(TEST_DB, 6).close()

        helper.runMigrationsAndValidate(TEST_DB, 7, true, MIGRATION_6_7).use { db ->
            db.execSQL(
                """
                INSERT INTO traffic_buckets
                    (rangeKey, bucketStartUtc, bucketStartLocal, total, blocked, allowed)
                VALUES ('today', 1000, '2026-10-27T00:00:00+06:00', 10, 3, 7)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR REPLACE INTO traffic_buckets
                    (rangeKey, bucketStartUtc, bucketStartLocal, total, blocked, allowed)
                VALUES ('today', 1000, '2026-10-27T00:00:00+06:00', 12, 4, 8)
                """.trimIndent()
            )

            db.query(
                "SELECT COUNT(*), MAX(total) FROM traffic_buckets WHERE rangeKey = 'today'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("composite primary key must collapse the re-insert", 1, cursor.getInt(0))
                assertEquals(12, cursor.getInt(1))
            }
        }
    }

    private companion object {
        const val TEST_DB = "netnest-migration-test.db"
    }
}
