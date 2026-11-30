package com.example.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.SystemMonitorRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

@HiltWorker
class SnapshotSyncWorker @AssistedInject constructor(
  @Assisted appContext: Context,
  @Assisted params: WorkerParameters,
  private val systemMonitorRepository: SystemMonitorRepository,
  private val remoteConfigRepository: RemoteConfigRepository,
  private val cloudSyncRepository: CloudSyncRepository,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    return try {
      val snapshot = systemMonitorRepository.collectSingleSnapshot()
      systemMonitorRepository.persistSnapshot(snapshot)
      val policy = remoteConfigRepository.policyFlow.value
      val retentionMillis = policy.historyRetentionDays.coerceIn(1, 30).toLong() * DAY_MILLIS
      systemMonitorRepository.pruneHistoryOlderThan(System.currentTimeMillis() - retentionMillis)
      if (policy.autoSyncTelemetryEnabled) {
        cloudSyncRepository.upsertCurrentDevice(snapshot)
        cloudSyncRepository.uploadTelemetrySnapshot(snapshot)
      }
      Result.success()
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      Result.retry()
    }
  }

  companion object {
    const val WORK_NAME = "droidpulse_periodic_snapshot"
    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
  }
}

@Singleton
class MonitorServiceController @Inject constructor(
  @ApplicationContext private val context: Context,
  private val preferencesRepository: PreferencesRepository,
) {
  suspend fun setMonitoringEnabled(enabled: Boolean) {
    preferencesRepository.setBackgroundMonitorEnabled(enabled)
    val intent = Intent(context, MonitorForegroundService::class.java)
    if (enabled) {
      runCatching { ContextCompat.startForegroundService(context, intent) }
      val request = PeriodicWorkRequestBuilder<SnapshotSyncWorker>(15, TimeUnit.MINUTES)
        .build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        SnapshotSyncWorker.WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    } else {
      context.stopService(intent)
      WorkManager.getInstance(context).cancelUniqueWork(SnapshotSyncWorker.WORK_NAME)
    }
  }
}
