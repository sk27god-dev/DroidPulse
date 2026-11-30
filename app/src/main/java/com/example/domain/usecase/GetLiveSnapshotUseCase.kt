package com.example.domain.usecase

import com.example.domain.model.CoreFreq
import com.example.domain.model.HealthStatus
import com.example.domain.model.MemoryBreakdown
import com.example.domain.model.StorageBreakdown
import com.example.domain.model.SystemSnapshot
import com.example.domain.repository.SystemMonitorRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

data class DashboardState(
  val cpuPercent: Float? = null,
  val cpuSource: String = "Sampling...",
  val coreFrequencies: List<CoreFreq> = emptyList(),
  val memory: MemoryBreakdown = MemoryBreakdown(0L, 0L, 0L, 0L, 0L, "Initializing"),
  val storage: StorageBreakdown = StorageBreakdown(0L, 0L, 0L),
  val ramUsedPercent: Float = 0f,
  val ramUsedBytes: Long = 0L,
  val ramTotalBytes: Long = 0L,
  val ramCachedBytes: Long = 0L,
  val swapTotalBytes: Long = 0L,
  val swapUsedBytes: Long = 0L,
  val storageUsedPercent: Float = 0f,
  val storageUsedBytes: Long = 0L,
  val storageTotalBytes: Long = 0L,
  val networkRxKbps: Double = 0.0,
  val networkTxKbps: Double = 0.0,
  val batteryTempCelsius: Float? = null,
  val batteryPercent: Int = 0,
  val healthStatus: HealthStatus = HealthStatus.OPTIMAL,
  val isFromCache: Boolean = true,
  val lastUpdatedMillis: Long = 0L,
)

class GetLiveSnapshotUseCase @Inject constructor(
  private val repository: SystemMonitorRepository,
) {
  operator fun invoke(intervalMillis: Long = 2000L): Flow<DashboardState> = flow {
    runCatching { repository.getCachedSnapshot() }.getOrNull()?.let { cached ->
      emit(cached.toDashboardState())
    }
    repository.observeLiveSnapshots(intervalMillis)
      .map { it.toDashboardState() }
      .catch { /* Preserve latest emitted state if a telemetry loop fails */ }
      .collect { emit(it) }
  }

  private fun SystemSnapshot.toDashboardState(): DashboardState = DashboardState(
    cpuPercent = cpuPercent,
    cpuSource = cpuSource,
    coreFrequencies = coreFrequencies,
    memory = memory,
    storage = storage,
    ramUsedPercent = memory.usedPercent,
    ramUsedBytes = memory.usedBytes,
    ramTotalBytes = memory.totalBytes,
    ramCachedBytes = memory.cachedBytes,
    swapTotalBytes = memory.swapTotalBytes,
    swapUsedBytes = memory.swapUsedBytes,
    storageUsedPercent = storage.usedPercent,
    storageUsedBytes = storage.usedBytes,
    storageTotalBytes = storage.totalBytes,
    networkRxKbps = network.rxKbps,
    networkTxKbps = network.txKbps,
    batteryTempCelsius = batteryTempCelsius,
    batteryPercent = batteryPercent,
    healthStatus = healthStatus,
    isFromCache = isFromCache,
    lastUpdatedMillis = timestampMillis,
  )
}
