package com.example.data.repository

import android.content.Context
import com.example.data.local.PreferencesDataSource
import com.example.data.local.SnapshotHistoryDao
import com.example.data.local.SnapshotHistoryEntity
import com.example.data.source.android.AndroidSystemDataSource
import com.example.data.source.proc.ProcMemInfoDataSource
import com.example.data.source.proc.ProcStatDataSource
import com.example.data.source.sysfs.CpuFreqReader
import com.example.data.source.sysfs.ThermalZoneReader
import com.example.domain.model.CpuRawTimes
import com.example.domain.model.HealthStatus
import com.example.domain.model.MemoryBreakdown
import com.example.domain.model.NetworkSpeed
import com.example.domain.model.RamSweepResult
import com.example.domain.model.StorageBreakdown
import com.example.domain.model.SystemSnapshot
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.SystemMonitorRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Singleton
class SystemMonitorRepositoryImpl @Inject constructor(
  @ApplicationContext private val context: Context,
  private val procStatDataSource: ProcStatDataSource,
  private val procMemInfoDataSource: ProcMemInfoDataSource,
  private val cpuFreqReader: CpuFreqReader,
  private val thermalZoneReader: ThermalZoneReader,
  private val androidSystemDataSource: AndroidSystemDataSource,
  private val snapshotHistoryDao: SnapshotHistoryDao,
  private val preferencesDataSource: PreferencesDataSource,
  private val remoteConfigRepository: RemoteConfigRepository,
  private val cloudSyncRepository: CloudSyncRepository,
) : SystemMonitorRepository {

  private var prevCpuTimes: CpuRawTimes? = null
  private var prevNetworkSample: Triple<Long, Long, Long>? = null // timeMs, rxBytes, txBytes
  private var lastCloudTelemetrySyncMillis = 0L

  override fun observeLiveSnapshots(intervalMillis: Long): Flow<SystemSnapshot> = flow {
    while (currentCoroutineContext().isActive) {
      runCatching { collectSingleSnapshot() }
        .onSuccess { emit(it) }
      val policy = remoteConfigRepository.policyFlow.value
      val prefs = runCatching { preferencesDataSource.preferencesFlow.first() }.getOrNull()
      val effectiveInterval = if (prefs?.dataSaverEnabled == true) {
        policy.dataSaverPollIntervalMs
      } else {
        policy.telemetryPollIntervalMs.coerceAtLeast(1000L)
      }
      delay(effectiveInterval)
    }
  }.flowOn(Dispatchers.IO)

  override suspend fun getCachedSnapshot(): SystemSnapshot? = withContext(Dispatchers.IO) {
    runCatching {
      preferencesDataSource.readLastSnapshot() ?: snapshotHistoryDao.getLatest()?.toDomain()
    }.getOrNull()
  }

  override suspend fun collectSingleSnapshot(): SystemSnapshot = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val (cpuPercent, cpuSource) = sampleCpuUsage()
    val coreFreqs = cpuFreqReader.readCoreFrequencies().orEmpty()
    val memory = readCombinedMemory()
    val storage = androidSystemDataSource.readStorageBreakdown(includeTopApps = false)
    val network = sampleNetworkSpeed(now)
    val battery = androidSystemDataSource.readBatterySnapshot()
    val thermalZones = thermalZoneReader.readThermalZones()
    val maxThermal = thermalZones?.maxOfOrNull { it.tempCelsius } ?: battery.tempCelsius

    val healthStatus = computeHealthStatus(
      tempCelsius = maxThermal,
      ramUsedPercent = memory.usedPercent,
      storageUsedPercent = storage.usedPercent,
    )

    val snapshot = SystemSnapshot(
      timestampMillis = now,
      cpuPercent = cpuPercent,
      cpuSource = cpuSource,
      coreFrequencies = coreFreqs,
      memory = memory,
      storage = storage,
      network = network,
      batteryTempCelsius = battery.tempCelsius,
      batteryPercent = battery.percent,
      healthStatus = healthStatus,
      isFromCache = false,
    )

    preferencesDataSource.saveLastSnapshot(snapshot)
    snapshot
  }

  override suspend fun persistSnapshot(snapshot: SystemSnapshot) = withContext(Dispatchers.IO) {
    snapshotHistoryDao.insert(
      SnapshotHistoryEntity(
        timestampMillis = snapshot.timestampMillis,
        cpuPercent = snapshot.cpuPercent,
        ramUsedPercent = snapshot.memory.usedPercent,
        ramUsedBytes = snapshot.memory.usedBytes,
        ramTotalBytes = snapshot.memory.totalBytes,
        storageUsedPercent = snapshot.storage.usedPercent,
        networkRxKbps = snapshot.network.rxKbps,
        networkTxKbps = snapshot.network.txKbps,
        batteryTempCelsius = snapshot.batteryTempCelsius,
        batteryPercent = snapshot.batteryPercent,
      ),
    )

    val policy = remoteConfigRepository.policyFlow.value
    val now = System.currentTimeMillis()
    if (policy.autoSyncTelemetryEnabled && now - lastCloudTelemetrySyncMillis >= 120_000L) {
      lastCloudTelemetrySyncMillis = now
      try {
        cloudSyncRepository.upsertCurrentDevice(snapshot)
        cloudSyncRepository.uploadTelemetrySnapshot(snapshot)
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        // Non-fatal cloud telemetry sync failure
      }
    }
  }

  override fun observeHistorySince(sinceMillis: Long): Flow<List<SystemSnapshot>> =
    snapshotHistoryDao.observeSince(sinceMillis).map { entities ->
      entities.map { it.toDomain() }
    }

  override suspend fun pruneHistoryOlderThan(cutoffMillis: Long) = withContext(Dispatchers.IO) {
    snapshotHistoryDao.deleteOlderThan(cutoffMillis)
  }

  override suspend fun performCacheSweep(): RamSweepResult = withContext(Dispatchers.IO) {
    var reclaimedBytes = 0L
    var filesRemoved = 0

    fun sweepDir(dir: File?) {
      if (dir == null || !dir.exists()) return
      dir.listFiles()?.forEach { child ->
        if (child.isDirectory) {
          sweepDir(child)
          if (child.listFiles().isNullOrEmpty()) {
            child.delete()
          }
        } else {
          val len = child.length().coerceAtLeast(0L)
          if (child.delete()) {
            reclaimedBytes += len
            filesRemoved++
          }
        }
      }
    }

    runCatching { sweepDir(context.cacheDir) }
    runCatching { sweepDir(context.codeCacheDir) }
    runCatching { Runtime.getRuntime().gc() }

    val summary = if (filesRemoved > 0) {
      "Purged $filesRemoved temporary cache files from DroidPulse. Use System Storage for other apps."
    } else {
      "DroidPulse cache is already clean. Open Android Storage Settings to clear caches for other installed apps."
    }

    RamSweepResult(
      reclaimedBytes = reclaimedBytes,
      filesRemoved = filesRemoved,
      timestampMillis = System.currentTimeMillis(),
      summaryMessage = summary,
    )
  }

  private suspend fun sampleCpuUsage(): Pair<Float?, String> {
    val current = procStatDataSource.readRawCpuTimes()
    if (current != null) {
      var previous = prevCpuTimes
      if (previous == null) {
        delay(200L)
        val second = procStatDataSource.readRawCpuTimes()
        if (second != null) {
          previous = current
          prevCpuTimes = second
          return computeCpuDelta(previous, second) to "/proc/stat"
        }
      } else {
        prevCpuTimes = current
        return computeCpuDelta(previous, current) to "/proc/stat"
      }
    }

    val activeApps = androidSystemDataSource.readUsageStatsActiveAppsCount()
    return if (activeApps != null) {
      null to "UsageStats ($activeApps recent apps; /proc/stat restricted)"
    } else {
      null to "Restricted by Android SELinux"
    }
  }

  private fun computeCpuDelta(prev: CpuRawTimes, curr: CpuRawTimes): Float {
    val totalDelta = (curr.cpuTotal - prev.cpuTotal).coerceAtLeast(0L)
    val idleDelta = (curr.cpuIdle - prev.cpuIdle).coerceAtLeast(0L)
    if (totalDelta <= 0L) return 0f
    val busy = (totalDelta - idleDelta).coerceAtLeast(0L)
    return ((busy.toDouble() / totalDelta.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
  }

  private fun readCombinedMemory(): MemoryBreakdown {
    val activityMem = androidSystemDataSource.readActivityMemoryInfo()
    val procMem = procMemInfoDataSource.readMemoryBreakdown()
    return if (procMem != null) {
      MemoryBreakdown(
        totalBytes = activityMem.totalBytes.coerceAtLeast(procMem.totalBytes),
        availableBytes = activityMem.availableBytes.coerceAtMost(procMem.totalBytes),
        cachedBytes = procMem.cachedBytes,
        swapTotalBytes = procMem.swapTotalBytes,
        swapFreeBytes = procMem.swapFreeBytes,
        sourceLabel = "ActivityManager + /proc/meminfo",
      )
    } else {
      activityMem
    }
  }

  private fun sampleNetworkSpeed(nowMillis: Long): NetworkSpeed {
    val (rxBytes, txBytes) = androidSystemDataSource.readTotalNetworkBytes()
    val prev = prevNetworkSample
    prevNetworkSample = Triple(nowMillis, rxBytes, txBytes)
    if (prev == null) {
      return NetworkSpeed(rxKbps = 0.0, txKbps = 0.0, totalRxBytes = rxBytes, totalTxBytes = txBytes)
    }
    val elapsedSec = ((nowMillis - prev.first).coerceAtLeast(1L)) / 1000.0
    val rxDelta = (rxBytes - prev.second).coerceAtLeast(0L)
    val txDelta = (txBytes - prev.third).coerceAtLeast(0L)
    val rxKbps = (rxDelta / 1024.0) / elapsedSec
    val txKbps = (txDelta / 1024.0) / elapsedSec
    return NetworkSpeed(
      rxKbps = rxKbps,
      txKbps = txKbps,
      totalRxBytes = rxBytes,
      totalTxBytes = txBytes,
    )
  }

  private fun computeHealthStatus(
    tempCelsius: Float?,
    ramUsedPercent: Float,
    storageUsedPercent: Float,
  ): HealthStatus {
    return when {
      (tempCelsius != null && tempCelsius >= 48f) || storageUsedPercent >= 96f -> HealthStatus.CRITICAL
      (tempCelsius != null && tempCelsius >= 42f) || ramUsedPercent >= 92f -> HealthStatus.ELEVATED
      (tempCelsius != null && tempCelsius >= 37f) || ramUsedPercent >= 82f -> HealthStatus.WARM
      else -> HealthStatus.OPTIMAL
    }
  }

  private fun SnapshotHistoryEntity.toDomain(): SystemSnapshot = SystemSnapshot(
    timestampMillis = timestampMillis,
    cpuPercent = cpuPercent,
    cpuSource = "Cached",
    coreFrequencies = emptyList(),
    memory = MemoryBreakdown(
      totalBytes = ramTotalBytes,
      availableBytes = (ramTotalBytes - ramUsedBytes).coerceAtLeast(0L),
      cachedBytes = 0L,
      swapTotalBytes = 0L,
      swapFreeBytes = 0L,
      sourceLabel = "History Cache",
    ),
    storage = StorageBreakdown(
      totalBytes = 100L,
      availableBytes = (100f - storageUsedPercent).toLong().coerceAtLeast(0L),
      usedBytes = storageUsedPercent.toLong().coerceAtLeast(0L),
    ),
    network = NetworkSpeed(
      rxKbps = networkRxKbps,
      txKbps = networkTxKbps,
      totalRxBytes = 0L,
      totalTxBytes = 0L,
    ),
    batteryTempCelsius = batteryTempCelsius,
    batteryPercent = batteryPercent,
    healthStatus = HealthStatus.OPTIMAL,
    isFromCache = true,
  )
}
