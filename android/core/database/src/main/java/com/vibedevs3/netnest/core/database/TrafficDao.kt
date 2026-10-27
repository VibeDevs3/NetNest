package com.vibedevs3.netnest.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.vibedevs3.netnest.core.database.entity.TrafficBucketEntity
import com.vibedevs3.netnest.core.database.entity.TrafficSeriesMetaEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object for cached dashboard traffic series.
 *
 * Declared as an abstract class rather than an interface so [replaceSeries] and
 * [clearAll] can run as Room transactions. Calls are blocking by design, matching
 * every other DAO in this module; repositories invoke them from `Dispatchers.IO`.
 */
@Dao
abstract class TrafficDao {
    @Query("SELECT * FROM traffic_buckets WHERE rangeKey = :rangeKey ORDER BY bucketStartUtc ASC")
    abstract fun observeBuckets(rangeKey: String): Flow<List<TrafficBucketEntity>>

    @Query("SELECT * FROM traffic_series_meta WHERE rangeKey = :rangeKey")
    abstract fun observeMeta(rangeKey: String): Flow<TrafficSeriesMetaEntity?>

    @Query("SELECT * FROM traffic_buckets WHERE rangeKey = :rangeKey ORDER BY bucketStartUtc ASC")
    abstract fun getBuckets(rangeKey: String): List<TrafficBucketEntity>

    @Query("SELECT * FROM traffic_series_meta WHERE rangeKey = :rangeKey")
    abstract fun getMeta(rangeKey: String): TrafficSeriesMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun insertBuckets(buckets: List<TrafficBucketEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun upsertMeta(meta: TrafficSeriesMetaEntity)

    @Query("DELETE FROM traffic_buckets WHERE rangeKey = :rangeKey")
    abstract fun deleteBuckets(rangeKey: String): Int

    @Query("DELETE FROM traffic_series_meta WHERE rangeKey = :rangeKey")
    abstract fun deleteMeta(rangeKey: String): Int

    @Query("DELETE FROM traffic_buckets")
    abstract fun clearBuckets(): Int

    @Query("DELETE FROM traffic_series_meta")
    abstract fun clearMeta(): Int

    /**
     * Replaces one window in a single transaction.
     *
     * Metadata is deleted first so any observer that reads mid-write sees "no
     * snapshot" instead of a chart built from a half-written bucket list.
     */
    @Transaction
    open fun replaceSeries(
        rangeKey: String,
        buckets: List<TrafficBucketEntity>,
        meta: TrafficSeriesMetaEntity
    ) {
        deleteMeta(rangeKey)
        deleteBuckets(rangeKey)
        if (buckets.isNotEmpty()) {
            insertBuckets(buckets)
        }
        upsertMeta(meta)
    }

    @Transaction
    open fun clearAll() {
        clearBuckets()
        clearMeta()
    }
}
