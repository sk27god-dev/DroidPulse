package com.example.domain.usecase

import com.example.domain.model.AccessRiskLevel
import com.example.domain.model.AuditedAppPermissions
import com.example.domain.model.DangerousPermissionItem
import com.example.domain.model.PermissionAuditReport
import com.example.domain.model.PermissionRiskCategory
import com.example.domain.model.RemoteConfigPolicy
import com.example.domain.model.RiskCategoryBreakdown
import com.example.domain.repository.PermissionAuditRepository
import javax.inject.Inject

data class RawScannedPermission(
  val permissionName: String,
  val isGranted: Boolean,
  val isDangerous: Boolean,
)

data class RawAppPermissionScan(
  val packageName: String,
  val appName: String,
  val versionName: String,
  val isSystemApp: Boolean,
  val installerPackage: String?,
  val permissions: List<RawScannedPermission>,
)

class ClassifyPermissionRiskUseCase @Inject constructor() {

  fun buildReport(
    scannedApps: List<RawAppPermissionScan>,
    scannedAtMillis: Long = System.currentTimeMillis(),
    policy: RemoteConfigPolicy = RemoteConfigPolicy(),
  ): PermissionAuditReport {
    val auditedApps = scannedApps.mapNotNull { raw ->
      classifyApp(raw, policy)
    }.sortedWith(
      compareByDescending<AuditedAppPermissions> { it.riskLevel.priority }
        .thenByDescending { it.riskScore }
        .thenByDescending { it.grantedDangerousCount }
        .thenBy { it.appName.lowercase() },
    )

    val categoryBreakdowns = PermissionRiskCategory.entries.mapNotNull { category ->
      val matchedApps = auditedApps.filter { app ->
        app.dangerousPermissions.any { it.category == category }
      }
      if (matchedApps.isEmpty()) {
        null
      } else {
        val grantedAppsCount = matchedApps.count { app ->
          app.dangerousPermissions.any { it.category == category && it.isGranted }
        }
        val highest = matchedApps.maxByOrNull { it.riskLevel.priority }?.riskLevel ?: AccessRiskLevel.LOW
        RiskCategoryBreakdown(
          category = category,
          totalAppsCount = matchedApps.size,
          grantedAppsCount = grantedAppsCount,
          highestRiskLevel = highest,
          apps = matchedApps,
        )
      }
    }.sortedWith(
      compareByDescending<RiskCategoryBreakdown> { it.grantedAppsCount }
        .thenByDescending { it.category.riskWeight }
        .thenByDescending { it.totalAppsCount },
    )

    val totalGranted = auditedApps.sumOf { it.grantedDangerousCount }

    return PermissionAuditReport(
      scannedAtMillis = scannedAtMillis,
      totalInstalledApps = scannedApps.size,
      appsWithDangerousPermissions = auditedApps.size,
      totalGrantedDangerousPermissions = totalGranted,
      criticalRiskCount = auditedApps.count { it.riskLevel == AccessRiskLevel.CRITICAL },
      highRiskCount = auditedApps.count { it.riskLevel == AccessRiskLevel.HIGH },
      moderateRiskCount = auditedApps.count { it.riskLevel == AccessRiskLevel.MODERATE },
      lowRiskCount = auditedApps.count { it.riskLevel == AccessRiskLevel.LOW },
      auditedApps = auditedApps,
      categoryBreakdowns = categoryBreakdowns,
    )
  }

