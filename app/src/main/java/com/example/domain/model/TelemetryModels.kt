package com.example.domain.model

enum class HealthStatus(val label: String) {
  OPTIMAL("Optimal"),
  WARM("Warm"),
  ELEVATED("Elevated"),
  CRITICAL("Critical"),
}

data class CpuRawTimes(
  val cpuIdle: Long,
  val cpuTotal: Long,
)

data class CoreFreq(
  val coreIndex: Int,
  val currentKhz: Long,
)

data class CoreClusterSummary(
  val name: String,
  val subtitle: String,
  val coreCount: Int,
  val currentGhz: Float,
  val maxGhz: Float,
  val loadFraction: Float,
)

data class MemoryBreakdown(
  val totalBytes: Long,
  val availableBytes: Long,
  val cachedBytes: Long,
  val swapTotalBytes: Long,
  val swapFreeBytes: Long,
  val sourceLabel: String,
) {
  val usedBytes: Long
    get() = (totalBytes - availableBytes).coerceAtLeast(0L)

  val usedPercent: Float
    get() = if (totalBytes > 0L) ((usedBytes.toDouble() / totalBytes) * 100.0).toFloat() else 0f

  val swapUsedBytes: Long
    get() = (swapTotalBytes - swapFreeBytes).coerceAtLeast(0L)
}

data class RamSweepResult(
  val reclaimedBytes: Long,
  val filesRemoved: Int,
  val timestampMillis: Long,
  val summaryMessage: String,
)

data class AppStorageInfo(
  val packageName: String,
  val appName: String,
  val totalBytes: Long,
)

data class StorageBreakdown(
  val totalBytes: Long,
  val availableBytes: Long,
  val usedBytes: Long,
  val topAppUsage: List<AppStorageInfo> = emptyList(),
) {
  val usedPercent: Float
    get() = if (totalBytes > 0L) ((usedBytes.toDouble() / totalBytes) * 100.0).toFloat() else 0f
}

data class NetworkSpeed(
  val rxKbps: Double,
  val txKbps: Double,
  val totalRxBytes: Long,
  val totalTxBytes: Long,
)

enum class NetworkTransportType(val label: String) {
  WIFI("Wi-Fi"),
  CELLULAR("Cellular"),
  ETHERNET("Ethernet"),
  VPN("VPN"),
  OFFLINE("Offline"),
}

data class DataCategoryUsage(
  val name: String,
  val subtitle: String,
  val bytes: Long,
  val sharePercent: Int,
  val accentIndex: Int,
)

data class NetworkDiagnostics(
  val isConnected: Boolean = false,
  val transportType: NetworkTransportType = NetworkTransportType.OFFLINE,
  val transportLabel: String = "Offline",
  val bandLabel: String = "No Link",
  val signalStrengthPercent: Int = 0,
  val signalBars: Int = 0,
  val ssidOrCarrier: String = "Disconnected",
  val ipAddress: String = "--",
  val gatewayAddress: String = "--",
  val linkSpeedMbps: Int? = null,
  val frequencyMhz: Int? = null,
  val securityLabel: String = "Unverified",
  val isMetered: Boolean = false,
  val totalBytesTransferred: Long = 0L,
  val rxBytes: Long = 0L,
  val txBytes: Long = 0L,
  val rxKbps: Double = 0.0,
  val txKbps: Double = 0.0,
  val categoryBreakdown: List<DataCategoryUsage> = emptyList(),
)

data class SpeedTestResult(
  val latencyMs: Int,
  val downloadMbps: Double,
  val serverLabel: String,
  val completedAtMillis: Long,
)

sealed interface SpeedTestState {
  data object Idle : SpeedTestState
  data class Running(val stage: String, val progress: Float) : SpeedTestState
  data class Completed(val result: SpeedTestResult) : SpeedTestState
  data class Failed(val reason: String) : SpeedTestState
}

enum class ProcessStatus(val label: String) {
  FOREGROUND("Foreground"),
  RUNNING("Active"),
  BACKGROUND("Background"),
  CACHED("Cached"),
  SYSTEM("Persistent"),
}

data class ProcessEntry(
  val packageName: String,
  val appName: String,
  val uid: Int,
  val isSystemApp: Boolean,
  val status: ProcessStatus,
  val categoryLabel: String,
  val footprintBytes: Long,
  val lastActiveMillis: Long,
  val dangerousPermissionCount: Int,
  val totalPermissionCount: Int,
  val versionName: String,
  val targetSdk: Int,
)

data class ProcessDetail(
  val entry: ProcessEntry,
  val certSha256: String,
  val installerPackage: String?,
  val requestedPermissions: List<String>,
  val dangerousPermissions: List<String>,
  val dataDir: String,
  val minSdk: Int,
  val isDebuggable: Boolean,
)

data class SystemSnapshot(
  val timestampMillis: Long,
  val cpuPercent: Float?,
  val cpuSource: String,
  val coreFrequencies: List<CoreFreq>,
  val memory: MemoryBreakdown,
  val storage: StorageBreakdown,
  val network: NetworkSpeed,
  val batteryTempCelsius: Float?,
  val batteryPercent: Int,
  val healthStatus: HealthStatus,
  val isFromCache: Boolean = false,
)

data class ThermalZone(
  val zoneName: String,
  val type: String,
  val tempCelsius: Float,
)

data class RootCheckResult(
  val isRooted: Boolean,
  val suBinaryFound: Boolean,
  val verifiedBootState: String,
  val magiskDetected: Boolean,
  val details: List<String>,
)

data class HealthReport(
  val batteryHealthLabel: String,
  val batteryStatusLabel: String,
  val batteryPercent: Int,
  val batteryTempCelsius: Float?,
  val batteryVoltageMv: Int?,
  val thermalZones: List<ThermalZone>,
  val usingThermalFallback: Boolean,
  val rootCheck: RootCheckResult,
  val uptimeMillis: Long,
  val isIgnoringBatteryOptimizations: Boolean,
  val deviceManufacturer: String,
  val deviceModel: String,
  val androidVersion: String,
)
