package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.CoreFreq
import com.example.domain.model.HealthStatus
import com.example.domain.model.MemoryBreakdown
import com.example.domain.model.NetworkSpeed
import com.example.domain.model.StorageBreakdown
import com.example.domain.model.SystemSnapshot
import com.example.domain.repository.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "droidpulse_prefs")

@Serializable
private data class CachedSnapshotDto(
  val timestampMillis: Long,
  val cpuPercent: Float?,
  val cpuSource: String,
  val ramTotalBytes: Long,
  val ramAvailableBytes: Long,
  val ramCachedBytes: Long,
  val swapTotalBytes: Long,
  val swapFreeBytes: Long,
  val ramSourceLabel: String,
  val storageTotalBytes: Long,
  val storageAvailableBytes: Long,
  val storageUsedBytes: Long,
  val rxKbps: Double,
  val txKbps: Double,
  val totalRxBytes: Long,
  val totalTxBytes: Long,
  val batteryTempCelsius: Float?,
  val batteryPercent: Int,
  val healthStatus: String,
)

@Singleton
class PreferencesDataSource @Inject constructor(
  @ApplicationContext private val context: Context,
) {
  private val json = Json { ignoreUnknownKeys = true }

  private object Keys {
    val BG_MONITOR_ENABLED = booleanPreferencesKey("bg_monitor_enabled")
    val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
    val DARK_THEME_ENABLED = booleanPreferencesKey("dark_theme_enabled")
    val DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
    val DISMISSED_USAGE_CARD = booleanPreferencesKey("dismissed_usage_card")
    val DISMISSED_NOTIFICATION_CARD = booleanPreferencesKey("dismissed_notification_card")
    val DISMISSED_BATTERY_CARD = booleanPreferencesKey("dismissed_battery_card")
    val LAST_CACHED_SNAPSHOT = stringPreferencesKey("last_cached_snapshot")
  }

  val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
    UserPreferences(
      backgroundMonitorEnabled = prefs[Keys.BG_MONITOR_ENABLED] ?: false,
      dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
      darkThemeEnabled = prefs[Keys.DARK_THEME_ENABLED] ?: false,
      dataSaverEnabled = prefs[Keys.DATA_SAVER_ENABLED] ?: false,
      dismissedUsageCard = prefs[Keys.DISMISSED_USAGE_CARD] ?: false,
      dismissedNotificationCard = prefs[Keys.DISMISSED_NOTIFICATION_CARD] ?: false,
      dismissedBatteryCard = prefs[Keys.DISMISSED_BATTERY_CARD] ?: false,
    )
  }

  suspend fun setBackgroundMonitorEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BG_MONITOR_ENABLED] = enabled }
  }

  suspend fun setDynamicColorEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
  }

  suspend fun setDarkThemeEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DARK_THEME_ENABLED] = enabled }
  }

  suspend fun setDataSaverEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DATA_SAVER_ENABLED] = enabled }
  }

  suspend fun dismissUsageCard() {
    context.dataStore.edit { it[Keys.DISMISSED_USAGE_CARD] = true }
  }

  suspend fun dismissNotificationCard() {
    context.dataStore.edit { it[Keys.DISMISSED_NOTIFICATION_CARD] = true }
  }

  suspend fun dismissBatteryCard() {
    context.dataStore.edit { it[Keys.DISMISSED_BATTERY_CARD] = true }
  }

  suspend fun saveLastSnapshot(snapshot: SystemSnapshot) {
    val dto = CachedSnapshotDto(
      timestampMillis = snapshot.timestampMillis,
      cpuPercent = snapshot.cpuPercent,
      cpuSource = snapshot.cpuSource,
      ramTotalBytes = snapshot.memory.totalBytes,
      ramAvailableBytes = snapshot.memory.availableBytes,
      ramCachedBytes = snapshot.memory.cachedBytes,
      swapTotalBytes = snapshot.memory.swapTotalBytes,
      swapFreeBytes = snapshot.memory.swapFreeBytes,
      ramSourceLabel = snapshot.memory.sourceLabel,
      storageTotalBytes = snapshot.storage.totalBytes,
      storageAvailableBytes = snapshot.storage.availableBytes,
      storageUsedBytes = snapshot.storage.usedBytes,
      rxKbps = snapshot.network.rxKbps,
      txKbps = snapshot.network.txKbps,
      totalRxBytes = snapshot.network.totalRxBytes,
      totalTxBytes = snapshot.network.totalTxBytes,
      batteryTempCelsius = snapshot.batteryTempCelsius,
      batteryPercent = snapshot.batteryPercent,
      healthStatus = snapshot.healthStatus.name,
    )
    runCatching {
      val encoded = json.encodeToString(dto)
      context.dataStore.edit { it[Keys.LAST_CACHED_SNAPSHOT] = encoded }
    }
  }

  suspend fun readLastSnapshot(): SystemSnapshot? {
    return runCatching {
      val raw = context.dataStore.data.first()[Keys.LAST_CACHED_SNAPSHOT] ?: return null
      val dto = json.decodeFromString<CachedSnapshotDto>(raw)
      SystemSnapshot(
        timestampMillis = dto.timestampMillis,
        cpuPercent = dto.cpuPercent,
        cpuSource = dto.cpuSource,
        coreFrequencies = emptyList<CoreFreq>(),
        memory = MemoryBreakdown(
          totalBytes = dto.ramTotalBytes,
          availableBytes = dto.ramAvailableBytes,
          cachedBytes = dto.ramCachedBytes,
          swapTotalBytes = dto.swapTotalBytes,
          swapFreeBytes = dto.swapFreeBytes,
          sourceLabel = dto.ramSourceLabel,
        ),
        storage = StorageBreakdown(
          totalBytes = dto.storageTotalBytes,
          availableBytes = dto.storageAvailableBytes,
          usedBytes = dto.storageUsedBytes,
        ),
        network = NetworkSpeed(
          rxKbps = dto.rxKbps,
          txKbps = dto.txKbps,
          totalRxBytes = dto.totalRxBytes,
          totalTxBytes = dto.totalTxBytes,
        ),
        batteryTempCelsius = dto.batteryTempCelsius,
        batteryPercent = dto.batteryPercent,
        healthStatus = runCatching { HealthStatus.valueOf(dto.healthStatus) }.getOrDefault(HealthStatus.OPTIMAL),
        isFromCache = true,
      )
    }.getOrNull()
  }
}
