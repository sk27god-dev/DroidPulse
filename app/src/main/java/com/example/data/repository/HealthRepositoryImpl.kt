package com.example.data.repository

import android.os.Build
import com.example.data.source.android.AndroidSystemDataSource
import com.example.data.source.sysfs.ThermalZoneReader
import com.example.domain.model.HealthReport
import com.example.domain.repository.HealthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Singleton
class HealthRepositoryImpl @Inject constructor(
  private val androidSystemDataSource: AndroidSystemDataSource,
  private val thermalZoneReader: ThermalZoneReader,
) : HealthRepository {

  // TODO: System crash log inspection (logcat / dropbox) requires android.permission.READ_LOGS,
  // which is signature|privileged and cannot be granted to third-party apps on standard devices.
  // Omitted intentionally to keep DroidPulse honest without root or ADB hacks.

  override fun observeHealthReport(intervalMillis: Long): Flow<HealthReport> = flow {
    while (currentCoroutineContext().isActive) {
      emit(getHealthReportSnapshot())
      delay(intervalMillis)
    }
  }.flowOn(Dispatchers.IO)

  override suspend fun getHealthReportSnapshot(): HealthReport = withContext(Dispatchers.IO) {
    val battery = androidSystemDataSource.readBatterySnapshot()
    val zones = thermalZoneReader.readThermalZones().orEmpty()
    val rootCheck = androidSystemDataSource.readRootCheck()

    HealthReport(
      batteryHealthLabel = battery.healthLabel,
      batteryStatusLabel = battery.statusLabel,
      batteryPercent = battery.percent,
      batteryTempCelsius = battery.tempCelsius,
      batteryVoltageMv = battery.voltageMv,
      thermalZones = zones,
      usingThermalFallback = zones.isEmpty(),
      rootCheck = rootCheck,
      uptimeMillis = androidSystemDataSource.readUptimeMillis(),
      isIgnoringBatteryOptimizations = androidSystemDataSource.isIgnoringBatteryOptimizations(),
      deviceManufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
      deviceModel = Build.MODEL.orEmpty(),
      androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    )
  }
}
