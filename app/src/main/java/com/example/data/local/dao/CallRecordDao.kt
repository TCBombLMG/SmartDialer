package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.CallRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CallRecordDao {
  @Query("SELECT * FROM call_records ORDER BY timestamp DESC")
  fun observeAllRecents(): Flow<List<CallRecordEntity>>

  @Query("SELECT * FROM call_records WHERE callType = 'MISSED' ORDER BY timestamp DESC")
  fun observeMissedRecents(): Flow<List<CallRecordEntity>>

  @Query("SELECT * FROM call_records WHERE systemCallId = :systemCallId LIMIT 1")
  suspend fun findBySystemCallId(systemCallId: Long): CallRecordEntity?

  @Query(
    "SELECT * FROM call_records WHERE systemCallId IS NULL AND normalizedPhone = :normalizedPhone AND ABS(timestamp - :timestamp) <= :windowMs ORDER BY ABS(timestamp - :timestamp) ASC LIMIT 1"
  )
  suspend fun findRecentAppLoggedMatch(
    normalizedPhone: String,
    timestamp: Long,
    windowMs: Long = 120_000L,
  ): CallRecordEntity?

  @Query("UPDATE call_records SET durationSeconds = :durationSeconds, callType = :callType, systemCallId = :systemCallId WHERE id = :id")
  suspend fun updateDurationAndSystemId(
    id: Long,
    durationSeconds: Long,
    callType: String,
    systemCallId: Long?,
  )

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(record: CallRecordEntity): Long

  @Query("DELETE FROM call_records WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM call_records")
  suspend fun clearAll()
}
