package com.example.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class AuthUser(
  val uid: String,
  val displayName: String,
  val email: String?,
  val photoUrl: String?,
)

enum class BannerSeverity(val key: String) {
  INFO("info"),
  WARNING("warning"),
  CRITICAL("critical");

  companion object {
    fun fromKey(raw: String): BannerSeverity =
      entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: INFO
  }
}

enum class RemoteConfigSource(val label: String) {
  DEFAULT("In-App Defaults"),
  REMOTE("Firebase Remote Active"),
}

@Immutable
data class RemoteConfigPolicy(
  // Risk scoring thresholds & dynamic threat signatures
  val riskThresholdCritical: Int = 70,
  val riskThresholdHigh: Int = 42,
  val riskThresholdModerate: Int = 20,
  val riskSideloadBonus: Int = 14,
  val extraThreatPackages: Set<String> = emptySet(),
  // Permission audit high-risk category weights
  val weightSmsCallLog: Int = 30,
  val weightBackgroundLocation: Int = 28,
  val weightCameraMic: Int = 22,
  val weightContactsCalendar: Int = 18,
  val weightPhoneIdentity: Int = 15,
  val weightStorageMedia: Int = 14,
  // Telemetry polling & retention limits
  val telemetryPollIntervalMs: Long = 2000L,
  val dataSaverPollIntervalMs: Long = 5000L,
  val historyRetentionDays: Int = 7,
  val autoSyncTelemetryEnabled: Boolean = true,
  // Feature flags & maintenance banners
  val maintenanceBannerEnabled: Boolean = false,
  val maintenanceBannerTitle: String = "",
  val maintenanceBannerMessage: String = "",
  val maintenanceBannerSeverity: BannerSeverity = BannerSeverity.INFO,
  val featureApkScannerEnabled: Boolean = true,
  val featureSpeedTestEnabled: Boolean = true,
  // Metadata
  val source: RemoteConfigSource = RemoteConfigSource.DEFAULT,
  val lastFetchedMillis: Long = 0L,
)

@Immutable
data class SyncedDeviceProfile(
  val deviceId: String,
  val deviceName: String,
  val manufacturer: String,
  val androidVersion: String,
  val sdkInt: Int,
  val totalRamMb: Int,
  val totalStorageGb: Int,
  val lastHealthStatus: HealthStatus,
  val lastCpuPercent: Float,
  val lastRamPercent: Float,
  val lastBatteryTempC: Float?,
  val updatedAtMillis: Long,
  val isCurrentDevice: Boolean = false,
)

@Immutable
data class CloudPermissionAuditRecord(
  val id: String,
  val deviceId: String,
  val deviceName: String,
  val totalInstalledApps: Int,
  val appsWithDangerousCount: Int,
  val totalGrantedDangerous: Int,
  val criticalCount: Int,
  val highCount: Int,
  val moderateCount: Int,
  val lowCount: Int,
  val topFlaggedApps: List<String>,
  val createdAtMillis: Long,
)

@Immutable
data class CloudSecurityLogRecord(
  val id: String,
  val deviceId: String,
  val deviceName: String,
  val title: String,
  val detail: String,
  val status: SecurityLogStatus,
  val packageTag: String?,
  val threatsFound: Int,
  val packagesScanned: Int,
  val createdAtMillis: Long,
)

@Immutable
data class CloudTelemetryRecord(
  val id: String,
  val deviceId: String,
  val deviceName: String,
  val cpuPercent: Float,
  val ramUsedPercent: Float,
  val storageUsedPercent: Float,
  val batteryLevel: Int,
  val batteryTempC: Float?,
  val healthStatus: HealthStatus,
  val createdAtMillis: Long,
)

@Immutable
data class CloudSyncOverview(
  val devices: List<SyncedDeviceProfile> = emptyList(),
  val permissionAudits: List<CloudPermissionAuditRecord> = emptyList(),
  val securityLogs: List<CloudSecurityLogRecord> = emptyList(),
  val telemetrySnapshots: List<CloudTelemetryRecord> = emptyList(),
)
