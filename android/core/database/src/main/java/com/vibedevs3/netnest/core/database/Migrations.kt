package com.vibedevs3.netnest.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds the dashboard traffic cache introduced in schema version 7.
 *
 * The tables are additive and contain only rebuildable cache data. A real
 * migration is still provided so an upgrade never drops the user's devices,
 * profiles, policies or schedules.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `traffic_buckets` (
                `rangeKey` TEXT NOT NULL,
                `bucketStartUtc` INTEGER NOT NULL,
                `bucketStartLocal` TEXT NOT NULL,
                `total` INTEGER NOT NULL,
                `blocked` INTEGER NOT NULL,
                `allowed` INTEGER NOT NULL,
                PRIMARY KEY(`rangeKey`, `bucketStartUtc`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `traffic_series_meta` (
                `rangeKey` TEXT NOT NULL,
                `bucket` TEXT NOT NULL,
                `timezone` TEXT NOT NULL,
                `generatedAtUtc` INTEGER NOT NULL,
                `total` INTEGER NOT NULL,
                `blocked` INTEGER NOT NULL,
                `allowed` INTEGER NOT NULL,
                PRIMARY KEY(`rangeKey`)
            )
            """.trimIndent()
        )
    }
}

/**
 * Adds device presence fields introduced in schema version 8.
 *
 * Presence is a timestamped observation from the latest scan. The column is
 * additive with a default of 0 so existing rows are treated as offline until
 * the next scan reports otherwise.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `devices` ADD COLUMN `isOnline` INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
            "ALTER TABLE `devices` ADD COLUMN `presenceUpdatedAt` TEXT"
        )
    }
}

/**
 * Every migration that must exist in release builds.
 *
 * Destructive fallback is retained for debug builds only; release builds rely on
 * this list and must fail loudly rather than silently wipe family data.
 */
val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_6_7, MIGRATION_7_8)
