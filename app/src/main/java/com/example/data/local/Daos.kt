package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SnapshotHistoryDao {
  @Query("SELECT * FROM snapshot_history WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis ASC")
  fun observeSince(sinceMillis: Long): Flow<List<SnapshotHistoryEntity>>

  @Query("SELECT * FROM snapshot_history ORDER BY timestampMillis DESC LIMIT 1")
  suspend fun getLatest(): SnapshotHistoryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: SnapshotHistoryEntity)

  @Query("DELETE FROM snapshot_history WHERE timestampMillis < :cutoffMillis")
  suspend fun deleteOlderThan(cutoffMillis: Long)
}

@Dao
interface ThreatSignatureDao {
  @Query("SELECT * FROM threat_signatures")
  suspend fun getAll(): List<ThreatSignatureEntity>

  @Query("SELECT COUNT(*) FROM threat_signatures")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(signatures: List<ThreatSignatureEntity>)
}

@Dao
interface SecurityLogDao {
  @Query("SELECT * FROM security_logs ORDER BY timestampMillis DESC LIMIT 50")
  fun observeLatest(): Flow<List<SecurityLogEntity>>

  @Query("SELECT COUNT(*) FROM security_logs")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: SecurityLogEntity)

  @Query("DELETE FROM security_logs")
  suspend fun clearAll()
}
