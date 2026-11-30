package com.example

import com.example.domain.model.AccessRiskLevel
import com.example.domain.model.PermissionRiskCategory
import com.example.domain.usecase.ClassifyPermissionRiskUseCase
import com.example.domain.usecase.RawAppPermissionScan
import com.example.domain.usecase.RawScannedPermission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionAuditClassifierTest {

  private val classifier = ClassifyPermissionRiskUseCase()

  @Test
  fun classifiesCriticalHighModerateLow_andExcludesAppsWithoutDangerousPermissions() {
    val apps = listOf(
      RawAppPermissionScan(
        packageName = "com.example.critical",
        appName = "Critical Spy",
        versionName = "1.0",
        isSystemApp = false,
        installerPackage = null, // sideloaded
        permissions = listOf(
          RawScannedPermission("android.permission.READ_SMS", isGranted = true, isDangerous = true),
          RawScannedPermission("android.permission.ACCESS_BACKGROUND_LOCATION", isGranted = true, isDangerous = true),
          RawScannedPermission("android.permission.RECORD_AUDIO", isGranted = true, isDangerous = true),
        ),
      ),
      RawAppPermissionScan(
        packageName = "com.example.high",
        appName = "Social Video",
        versionName = "2.1",
        isSystemApp = false,
        installerPackage = "com.android.vending",
        permissions = listOf(
          RawScannedPermission("android.permission.CAMERA", isGranted = true, isDangerous = true),
          RawScannedPermission("android.permission.RECORD_AUDIO", isGranted = true, isDangerous = true),
          RawScannedPermission("android.permission.INTERNET", isGranted = true, isDangerous = false),
        ),
      ),
      RawAppPermissionScan(
        packageName = "com.example.moderate",
        appName = "Notes Sync",
        versionName = "3.0",
        isSystemApp = false,
        installerPackage = "com.android.vending",
        permissions = listOf(
          RawScannedPermission("android.permission.READ_CONTACTS", isGranted = true, isDangerous = true),
        ),
      ),
      RawAppPermissionScan(
        packageName = "com.example.low",
        appName = "Declared Only",
        versionName = "1.2",
        isSystemApp = false,
        installerPackage = "com.android.vending",
        permissions = listOf(
          RawScannedPermission("android.permission.POST_NOTIFICATIONS", isGranted = false, isDangerous = true),
        ),
      ),
      RawAppPermissionScan(
        packageName = "com.example.clean",
        appName = "Calculator",
        versionName = "1.0",
        isSystemApp = false,
        installerPackage = "com.android.vending",
        permissions = listOf(
          RawScannedPermission("android.permission.INTERNET", isGranted = true, isDangerous = false),
        ),
      ),
    )

    val report = classifier.buildReport(apps, scannedAtMillis = 123456L)

    assertEquals(5, report.totalInstalledApps)
    assertEquals(4, report.appsWithDangerousPermissions)
    assertEquals(1, report.criticalRiskCount)
    assertEquals(1, report.highRiskCount)
    assertEquals(1, report.moderateRiskCount)
    assertEquals(1, report.lowRiskCount)
    assertEquals(6, report.totalGrantedDangerousPermissions)

    // Verify sorting: Critical -> High -> Moderate -> Low
    assertEquals("com.example.critical", report.auditedApps[0].packageName)
    assertEquals(AccessRiskLevel.CRITICAL, report.auditedApps[0].riskLevel)
    assertTrue(report.auditedApps[0].isSideloaded)

    assertEquals("com.example.high", report.auditedApps[1].packageName)
    assertEquals(AccessRiskLevel.HIGH, report.auditedApps[1].riskLevel)

    assertEquals("com.example.moderate", report.auditedApps[2].packageName)
    assertEquals(AccessRiskLevel.MODERATE, report.auditedApps[2].riskLevel)

    assertEquals("com.example.low", report.auditedApps[3].packageName)
    assertEquals(AccessRiskLevel.LOW, report.auditedApps[3].riskLevel)

    // Verify category breakdowns contain expected domains
    val categories = report.categoryBreakdowns.map { it.category }
    assertTrue(PermissionRiskCategory.SMS_AND_CALL_LOGS in categories)
    assertTrue(PermissionRiskCategory.CAMERA_AND_MICROPHONE in categories)
    assertTrue(PermissionRiskCategory.LOCATION in categories)
    assertTrue(PermissionRiskCategory.CONTACTS_AND_CALENDAR in categories)
  }
}