  fun classifyApp(
    raw: RawAppPermissionScan,
    policy: RemoteConfigPolicy = RemoteConfigPolicy(),
  ): AuditedAppPermissions? {
    val dangerousItems = raw.permissions
      .filter { it.isDangerous }
      .distinctBy { it.permissionName }
      .map { perm ->
        val category = categorizePermission(perm.permissionName)
        val weight = computePermissionWeight(perm.permissionName, category, policy)
        DangerousPermissionItem(
          permissionName = perm.permissionName,
          shortName = formatShortPermissionName(perm.permissionName),
          category = category,
          isGranted = perm.isGranted,
          riskWeight = weight,
        )
      }
      .sortedWith(
        compareByDescending<DangerousPermissionItem> { it.isGranted }
          .thenByDescending { it.riskWeight }
          .thenBy { it.shortName },
      )

    if (dangerousItems.isEmpty()) return null

    val isSideloaded = !raw.isSystemApp &&
      (raw.installerPackage == null || raw.installerPackage !in TRUSTED_INSTALLERS)

    val grantedItems = dangerousItems.filter { it.isGranted }
    val ungrantedItems = dangerousItems.filterNot { it.isGranted }

    // Granted dangerous permissions carry full risk weight; declared-but-denied carry 35% latent weight.
    val grantedScore = grantedItems.sumOf { it.riskWeight }
    val latentScore = (ungrantedItems.sumOf { it.riskWeight } * 0.35).toInt()
    val sideloadBonus = if (isSideloaded && grantedItems.isNotEmpty()) {
      policy.riskSideloadBonus
    } else if (isSideloaded) {
      (policy.riskSideloadBonus / 2).coerceAtLeast(4)
    } else {
      0
    }
    val backgroundLocBonus = if (grantedItems.any { it.permissionName.endsWith("ACCESS_BACKGROUND_LOCATION") }) 12 else 0
    val rawScore = grantedScore + latentScore + sideloadBonus + backgroundLocBonus
    val clampedScore = rawScore.coerceIn(5, 100)

    val hasCriticalCategoryGranted = grantedItems.any { item ->
      item.category == PermissionRiskCategory.SMS_AND_CALL_LOGS ||
        item.permissionName.endsWith("ACCESS_BACKGROUND_LOCATION")
    }

    val riskLevel = when {
      clampedScore >= policy.riskThresholdCritical ||
        (hasCriticalCategoryGranted && grantedItems.size >= 2) ||
        (isSideloaded && grantedItems.size >= 3) ->
        AccessRiskLevel.CRITICAL
      clampedScore >= policy.riskThresholdHigh || grantedItems.size >= 2 ->
        AccessRiskLevel.HIGH
      clampedScore >= policy.riskThresholdModerate || grantedItems.isNotEmpty() ->
        AccessRiskLevel.MODERATE
      else ->
        AccessRiskLevel.LOW
    }

    val topCategories = dangerousItems
      .groupBy { it.category }
      .entries
      .sortedWith(
        compareByDescending<Map.Entry<PermissionRiskCategory, List<DangerousPermissionItem>>> { entry ->
          entry.value.count { it.isGranted }
        }.thenByDescending { it.key.riskWeight },
      )
      .map { it.key }
      .take(3)

    val riskSummary = buildSummaryText(
      grantedCount = grantedItems.size,
      totalCount = dangerousItems.size,
      topCategories = topCategories,
      isSideloaded = isSideloaded,
    )

    return AuditedAppPermissions(
      packageName = raw.packageName,
      appName = raw.appName,
      versionName = raw.versionName,
      isSystemApp = raw.isSystemApp,
      installerPackage = raw.installerPackage,
      isSideloaded = isSideloaded,
      dangerousPermissions = dangerousItems,
      grantedDangerousCount = grantedItems.size,
      requestedDangerousCount = dangerousItems.size,
      riskScore = clampedScore,
      riskLevel = riskLevel,
      topCategories = topCategories,
      riskSummary = riskSummary,
    )
  }

  fun categorizePermission(permissionName: String): PermissionRiskCategory {
    val suffix = permissionName.substringAfterLast('.')
    return when {
      suffix in SMS_CALL_LOG_KEYS -> PermissionRiskCategory.SMS_AND_CALL_LOGS
      suffix in LOCATION_KEYS -> PermissionRiskCategory.LOCATION
      suffix in CAMERA_MIC_KEYS -> PermissionRiskCategory.CAMERA_AND_MICROPHONE
      suffix in CONTACTS_CALENDAR_KEYS -> PermissionRiskCategory.CONTACTS_AND_CALENDAR
      suffix in PHONE_KEYS -> PermissionRiskCategory.PHONE_AND_IDENTITY
      suffix in STORAGE_MEDIA_KEYS -> PermissionRiskCategory.STORAGE_AND_MEDIA
      suffix in SENSOR_ACTIVITY_KEYS -> PermissionRiskCategory.SENSORS_AND_ACTIVITY
      else -> PermissionRiskCategory.OTHER_DANGEROUS
    }
  }

  private fun computePermissionWeight(
    permissionName: String,
    category: PermissionRiskCategory,
    policy: RemoteConfigPolicy,
  ): Int {
    val suffix = permissionName.substringAfterLast('.')
    return when (suffix) {
      "READ_SMS", "RECEIVE_SMS", "SEND_SMS", "READ_CALL_LOG", "WRITE_CALL_LOG", "PROCESS_OUTGOING_CALLS" ->
        policy.weightSmsCallLog
      "ACCESS_BACKGROUND_LOCATION" ->
        policy.weightBackgroundLocation
      "ACCESS_FINE_LOCATION", "CAMERA", "RECORD_AUDIO" ->
        policy.weightCameraMic
      "READ_CONTACTS", "WRITE_CONTACTS", "READ_PHONE_NUMBERS", "CALL_PHONE" ->
        policy.weightContactsCalendar
      "ACCESS_COARSE_LOCATION", "READ_PHONE_STATE", "READ_CALENDAR", "WRITE_CALENDAR", "GET_ACCOUNTS" ->
        policy.weightPhoneIdentity
      "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE", "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO", "BODY_SENSORS", "BODY_SENSORS_BACKGROUND" ->
        policy.weightStorageMedia
      else -> category.riskWeight
    }
  }

