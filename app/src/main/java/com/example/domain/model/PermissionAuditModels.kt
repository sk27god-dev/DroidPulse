package com.example.domain.model

enum class AccessRiskLevel(
  val label: String,
  val priority: Int,
  val guidance: String,
) {
  CRITICAL(
    label = "Critical",
    priority = 4,
    guidance = "High-impact permissions granted (SMS, Call Logs, Background Location, or broad sideloaded access).",
  ),
  HIGH(
    label = "High",
    priority = 3,
    guidance = "Multiple sensitive runtime permissions (Camera, Microphone, Location, or Contacts) active.",
  ),
  MODERATE(
    label = "Moderate",
    priority = 2,
    guidance = "Limited sensitive permissions requested or granted for standard features.",
  ),
  LOW(
    label = "Low",
    priority = 1,
    guidance = "Minimal dangerous permission footprint or declared permissions remain ungranted.",
  ),
}

enum class PermissionRiskCategory(
  val title: String,
  val description: String,
  val riskWeight: Int,
) {
  SMS_AND_CALL_LOGS(
    title = "SMS & Call Logs",
    description = "Read or send text messages and inspect call history",
    riskWeight = 28,
  ),
  LOCATION(
    title = "Location & GPS",
    description = "Access precise, coarse, or background device location",
    riskWeight = 24,
  ),
  CAMERA_AND_MICROPHONE(
    title = "Camera & Microphone",
    description = "Capture photos, video streams, or record live audio",
    riskWeight = 22,
  ),
  CONTACTS_AND_CALENDAR(
    title = "Contacts & Calendar",
    description = "Read or modify personal address book and schedule data",
    riskWeight = 18,
  ),
  PHONE_AND_IDENTITY(
    title = "Phone & Call Control",
    description = "Read phone state, numbers, or place outgoing calls",
    riskWeight = 16,
  ),
  STORAGE_AND_MEDIA(
    title = "Storage & Media",
    description = "Read or write shared storage, photos, videos, and audio",
    riskWeight = 14,
  ),
  SENSORS_AND_ACTIVITY(
    title = "Body Sensors & Activity",
    description = "Read biometric body sensors or physical activity tracking",
    riskWeight = 12,
  ),
  OTHER_DANGEROUS(
    title = "Nearby & Runtime Access",
    description = "Nearby Bluetooth/Wi-Fi devices, notifications, and other dangerous APIs",
    riskWeight = 10,
  ),
}

data class DangerousPermissionItem(
  val permissionName: String,
  val shortName: String,
  val category: PermissionRiskCategory,
  val isGranted: Boolean,
  val riskWeight: Int,
  val protectionLabel: String = "Dangerous",
)

data class AuditedAppPermissions(
  val packageName: String,
  val appName: String,
  val versionName: String,
  val isSystemApp: Boolean,
  val installerPackage: String?,
  val isSideloaded: Boolean,
  val dangerousPermissions: List<DangerousPermissionItem>,
  val grantedDangerousCount: Int,
  val requestedDangerousCount: Int,
  val riskScore: Int,
  val riskLevel: AccessRiskLevel,
  val topCategories: List<PermissionRiskCategory>,
  val riskSummary: String,
)

data class RiskCategoryBreakdown(
  val category: PermissionRiskCategory,
  val totalAppsCount: Int,
  val grantedAppsCount: Int,
  val highestRiskLevel: AccessRiskLevel,
  val apps: List<AuditedAppPermissions>,
)

data class PermissionAuditReport(
  val scannedAtMillis: Long,
  val totalInstalledApps: Int,
  val appsWithDangerousPermissions: Int,
  val totalGrantedDangerousPermissions: Int,
  val criticalRiskCount: Int,
  val highRiskCount: Int,
  val moderateRiskCount: Int,
  val lowRiskCount: Int,
  val auditedApps: List<AuditedAppPermissions>,
  val categoryBreakdowns: List<RiskCategoryBreakdown>,
)
