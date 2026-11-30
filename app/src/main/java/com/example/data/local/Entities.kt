package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "snapshot_history")
data class SnapshotHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val timestampMillis: Long,
  val cpuPercent: Float?,
  val ramUsedPercent: Float,
  val ramUsedBytes: Long,
  val ramTotalBytes: Long,
  val storageUsedPercent: Float,
  val networkRxKbps: Double,
  val networkTxKbps: Double,
  val batteryTempCelsius: Float?,
  val batteryPercent: Int,
)

@Entity(tableName = "threat_signatures")
data class ThreatSignatureEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val packageName: String?,
  val certSha256: String?,
  val familyName: String,
  val severity: String,
  val description: String,
)

@Entity(tableName = "security_logs")
data class SecurityLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val detail: String,
  val status: String,
  val timestampMillis: Long,
  val packageTag: String?,
)
