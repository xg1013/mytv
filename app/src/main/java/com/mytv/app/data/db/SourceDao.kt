package com.mytv.app.data.db

import androidx.room.*
import com.mytv.app.data.model.Source
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY id")
    fun getAllSources(): Flow<List<Source>>

    @Query("SELECT * FROM sources WHERE isEnabled = 1")
    fun getEnabledSources(): Flow<List<Source>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: Source): Long

    @Update
    suspend fun updateSource(source: Source)

    @Delete
    suspend fun deleteSource(source: Source)

    @Query("UPDATE sources SET lastFetched = :timestamp, channelCount = :count WHERE id = :id")
    suspend fun updateSourceFetchInfo(id: Long, timestamp: Long, count: Int)
}
