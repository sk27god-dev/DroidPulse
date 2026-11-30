package com.example

import com.example.domain.model.AccessRiskLevel
import com.example.domain.model.BannerSeverity
import com.example.domain.model.RemoteConfigPolicy
import com.example.domain.usecase.ClassifyPermissionRiskUseCase
import com.example.domain.usecase.RawAppPermissionScan
import com.example.domain.usecase.RawScannedPermission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteConfigRiskPolicyTest {

  private val useCase = ClassifyPermissionRiskUseCase()

  @Test
  fun customRemoteConfigCategoryWeights_recalculateScoreAndTier() {
    val snapshot = RawAppPermissionScan(
      packageName = "com.demo.cam",
      appName = "Demo Cam",
      versionName = "1.0",
      isSystemApp = false,
      installerPackage = "com.android.vending",
      permissions = listOf(
        RawScannedPermission("android.permission.CAMERA", isGranted = true, isDangerous = true),
        RawScannedPermission("android.permission.RECORD_AUDIO", isGranted = true, isDangerous = true),
      ),
    )

    val defaultReport = useCase.buildReport(listOf(snapshot), policy = RemoteConfigPolicy())
    val defaultApp = defaultReport.auditedApps.single()

    val stricterPolicy = RemoteConfigPolicy(
      weightCameraMic = 50,
      riskThresholdCritical = 50,
      riskThresholdHigh = 30,
      riskThresholdModerate = 15,
    )
    val strictReport = useCase.buildReport(listOf(snapshot), policy = stricterPolicy)
    val strictApp = strictReport.auditedApps.single()

    assertTrue("Stricter camera/mic weight must raise risk score", strictApp.riskScore > defaultApp.riskScore)
    assertEquals(AccessRiskLevel.CRITICAL, strictApp.riskLevel)
  }

  @Test
  fun customRemoteConfigSideloadBonus_elevatesSideloadedAppRisk() {
    val snapshot = RawAppPermissionScan(
      packageName = "com.demo.sideload",
      appName = "Side Utility",
      versionName = "2.1",
      isSystemApp = false,
      installerPackage = null,
      permissions = listOf(
        RawScannedPermission("android.permission.READ_CONTACTS", isGranted = true, isDangerous = true),
      ),
    )

    val basePolicy = RemoteConfigPolicy(riskSideloadBonus = 0)
    val boostedPolicy = RemoteConfigPolicy(riskSideloadBonus = 30)

    val baseScore = useCase.buildReport(listOf(snapshot), policy = basePolicy).auditedApps.single().riskScore
    val boostedScore = useCase.buildReport(listOf(snapshot), policy = boostedPolicy).auditedApps.single().riskScore

    assertEquals(baseScore + 30, boostedScore)
  }

  @Test
  fun bannerSeverity_parsesKnownAndFallbackValues() {
    assertEquals(BannerSeverity.INFO, BannerSeverity.fromKey("info"))
    assertEquals(BannerSeverity.WARNING, BannerSeverity.fromKey("WARNING"))
    assertEquals(BannerSeverity.CRITICAL, BannerSeverity.fromKey(" critical "))
    assertEquals(BannerSeverity.INFO, BannerSeverity.fromKey("unknown_key"))
  }
}
