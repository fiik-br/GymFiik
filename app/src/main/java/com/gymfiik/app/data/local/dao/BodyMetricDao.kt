package com.gymfiik.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.gymfiik.app.data.local.entities.BodyMetricEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyMetricDao {
    @Query("SELECT * FROM body_metric_entries ORDER BY date DESC, id DESC")
    fun observeEntries(): Flow<List<BodyMetricEntryEntity>>

    /** Home summary: latest measurement only. */
    @Query("SELECT * FROM body_metric_entries ORDER BY date DESC, id DESC LIMIT 1")
    fun observeLatestEntry(): Flow<BodyMetricEntryEntity?>

    @Insert
    suspend fun insert(entry: BodyMetricEntryEntity): Long

    /** Backup export: the full measurement history. */
    @Query("SELECT * FROM body_metric_entries ORDER BY date DESC, id DESC")
    suspend fun getAll(): List<BodyMetricEntryEntity>

    /** Backup restore: wipes the history before the import. */
    @Query("DELETE FROM body_metric_entries")
    suspend fun deleteAll()
}
