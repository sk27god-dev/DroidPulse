package com.example.data.firebase

import androidx.annotation.Keep
import com.example.domain.model.CloudPermissionAuditRecord
import com.example.domain.model.CloudSecurityLogRecord
import com.example.domain.model.CloudTelemetryRecord
import com.example.domain.model.HealthStatus
import com.example.domain.model.SecurityLogStatus
import com.example.domain.model.SyncedDeviceProfile
import com.example.domain.repository.UserPreferences
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String? = null,
  val photoUrl: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreSyncedPreferences(
  @DocumentId val id: String = "",
  val userId: String = "",
  val darkThemeEnabled: Boolean = false,
  val dynamicColorEnabled: Boolean = false,
  val backgroundMonitorEnabled: Boolean = false,
  val dataSaverEnabled: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toUserPreferences(existing: UserPreferences): UserPreferences = existing.copy(
    darkThemeEnabled = darkThemeEnabled,
    dynamicColorEnabled = dynamicColorEnabled,
    backgroundMonitorEnabled = backgroundMonitorEnabled,
    dataSaverEnabled = dataSaverEnabled,
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreMonitoredDevice(
  @DocumentId val id: String = "",
  val userId: String = "",
  val deviceName: String = "",
  val manufacturer: String = "",
  val androidVersion: String = "",
  val sdkInt: Long = 0L,
  val totalRamMb: Long = 0L,
  val totalStorageGb: Long = 0L,
  val lastHealthStatus: String = HealthStatus.OPTIMAL.name,
  val lastCpuPercent: Double = 0.0,
  val lastRamPercent: Double = 0.0,
  val lastBatteryTempC: Double? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toDomain(currentDeviceId: String): SyncedDeviceProfile = SyncedDeviceProfile(
    deviceId = id,
    deviceName = deviceName.ifBlank { "Android Device" },
    manufacturer = manufacturer.ifBlank { "Android" },
    androidVersion = androidVersion.ifBlank { "14" },
    sdkInt = sdkInt.toInt(),
    totalRamMb = totalRamMb.toInt(),
    totalStorageGb = totalStorageGb.toInt(),
    lastHealthStatus = HealthStatus.entries.firstOrNull { it.name == lastHealthStatus } ?: HealthStatus.OPTIMAL,
    lastCpuPercent = lastCpuPercent.toFloat().coerceIn(0f, 100f),
    lastRamPercent = lastRamPercent.toFloat().coerceIn(0f, 100f),
    lastBatteryTempC = lastBatteryTempC?.toFloat(),
    updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
    isCurrentDevice = id == currentDeviceId,
  )
}

@Keep
@IgnoreExtraProperties
data class FirestorePermissionAudit(
  @DocumentId val id: String = "",
  val userId: String = "",
  val deviceId: String = "",
  val deviceName: String = "",
  val totalInstalledApps: Long = 0L,
  val appsWithDangerousCount: Long = 0L,
  val totalGrantedDangerous: Long = 0L,
  val criticalCount: Long = 0L,
  val highCount: Long = 0L,
  val moderateCount: Long = 0L,
  val lowCount: Long = 0L,
  val topFlaggedApps: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toDomain(): CloudPermissionAuditRecord = CloudPermissionAuditRecord(
    id = id,
    deviceId = deviceId,
    deviceName = deviceName.ifBlank { "Android Device" },
    totalInstalledApps = totalInstalledApps.toInt(),
    appsWithDangerousCount = appsWithDangerousCount.toInt(),
    totalGrantedDangerous = totalGrantedDangerous.toInt(),
    criticalCount = criticalCount.toInt(),
    highCount = highCount.toInt(),
    moderateCount = moderateCount.toInt(),
    lowCount = lowCount.toInt(),
    topFlaggedApps = topFlaggedApps.take(10),
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSecurityLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val deviceId: String = "",
  val deviceName: String = "",
  val title: String = "",
  val detail: String = "",
  val statusBadge: String = SecurityLogStatus.INFO.name,
  val packageTag: String? = null,
  val threatsFound: Long = 0L,
  val packagesScanned: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toDomain(): CloudSecurityLogRecord = CloudSecurityLogRecord(
    id = id,
    deviceId = deviceId,
    deviceName = deviceName.ifBlank { "Android Device" },
    title = title,
    detail = detail,
    status = SecurityLogStatus.entries.firstOrNull { it.name == statusBadge } ?: SecurityLogStatus.INFO,
    packageTag = packageTag,
    threatsFound = threatsFound.toInt(),
    packagesScanned = packagesScanned.toInt(),
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
  )
}

@Keep
@IgnoreExtraProperties
data class FirestoreTelemetrySnapshot(
  @DocumentId val id: String = "",
  val userId: String = "",
  val deviceId: String = "",
  val deviceName: String = "",
  val cpuPercent: Double = 0.0,
  val ramUsedPercent: Double = 0.0,
  val storageUsedPercent: Double = 0.0,
  val batteryLevel: Long = 0L,
  val batteryTempC: Double? = null,
  val healthStatus: String = HealthStatus.OPTIMAL.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toDomain(): CloudTelemetryRecord = CloudTelemetryRecord(
    id = id,
    deviceId = deviceId,
    deviceName = deviceName.ifBlank { "Android Device" },
    cpuPercent = cpuPercent.toFloat().coerceIn(0f, 100f),
    ramUsedPercent = ramUsedPercent.toFloat().coerceIn(0f, 100f),
    storageUsedPercent = storageUsedPercent.toFloat().coerceIn(0f, 100f),
    batteryLevel = batteryLevel.toInt().coerceIn(0, 100),
    batteryTempC = batteryTempC?.toFloat(),
    healthStatus = HealthStatus.entries.firstOrNull { it.name == healthStatus } ?: HealthStatus.OPTIMAL,
    createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
  )
}
