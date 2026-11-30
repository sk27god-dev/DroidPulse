package com.example.domain.repository

import com.example.domain.model.ApkInspectionResult
import com.example.domain.model.AuthUser
import com.example.domain.model.CloudPermissionAuditRecord
import com.example.domain.model.CloudSecurityLogRecord
import com.example.domain.model.CloudTelemetryRecord
import com.example.domain.model.HealthReport
import com.example.domain.model.NetworkDiagnostics
import com.example.domain.model.PermissionAuditReport
import com.example.domain.model.ProcessDetail
import com.example.domain.model.ProcessEntry
import com.example.domain.model.RamSweepResult
import com.example.domain.model.RemoteConfigPolicy
import com.example.domain.model.SecurityLogEntry
import com.example.domain.model.SecurityLogStatus
import com.example.domain.model.SecurityReport
import com.example.domain.model.SpeedTestState
import com.example.domain.model.SyncedDeviceProfile
import com.example.domain.model.SystemSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class UserPreferences(
  val backgroundMonitorEnabled: Boolean = false,
  val dynamicColorEnabled: Boolean = false,
  val darkThemeEnabled: Boolean = false,
  val dataSaverEnabled: Boolean = false,
  val dismissedUsageCard: Boolean = false,
  val dismissedNotificationCard: Boolean = false,
  val dismissedBatteryCard: Boolean = false,
)

interface SystemMonitorRepository {
  fun observeLiveSnapshots(intervalMillis: Long = 2000L): Flow<SystemSnapshot>
  suspend fun getCachedSnapshot(): SystemSnapshot?
  suspend fun collectSingleSnapshot(): SystemSnapshot
  suspend fun persistSnapshot(snapshot: SystemSnapshot)
  fun observeHistorySince(sinceMillis: Long): Flow<List<SystemSnapshot>>
  suspend fun pruneHistoryOlderThan(cutoffMillis: Long)
  suspend fun performCacheSweep(): RamSweepResult
}

interface SecurityRepository {
  suspend fun scanInstalledPackages(): SecurityReport
  suspend fun inspectApkUri(uriString: String): ApkInspectionResult
  suspend fun getThreatDbCount(): Int
  fun observeSecurityLogs(): Flow<List<SecurityLogEntry>>
  suspend fun clearSecurityLogs()
}

interface PermissionAuditRepository {
  suspend fun auditInstalledApps(includeSystemApps: Boolean = true): PermissionAuditReport
}

interface HealthRepository {
  fun observeHealthReport(intervalMillis: Long = 3000L): Flow<HealthReport>
  suspend fun getHealthReportSnapshot(): HealthReport
}

interface NetworkDiagnosticsRepository {
  fun observeNetworkDiagnostics(intervalMillis: Long = 2500L): Flow<NetworkDiagnostics>
  fun runSpeedTest(): Flow<SpeedTestState>
}

interface ProcessRepository {
  suspend fun loadProcesses(): List<ProcessEntry>
  suspend fun getProcessDetail(packageName: String): ProcessDetail?
}

interface PreferencesRepository {
  val preferencesFlow: Flow<UserPreferences>
  suspend fun setBackgroundMonitorEnabled(enabled: Boolean)
  suspend fun setDynamicColorEnabled(enabled: Boolean)
  suspend fun setDarkThemeEnabled(enabled: Boolean)
  suspend fun setDataSaverEnabled(enabled: Boolean)
  suspend fun applySyncedPreferences(preferences: UserPreferences)
  suspend fun dismissUsageCard()
  suspend fun dismissNotificationCard()
  suspend fun dismissBatteryCard()
  suspend fun applySyncedPreferencesLocally(preferences: UserPreferences)
}

interface RemoteConfigRepository {
  val policyFlow: StateFlow<RemoteConfigPolicy>
  suspend fun fetchAndActivate(forceRefresh: Boolean = false): Result<RemoteConfigPolicy>
}

interface CloudSyncRepository {
  fun getCurrentDeviceId(): String
  fun observeDevices(userId: String): Flow<List<SyncedDeviceProfile>>
  fun observePermissionAudits(userId: String): Flow<List<CloudPermissionAuditRecord>>
  fun observeSecurityLogs(userId: String): Flow<List<CloudSecurityLogRecord>>
  fun observeTelemetrySnapshots(userId: String): Flow<List<CloudTelemetryRecord>>
  fun observeSyncedPreferences(userId: String): Flow<UserPreferences?>
  suspend fun upsertUserProfile(user: AuthUser): Result<Unit>
  suspend fun syncPreferences(preferences: UserPreferences): Result<Unit>
  suspend fun upsertCurrentDevice(snapshot: SystemSnapshot): Result<Unit>
  suspend fun uploadPermissionAudit(report: PermissionAuditReport): Result<Unit>
  suspend fun uploadSecurityLog(
    title: String,
    detail: String,
    status: SecurityLogStatus,
    packageTag: String?,
    threatsFound: Int,
    packagesScanned: Int,
  ): Result<Unit>
  suspend fun uploadTelemetrySnapshot(snapshot: SystemSnapshot): Result<Unit>
  suspend fun deletePermissionAudit(auditId: String): Result<Unit>
  suspend fun deleteSecurityLog(logId: String): Result<Unit>
}
