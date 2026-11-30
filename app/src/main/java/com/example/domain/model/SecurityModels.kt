package com.example.domain.model

enum class ThreatSeverity(val label: String, val priority: Int) {
  CRITICAL("Critical", 3),
  WARNING("Warning", 2),
  INFO("Info", 1),
}

enum class SecurityLogStatus(val label: String) {
  CLEAN("Clean"),
  WARNING("Warning"),
  CRITICAL("Alert"),
  UPDATED("Updated"),
  INFO("Checked"),
}

data class SecurityLogEntry(
  val id: Long,
  val title: String,
  val detail: String,
  val status: SecurityLogStatus,
  val timestampMillis: Long,
  val packageTag: String? = null,
)

data class FlaggedApp(
  val packageName: String,
  val appName: String,
  val versionName: String,
  val certSha256: String,
  val installerPackage: String?,
  val isSideloaded: Boolean,
  val dangerousPermissions: List<String>,
  val riskScore: Int,
  val severity: ThreatSeverity,
  val reason: String,
)

data class PermissionGroupSummary(
  val groupName: String,
  val description: String,
  val riskWeight: Int,
  val apps: List<FlaggedApp>,
)

data class ApkInspectionResult(
  val fileName: String,
  val packageName: String?,
  val appName: String?,
  val certSha256: String?,
  val dangerousPermissions: List<String>,
  val severity: ThreatSeverity,
  val verdict: String,
)

data class SecurityReport(
  val scannedAtMillis: Long,
  val totalPackagesScanned: Int,
  val criticalCount: Int,
  val warningCount: Int,
  val infoCount: Int,
  val flaggedApps: List<FlaggedApp>,
  val permissionGroups: List<PermissionGroupSummary>,
)
