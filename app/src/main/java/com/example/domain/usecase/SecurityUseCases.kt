package com.example.domain.usecase

import com.example.domain.model.ApkInspectionResult
import com.example.domain.model.FlaggedApp
import com.example.domain.model.PermissionGroupSummary
import com.example.domain.model.SecurityReport
import com.example.domain.repository.SecurityRepository
import javax.inject.Inject

class ScanForMalwareUseCase @Inject constructor(
  private val securityRepository: SecurityRepository,
) {
  suspend operator fun invoke(): SecurityReport = securityRepository.scanInstalledPackages()

  suspend fun inspectApk(uriString: String): ApkInspectionResult =
    securityRepository.inspectApkUri(uriString)

  suspend fun getThreatSignatureCount(): Int = securityRepository.getThreatDbCount()
}

class AuditPermissionsUseCase @Inject constructor() {
  operator fun invoke(flaggedApps: List<FlaggedApp>): List<PermissionGroupSummary> {
    val definitions = listOf(
      Triple("SMS & Telephony", "Read SMS, intercept messages, or initiate calls", listOf("READ_SMS", "RECEIVE_SMS", "SEND_SMS", "CALL_PHONE", "READ_CALL_LOG")),
      Triple("Accessibility & Overlay", "Observe screen content, automate taps, or draw overlays", listOf("BIND_ACCESSIBILITY_SERVICE", "SYSTEM_ALERT_WINDOW")),
      Triple("Background Location", "Track precise device GPS even when app is closed", listOf("ACCESS_FINE_LOCATION", "ACCESS_BACKGROUND_LOCATION")),
      Triple("Contacts & Accounts", "Access personal address book or device accounts", listOf("READ_CONTACTS", "WRITE_CONTACTS", "GET_ACCOUNTS")),
      Triple("Camera & Microphone", "Capture audio or video feeds", listOf("CAMERA", "RECORD_AUDIO")),
      Triple("Package Install & Admin", "Install other APKs or elevate device admin privileges", listOf("REQUEST_INSTALL_PACKAGES", "BIND_DEVICE_ADMIN")),
    )

    return definitions.mapIndexedNotNull { index, (groupName, desc, keys) ->
      val matched = flaggedApps.filter { app ->
        app.dangerousPermissions.any { perm -> keys.any { key -> perm.endsWith(key) } }
      }
      if (matched.isEmpty()) {
        null
      } else {
        PermissionGroupSummary(
          groupName = groupName,
          description = desc,
          riskWeight = definitions.size - index,
          apps = matched.sortedByDescending { it.riskScore },
        )
      }
    }
  }
}
