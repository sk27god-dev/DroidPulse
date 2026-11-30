package com.example.data.repository

import com.example.data.local.SecurityLogDao
import com.example.data.local.SecurityLogEntity
import com.example.data.source.pkg.PermissionAuditDataSource
import com.example.domain.model.PermissionAuditReport
import com.example.domain.model.SecurityLogStatus
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.PermissionAuditRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.usecase.ClassifyPermissionRiskUseCase
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class PermissionAuditRepositoryImpl @Inject constructor(
  private val permissionAuditDataSource: PermissionAuditDataSource,
  private val classifyPermissionRiskUseCase: ClassifyPermissionRiskUseCase,
  private val securityLogDao: SecurityLogDao,
  private val remoteConfigRepository: RemoteConfigRepository,
  private val cloudSyncRepository: CloudSyncRepository,
) : PermissionAuditRepository {

  override suspend fun auditInstalledApps(includeSystemApps: Boolean): PermissionAuditReport =
    withContext(Dispatchers.IO) {
      val scanned = permissionAuditDataSource.scanInstalledAppPermissions(
        includeSystemApps = includeSystemApps,
      )
      val policy = remoteConfigRepository.policyFlow.value
      val report = classifyPermissionRiskUseCase.buildReport(
        scannedApps = scanned,
        scannedAtMillis = System.currentTimeMillis(),
        policy = policy,
      )

      try {
        val status = when {
          report.criticalRiskCount > 0 -> SecurityLogStatus.CRITICAL
          report.highRiskCount > 0 -> SecurityLogStatus.WARNING
          else -> SecurityLogStatus.CLEAN
        }
        val detailText =
          "${report.appsWithDangerousPermissions} of ${report.totalInstalledApps} apps hold Dangerous permissions (${report.criticalRiskCount} critical, ${report.highRiskCount} high risk)"
        securityLogDao.insert(
          SecurityLogEntity(
            title = "Permission Audit Completed",
            detail = detailText,
            status = status.name,
            timestampMillis = report.scannedAtMillis,
            packageTag = report.auditedApps.firstOrNull()?.packageName,
          ),
        )
        cloudSyncRepository.uploadPermissionAudit(report)
        cloudSyncRepository.uploadSecurityLog(
          title = "Permission Audit Completed",
          detail = detailText,
          status = status,
          packageTag = report.auditedApps.firstOrNull()?.packageName,
          threatsFound = report.criticalRiskCount + report.highRiskCount,
          packagesScanned = report.totalInstalledApps,
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        // Logging or cloud sync failure should never fail the local permission audit report
      }

      report
    }
}
