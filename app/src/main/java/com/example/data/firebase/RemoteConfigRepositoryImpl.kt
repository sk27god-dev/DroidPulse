package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.domain.model.BannerSeverity
import com.example.domain.model.RemoteConfigPolicy
import com.example.domain.model.RemoteConfigSource
import com.example.domain.repository.RemoteConfigRepository
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await

@Singleton
class RemoteConfigRepositoryImpl @Inject constructor(
  @ApplicationContext private val context: Context,
) : RemoteConfigRepository {

  private val _policyFlow = MutableStateFlow(RemoteConfigPolicy())
  override val policyFlow: StateFlow<RemoteConfigPolicy> = _policyFlow.asStateFlow()

  private var remoteConfig: FirebaseRemoteConfig? = null
  private var listenerRegistered = false

  init {
    initializeIfAvailable()
  }

  private fun initializeIfAvailable(): FirebaseRemoteConfig? {
    remoteConfig?.let { return it }
    return try {
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
      if (FirebaseApp.getApps(context).isEmpty()) {
        return null
      }
      val instance = Firebase.remoteConfig
      val settings = remoteConfigSettings {
        minimumFetchIntervalInSeconds = DEFAULT_MIN_FETCH_INTERVAL_SECONDS
      }
      instance.setConfigSettingsAsync(settings)
      instance.setDefaultsAsync(DEFAULT_CONFIG_MAP)
      remoteConfig = instance
      registerRealtimeListener(instance)
      _policyFlow.update { readPolicyFrom(instance) }
      instance
    } catch (e: Throwable) {
      Log.w(TAG, "Remote Config initialization deferred (using safe defaults): ${e.message}")
      null
    }
  }

  private fun registerRealtimeListener(instance: FirebaseRemoteConfig) {
    if (listenerRegistered) return
    listenerRegistered = true
    runCatching {
      instance.addOnConfigUpdateListener(
        object : ConfigUpdateListener {
          override fun onUpdate(configUpdate: ConfigUpdate) {
            instance.activate().addOnSuccessListener {
              _policyFlow.update { readPolicyFrom(instance) }
            }
          }

          override fun onError(error: FirebaseRemoteConfigException) {
            Log.w(TAG, "Remote Config realtime listener error: ${error.message}")
          }
        },
      )
    }
  }

  override suspend fun fetchAndActivate(forceRefresh: Boolean): Result<RemoteConfigPolicy> {
    return try {
      val instance = initializeIfAvailable()
        ?: return Result.success(_policyFlow.value)

      if (forceRefresh) {
        val freshSettings = remoteConfigSettings {
          minimumFetchIntervalInSeconds = 0L
        }
        instance.setConfigSettingsAsync(freshSettings).await()
      }

      instance.fetchAndActivate().await()

      if (forceRefresh) {
        val normalSettings = remoteConfigSettings {
          minimumFetchIntervalInSeconds = DEFAULT_MIN_FETCH_INTERVAL_SECONDS
        }
        instance.setConfigSettingsAsync(normalSettings)
      }

      val updated = readPolicyFrom(instance)
      _policyFlow.update { updated }
      Result.success(updated)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Log.w(TAG, "Remote Config fetch failed; retaining active defaults: ${e.message}")
      Result.failure(e)
    }
  }

  private fun readPolicyFrom(rc: FirebaseRemoteConfig): RemoteConfigPolicy {
    val critical = rc.getLong(KEY_RISK_THRESHOLD_CRITICAL).toInt().coerceIn(50, 95)
    val high = rc.getLong(KEY_RISK_THRESHOLD_HIGH).toInt().coerceIn(25, critical - 5)
    val moderate = rc.getLong(KEY_RISK_THRESHOLD_MODERATE).toInt().coerceIn(5, high - 5)
    val sideloadBonus = rc.getLong(KEY_RISK_SIDELOAD_BONUS).toInt().coerceIn(0, 40)

    val extraThreats = rc.getString(KEY_EXTRA_THREAT_PACKAGES_CSV)
      .split(',')
      .map { it.trim() }
      .filter { it.isNotEmpty() && it.length <= 160 }
      .toSet()

    val pollMs = rc.getLong(KEY_TELEMETRY_POLL_INTERVAL_MS).coerceIn(1000L, 15000L)
    val saverMs = rc.getLong(KEY_DATA_SAVER_POLL_INTERVAL_MS).coerceIn(2000L, 30000L)
    val retentionDays = rc.getLong(KEY_HISTORY_RETENTION_DAYS).toInt().coerceIn(1, 30)

    val info = rc.info
    val source = if (info.lastFetchStatus == FirebaseRemoteConfig.LAST_FETCH_STATUS_SUCCESS &&
      info.fetchTimeMillis > 0L
    ) {
      RemoteConfigSource.REMOTE
    } else {
      RemoteConfigSource.DEFAULT
    }

    return RemoteConfigPolicy(
      riskThresholdCritical = critical,
      riskThresholdHigh = high,
      riskThresholdModerate = moderate,
      riskSideloadBonus = sideloadBonus,
      extraThreatPackages = extraThreats,
      weightSmsCallLog = rc.getLong(KEY_WEIGHT_SMS_CALL_LOG).toInt().coerceIn(5, 60),
      weightBackgroundLocation = rc.getLong(KEY_WEIGHT_BG_LOCATION).toInt().coerceIn(5, 60),
      weightCameraMic = rc.getLong(KEY_WEIGHT_CAMERA_MIC).toInt().coerceIn(5, 50),
      weightContactsCalendar = rc.getLong(KEY_WEIGHT_CONTACTS_CALENDAR).toInt().coerceIn(5, 50),
      weightPhoneIdentity = rc.getLong(KEY_WEIGHT_PHONE_IDENTITY).toInt().coerceIn(5, 50),
      weightStorageMedia = rc.getLong(KEY_WEIGHT_STORAGE_MEDIA).toInt().coerceIn(5, 50),
      telemetryPollIntervalMs = pollMs,
      dataSaverPollIntervalMs = saverMs,
      historyRetentionDays = retentionDays,
      autoSyncTelemetryEnabled = rc.getBoolean(KEY_AUTO_SYNC_TELEMETRY),
      maintenanceBannerEnabled = rc.getBoolean(KEY_BANNER_ENABLED),
      maintenanceBannerTitle = rc.getString(KEY_BANNER_TITLE).trim().take(120),
      maintenanceBannerMessage = rc.getString(KEY_BANNER_MESSAGE).trim().take(320),
      maintenanceBannerSeverity = BannerSeverity.fromKey(rc.getString(KEY_BANNER_SEVERITY)),
      featureApkScannerEnabled = rc.getBoolean(KEY_FEATURE_APK_SCANNER),
      featureSpeedTestEnabled = rc.getBoolean(KEY_FEATURE_SPEED_TEST),
      source = source,
      lastFetchedMillis = info.fetchTimeMillis.coerceAtLeast(0L),
    )
  }

  companion object {
    private const val TAG = "RemoteConfigRepo"
    private const val DEFAULT_MIN_FETCH_INTERVAL_SECONDS = 1800L

    const val KEY_RISK_THRESHOLD_CRITICAL = "risk_threshold_critical"
    const val KEY_RISK_THRESHOLD_HIGH = "risk_threshold_high"
    const val KEY_RISK_THRESHOLD_MODERATE = "risk_threshold_moderate"
    const val KEY_RISK_SIDELOAD_BONUS = "risk_sideload_bonus"
    const val KEY_EXTRA_THREAT_PACKAGES_CSV = "extra_threat_packages_csv"

    const val KEY_WEIGHT_SMS_CALL_LOG = "weight_sms_call_log"
    const val KEY_WEIGHT_BG_LOCATION = "weight_background_location"
    const val KEY_WEIGHT_CAMERA_MIC = "weight_camera_mic"
    const val KEY_WEIGHT_CONTACTS_CALENDAR = "weight_contacts_calendar"
    const val KEY_WEIGHT_PHONE_IDENTITY = "weight_phone_identity"
    const val KEY_WEIGHT_STORAGE_MEDIA = "weight_storage_media"

    const val KEY_TELEMETRY_POLL_INTERVAL_MS = "telemetry_poll_interval_ms"
    const val KEY_DATA_SAVER_POLL_INTERVAL_MS = "data_saver_poll_interval_ms"
    const val KEY_HISTORY_RETENTION_DAYS = "history_retention_days"
    const val KEY_AUTO_SYNC_TELEMETRY = "auto_sync_telemetry_enabled"

    const val KEY_BANNER_ENABLED = "maintenance_banner_enabled"
    const val KEY_BANNER_TITLE = "maintenance_banner_title"
    const val KEY_BANNER_MESSAGE = "maintenance_banner_message"
    const val KEY_BANNER_SEVERITY = "maintenance_banner_severity"
    const val KEY_FEATURE_APK_SCANNER = "feature_apk_scanner_enabled"
    const val KEY_FEATURE_SPEED_TEST = "feature_speed_test_enabled"

    val DEFAULT_CONFIG_MAP: Map<String, Any> = mapOf(
      KEY_RISK_THRESHOLD_CRITICAL to 70L,
      KEY_RISK_THRESHOLD_HIGH to 42L,
      KEY_RISK_THRESHOLD_MODERATE to 20L,
      KEY_RISK_SIDELOAD_BONUS to 14L,
      KEY_EXTRA_THREAT_PACKAGES_CSV to "",
      KEY_WEIGHT_SMS_CALL_LOG to 30L,
      KEY_WEIGHT_BG_LOCATION to 28L,
      KEY_WEIGHT_CAMERA_MIC to 22L,
      KEY_WEIGHT_CONTACTS_CALENDAR to 18L,
      KEY_WEIGHT_PHONE_IDENTITY to 15L,
      KEY_WEIGHT_STORAGE_MEDIA to 14L,
      KEY_TELEMETRY_POLL_INTERVAL_MS to 2000L,
      KEY_DATA_SAVER_POLL_INTERVAL_MS to 5000L,
      KEY_HISTORY_RETENTION_DAYS to 7L,
      KEY_AUTO_SYNC_TELEMETRY to true,
      KEY_BANNER_ENABLED to false,
      KEY_BANNER_TITLE to "",
      KEY_BANNER_MESSAGE to "",
      KEY_BANNER_SEVERITY to "info",
      KEY_FEATURE_APK_SCANNER to true,
      KEY_FEATURE_SPEED_TEST to true,
    )
  }
}
