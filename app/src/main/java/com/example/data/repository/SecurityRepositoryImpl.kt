package com.example.data.repository

import com.example.data.local.DroidPulseDatabase
import com.example.data.local.SecurityLogDao
import com.example.data.local.SecurityLogEntity
import com.example.data.local.ThreatSignatureDao
import com.example.data.source.pkg.PackageScannerDataSource
import com.example.domain.model.ApkInspectionResult
import com.example.domain.model.FlaggedApp
import com.example.domain.model.SecurityLogEntry
import com.example.domain.model.SecurityLogStatus
import com.example.domain.model.SecurityReport
import com.example.domain.model.ThreatSeverity
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.SecurityRepository
import com.example.domain.usecase.AuditPermissionsUseCase
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class SecurityRepositoryImpl @Inject constructor(
  private val packageScannerDataSource: PackageScannerDataSource,
  private val threatSignatureDao: ThreatSignatureDao,
  private val securityLogDao: SecurityLogDao,
  private val auditPermissionsUseCase: AuditPermissionsUseCase,
  private val remoteConfigRepository: RemoteConfigRepository,
  private val cloudSyncRepository: CloudSyncRepository,
) : SecurityRepository {

  private suspend fun ensureThreatDbSeeded() {
    if (threatSignatureDao.count() == 0) {
      threatSignatureDao.insertAll(DroidPulseDatabase.PREPOPULATED_THREATS)
      if (securityLogDao.count() == 0) {
        securityLogDao.insert(
          SecurityLogEntity(
            title = "Offline Threat DB Initialized",
            detail = "Loaded ${DroidPulseDatabase.PREPOPULATED_THREATS.size} local package & signing-certificate signatures for offline verification.",
            status = SecurityLogStatus.UPDATED.name,
            timestampMillis = System.currentTimeMillis(),
            packageTag = "offline-db",
          ),
        )
      }
    }
  }

  override suspend fun getThreatDbCount(): Int = withContext(Dispatchers.IO) {
    ensureThreatDbSeeded()
    threatSignatureDao.count()
  }

  override fun observeSecurityLogs(): Flow<List<SecurityLogEntry>> =
    securityLogDao.observeLatest().map { list ->
      list.map { entity ->
        SecurityLogEntry(
          id = entity.id,
          title = entity.title,
          detail = entity.detail,
          status = runCatching { SecurityLogStatus.valueOf(entity.status) }
            .getOrDefault(SecurityLogStatus.INFO),
          timestampMillis = entity.timestampMillis,
          packageTag = entity.packageTag,
        )
      }
    }

  override suspend fun clearSecurityLogs() = withContext(Dispatchers.IO) {
    securityLogDao.clearAll()
  }

  override suspend fun scanInstalledPackages(): SecurityReport = withContext(Dispatchers.IO) {
    ensureThreatDbSeeded()
    val threats = threatSignatureDao.getAll()
    val packages = packageScannerDataSource.getInstalledPackages()

    val policy = remoteConfigRepository.policyFlow.value
    val remoteThreatPackages = policy.extraThreatPackages

    val flaggedApps = mutableListOf<FlaggedApp>()

    for (pkg in packages) {
      val matchedThreat = threats.firstOrNull { sig ->
        (!sig.packageName.isNullOrBlank() && sig.packageName == pkg.packageName) ||
          (!sig.certSha256.isNullOrBlank() && sig.certSha256.equals(pkg.certSha256, ignoreCase = true))
      }
      val matchedRemoteThreat = pkg.packageName in remoteThreatPackages

      val dangerousPerms = pkg.requestedPermissions.filter { perm ->
        HIGH_RISK_PERMISSIONS.any { suffix -> perm.endsWith(suffix) }
      }.distinct()

      val isSideloaded = !pkg.isSystemApp &&
        (pkg.installerPackage == null || pkg.installerPackage !in TRUSTED_INSTALLERS)

      if (matchedThreat != null || matchedRemoteThreat) {
        val severity = matchedThreat?.let {
          runCatching { ThreatSeverity.valueOf(it.severity) }.getOrDefault(ThreatSeverity.CRITICAL)
        } ?: ThreatSeverity.CRITICAL
        val reason = matchedThreat?.let { "${it.familyName}: ${it.description}" }
          ?: "Matched Firebase Remote Config threat rule (${pkg.packageName})"
        flaggedApps.add(
          FlaggedApp(
            packageName = pkg.packageName,
            appName = pkg.appName,
            versionName = pkg.versionName,
            certSha256 = pkg.certSha256,
            installerPackage = pkg.installerPackage,
            isSideloaded = isSideloaded,
            dangerousPermissions = dangerousPerms,
            riskScore = 95,
            severity = severity,
            reason = reason,
          ),
        )
        continue
      }

      if (!pkg.isSystemApp && dangerousPerms.isNotEmpty()) {
        val score = calculateRiskScore(dangerousPerms, isSideloaded)
        when {
          isSideloaded && dangerousPerms.size >= 3 && score >= 75 -> {
            flaggedApps.add(
              FlaggedApp(
                packageName = pkg.packageName,
                appName = pkg.appName,
                versionName = pkg.versionName,
                certSha256 = pkg.certSha256,
                installerPackage = pkg.installerPackage,
                isSideloaded = true,
                dangerousPermissions = dangerousPerms,
                riskScore = score,
                severity = ThreatSeverity.CRITICAL,
                reason = "Sideloaded package requesting ${dangerousPerms.size} high-privilege permissions (including Accessibility/SMS/Admin).",
              ),
            )
          }
          isSideloaded && dangerousPerms.size >= 3 -> {
            flaggedApps.add(
              FlaggedApp(
                packageName = pkg.packageName,
                appName = pkg.appName,
                versionName = pkg.versionName,
                certSha256 = pkg.certSha256,
                installerPackage = pkg.installerPackage,
                isSideloaded = true,
                dangerousPermissions = dangerousPerms,
                riskScore = score,
                severity = ThreatSeverity.WARNING,
                reason = "Non-store installer (${pkg.installerPackage ?: "sideloaded"}) with ${dangerousPerms.size} high-risk permissions.",
              ),
            )
          }
          dangerousPerms.size >= 4 -> {
            flaggedApps.add(
              FlaggedApp(
                packageName = pkg.packageName,
                appName = pkg.appName,
                versionName = pkg.versionName,
                certSha256 = pkg.certSha256,
                installerPackage = pkg.installerPackage,
                isSideloaded = isSideloaded,
                dangerousPermissions = dangerousPerms,
                riskScore = score,
                severity = ThreatSeverity.INFO,
                reason = "Broad permission footprint (${dangerousPerms.size} sensitive permissions requested).",
              ),
            )
          }
        }
      }
    }

    val sorted = flaggedApps.sortedWith(
      compareByDescending<FlaggedApp> { it.severity.priority }.thenByDescending { it.riskScore },
    )
    val groups = auditPermissionsUseCase(sorted)
    val scannedAt = System.currentTimeMillis()
    val criticalCount = sorted.count { it.severity == ThreatSeverity.CRITICAL }
    val warningCount = sorted.count { it.severity == ThreatSeverity.WARNING }
    val infoCount = sorted.count { it.severity == ThreatSeverity.INFO }

    val logStatus = when {
      criticalCount > 0 -> SecurityLogStatus.CRITICAL
      warningCount > 0 -> SecurityLogStatus.WARNING
      else -> SecurityLogStatus.CLEAN
    }
    val logTitle = when {
      criticalCount > 0 -> "Package Scan Found $criticalCount Critical Alert${if (criticalCount > 1) "s" else ""}"
      warningCount > 0 -> "Package Scan Flagged $warningCount Warning${if (warningCount > 1) "s" else ""}"
      else -> "Full Package Security Scan"
    }
    val logDetail = "${packages.size} packages verified · $criticalCount critical, $warningCount warnings, $infoCount permission advisories"

    securityLogDao.insert(
      SecurityLogEntity(
        title = logTitle,
        detail = logDetail,
        status = logStatus.name,
        timestampMillis = scannedAt,
        packageTag = sorted.firstOrNull()?.packageName,
      ),
    )

    try {
      cloudSyncRepository.uploadSecurityLog(
        title = logTitle,
        detail = logDetail,
        status = logStatus,
        packageTag = sorted.firstOrNull()?.packageName,
        threatsFound = criticalCount + warningCount,
        packagesScanned = packages.size,
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      // Cloud mirror failure should never fail local scan
    }

    SecurityReport(
      scannedAtMillis = scannedAt,
      totalPackagesScanned = packages.size,
      criticalCount = criticalCount,
      warningCount = warningCount,
      infoCount = infoCount,
      flaggedApps = sorted,
      permissionGroups = groups,
    )
  }

  override suspend fun inspectApkUri(uriString: String): ApkInspectionResult =
    withContext(Dispatchers.IO) {
      ensureThreatDbSeeded()
      val threats = threatSignatureDao.getAll()
      val parsed = packageScannerDataSource.parseApkFromUri(uriString)
      val dangerousPerms = parsed.requestedPermissions.filter { perm ->
        HIGH_RISK_PERMISSIONS.any { suffix -> perm.endsWith(suffix) }
      }.distinct()

      val matchedThreat = threats.firstOrNull { sig ->
        (!sig.packageName.isNullOrBlank() && sig.packageName == parsed.packageName) ||
          (!sig.certSha256.isNullOrBlank() &&
            (sig.certSha256.equals(parsed.certSha256, ignoreCase = true) ||
              sig.certSha256.equals(parsed.fileSha256, ignoreCase = true)))
      }

      val (severity, verdict) = when {
        parsed.packageName == null -> ThreatSeverity.WARNING to "Could not parse APK manifest cleanly."
        matchedThreat != null -> ThreatSeverity.CRITICAL to "Matched offline signature: ${matchedThreat.familyName}"
        dangerousPerms.size >= 3 -> ThreatSeverity.WARNING to "Requests ${dangerousPerms.size} high-risk permissions; review carefully before installing."
        else -> ThreatSeverity.INFO to "No offline threat signature match; ${dangerousPerms.size} high-risk permissions detected."
      }

      val logStatus = when (severity) {
        ThreatSeverity.CRITICAL -> SecurityLogStatus.CRITICAL
        ThreatSeverity.WARNING -> SecurityLogStatus.WARNING
        ThreatSeverity.INFO -> SecurityLogStatus.CLEAN
      }
      securityLogDao.insert(
        SecurityLogEntity(
          title = "APK Inspected: ${parsed.fileName}",
          detail = verdict,
          status = logStatus.name,
          timestampMillis = System.currentTimeMillis(),
          packageTag = parsed.packageName ?: parsed.fileName,
        ),
      )

      try {
        cloudSyncRepository.uploadSecurityLog(
          title = "APK Inspected: ${parsed.fileName}",
          detail = verdict,
          status = logStatus,
          packageTag = parsed.packageName ?: parsed.fileName,
          threatsFound = if (severity == ThreatSeverity.INFO) 0 else 1,
          packagesScanned = 1,
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        // Non-fatal cloud sync error
      }

      ApkInspectionResult(
        fileName = parsed.fileName,
        packageName = parsed.packageName,
        appName = parsed.appName,
        certSha256 = parsed.certSha256 ?: parsed.fileSha256,
        dangerousPermissions = dangerousPerms,
        severity = severity,
        verdict = verdict,
      )
    }

  private fun calculateRiskScore(perms: List<String>, isSideloaded: Boolean): Int {
    var score = if (isSideloaded) 30 else 10
    for (perm in perms) {
      score += when {
        perm.endsWith("BIND_ACCESSIBILITY_SERVICE") ||
          perm.endsWith("BIND_DEVICE_ADMIN") ||
          perm.endsWith("REQUEST_INSTALL_PACKAGES") -> 25
        perm.endsWith("READ_SMS") ||
          perm.endsWith("RECEIVE_SMS") ||
          perm.endsWith("SEND_SMS") ||
          perm.endsWith("SYSTEM_ALERT_WINDOW") -> 20
        perm.endsWith("ACCESS_BACKGROUND_LOCATION") ||
          perm.endsWith("READ_CALL_LOG") -> 15
        else -> 10
      }
    }
    return score.coerceIn(0, 99)
  }

  private companion object {
    val TRUSTED_INSTALLERS = setOf(
      "com.android.vending",
      "com.google.android.feedback",
      "com.sec.android.app.samsungapps",
      "com.amazon.venezia",
      "org.fdroid.fdroid",
    )

    val HIGH_RISK_PERMISSIONS = listOf(
      "READ_SMS",
      "RECEIVE_SMS",
      "SEND_SMS",
      "READ_CALL_LOG",
      "CALL_PHONE",
      "BIND_ACCESSIBILITY_SERVICE",
      "SYSTEM_ALERT_WINDOW",
      "REQUEST_INSTALL_PACKAGES",
      "BIND_DEVICE_ADMIN",
      "ACCESS_FINE_LOCATION",
      "ACCESS_BACKGROUND_LOCATION",
      "RECORD_AUDIO",
      "CAMERA",
      "READ_CONTACTS",
      "WRITE_CONTACTS",
      "GET_ACCOUNTS",
    )
  }
}