  private fun formatShortPermissionName(permissionName: String): String {
    return permissionName
      .substringAfterLast('.')
      .lowercase()
      .split('_')
      .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
  }

  private fun buildSummaryText(
    grantedCount: Int,
    totalCount: Int,
    topCategories: List<PermissionRiskCategory>,
    isSideloaded: Boolean,
  ): String {
    val domains = topCategories.take(2).joinToString(" & ") { it.title }
    val originNote = if (isSideloaded) " · Non-store installer" else ""
    return if (grantedCount > 0) {
      "$grantedCount of $totalCount dangerous permissions granted ($domains)$originNote"
    } else {
      "$totalCount dangerous permissions declared, none currently granted ($domains)$originNote"
    }
  }

  companion object {
    val TRUSTED_INSTALLERS = setOf(
      "com.android.vending",
      "com.google.android.feedback",
      "com.sec.android.app.samsungapps",
      "com.amazon.venezia",
      "org.fdroid.fdroid",
    )

    private val SMS_CALL_LOG_KEYS = setOf(
      "READ_SMS",
      "RECEIVE_SMS",
      "SEND_SMS",
      "RECEIVE_MMS",
      "RECEIVE_WAP_PUSH",
      "READ_CALL_LOG",
      "WRITE_CALL_LOG",
      "PROCESS_OUTGOING_CALLS",
    )

    private val LOCATION_KEYS = setOf(
      "ACCESS_FINE_LOCATION",
      "ACCESS_COARSE_LOCATION",
      "ACCESS_BACKGROUND_LOCATION",
      "ACCESS_MEDIA_LOCATION",
    )

    private val CAMERA_MIC_KEYS = setOf(
      "CAMERA",
      "RECORD_AUDIO",
    )

    private val CONTACTS_CALENDAR_KEYS = setOf(
      "READ_CONTACTS",
      "WRITE_CONTACTS",
      "GET_ACCOUNTS",
      "READ_CALENDAR",
      "WRITE_CALENDAR",
    )

    private val PHONE_KEYS = setOf(
      "READ_PHONE_STATE",
      "READ_PHONE_NUMBERS",
      "CALL_PHONE",
      "ANSWER_PHONE_CALLS",
      "ADD_VOICEMAIL",
      "USE_SIP",
      "ACCEPT_HANDOVER",
    )

    private val STORAGE_MEDIA_KEYS = setOf(
      "READ_EXTERNAL_STORAGE",
      "WRITE_EXTERNAL_STORAGE",
      "READ_MEDIA_IMAGES",
      "READ_MEDIA_VIDEO",
      "READ_MEDIA_AUDIO",
      "READ_MEDIA_VISUAL_USER_SELECTED",
    )

    private val SENSOR_ACTIVITY_KEYS = setOf(
      "BODY_SENSORS",
      "BODY_SENSORS_BACKGROUND",
      "ACTIVITY_RECOGNITION",
    )

    private val OTHER_DANGEROUS_KEYS = setOf(
      "BLUETOOTH_SCAN",
      "BLUETOOTH_CONNECT",
      "BLUETOOTH_ADVERTISE",
      "NEARBY_WIFI_DEVICES",
      "UWB_RANGING",
      "POST_NOTIFICATIONS",
    )

    val KNOWN_DANGEROUS_SUFFIXES: Set<String> = buildSet {
      addAll(SMS_CALL_LOG_KEYS)
      addAll(LOCATION_KEYS)
      addAll(CAMERA_MIC_KEYS)
      addAll(CONTACTS_CALENDAR_KEYS)
      addAll(PHONE_KEYS)
      addAll(STORAGE_MEDIA_KEYS)
      addAll(SENSOR_ACTIVITY_KEYS)
      addAll(OTHER_DANGEROUS_KEYS)
    }
  }
}

class RunPermissionAuditUseCase @Inject constructor(
  private val permissionAuditRepository: PermissionAuditRepository,
) {
  suspend operator fun invoke(includeSystemApps: Boolean = true): PermissionAuditReport =
    permissionAuditRepository.auditInstalledApps(includeSystemApps = includeSystemApps)
}
