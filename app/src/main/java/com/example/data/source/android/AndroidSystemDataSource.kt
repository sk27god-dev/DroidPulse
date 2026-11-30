package com.example.data.source.android

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.os.storage.StorageManager
import com.example.domain.model.AppStorageInfo
import com.example.domain.model.MemoryBreakdown
import com.example.domain.model.RootCheckResult
import com.example.domain.model.StorageBreakdown
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class BatterySnapshot(
  val percent: Int,
  val tempCelsius: Float?,
  val voltageMv: Int?,
  val healthLabel: String,
  val statusLabel: String,
)

@Singleton
class AndroidSystemDataSource @Inject constructor(
  @ApplicationContext private val context: Context,
) {

  fun readActivityMemoryInfo(): MemoryBreakdown {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    activityManager?.getMemoryInfo(memInfo)
    return MemoryBreakdown(
      totalBytes = memInfo.totalMem.coerceAtLeast(1L),
      availableBytes = memInfo.availMem.coerceAtLeast(0L),
      cachedBytes = 0L,
      swapTotalBytes = 0L,
      swapFreeBytes = 0L,
      sourceLabel = "ActivityManager",
    )
  }

  fun readStorageBreakdown(includeTopApps: Boolean = false): StorageBreakdown {
    return try {
      val dataPath = Environment.getDataDirectory()
      val statFs = StatFs(dataPath.path)
      val total = statFs.totalBytes
      val available = statFs.availableBytes
      val used = (total - available).coerceAtLeast(0L)
      val topApps = if (includeTopApps) readTopAppStorageUsage() else emptyList()
      StorageBreakdown(
        totalBytes = total,
        availableBytes = available,
        usedBytes = used,
        topAppUsage = topApps,
      )
    } catch (_: Throwable) {
      StorageBreakdown(totalBytes = 0L, availableBytes = 0L, usedBytes = 0L)
    }
  }

  private fun readTopAppStorageUsage(): List<AppStorageInfo> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !hasUsageStatsPermission()) {
      return emptyList()
    }
    return try {
      val storageStatsManager =
        context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
          ?: return emptyList()
      val pm = context.packageManager
      val userHandle = Process.myUserHandle()
      val apps = pm.getInstalledApplications(0).take(40)
      apps.mapNotNull { appInfo ->
        runCatching {
          val stats = storageStatsManager.queryStatsForPackage(
            StorageManager.UUID_DEFAULT,
            appInfo.packageName,
            userHandle,
          )
          val totalBytes = stats.appBytes + stats.dataBytes + stats.cacheBytes
          val label = pm.getApplicationLabel(appInfo).toString()
          AppStorageInfo(
            packageName = appInfo.packageName,
            appName = label,
            totalBytes = totalBytes,
          )
        }.getOrNull()
      }
        .sortedByDescending { it.totalBytes }
        .take(5)
    } catch (_: Throwable) {
      emptyList()
    }
  }

  fun readTotalNetworkBytes(): Pair<Long, Long> {
    val rx = TrafficStats.getTotalRxBytes().let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0L else it }
    val tx = TrafficStats.getTotalTxBytes().let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0L else it }
    return rx to tx
  }

  fun readBatterySnapshot(): BatterySnapshot {
    val intent = try {
      context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    } catch (_: Throwable) {
      null
    }

    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0

    val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
    val tempCelsius = if (rawTemp != Int.MIN_VALUE && rawTemp > -300) rawTemp / 10f else null

    val rawVoltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
    val voltageMv = if (rawVoltage > 0) rawVoltage else null

    val healthCode = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
      ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
    val healthLabel = when (healthCode) {
      BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
      BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
      BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
      BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
      BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
      BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
      else -> "Unknown"
    }

    val statusCode = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
      ?: BatteryManager.BATTERY_STATUS_UNKNOWN
    val statusLabel = when (statusCode) {
      BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
      BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
      BatteryManager.BATTERY_STATUS_FULL -> "Full"
      BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
      else -> "Unknown"
    }

    return BatterySnapshot(
      percent = percent,
      tempCelsius = tempCelsius,
      voltageMv = voltageMv,
      healthLabel = healthLabel,
      statusLabel = statusLabel,
    )
  }

  fun readUsageStatsActiveAppsCount(): Int? {
    if (!hasUsageStatsPermission()) return null
    return try {
      val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
      val now = System.currentTimeMillis()
      val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 60_000L * 15, now)
      stats?.count { it.totalTimeInForeground > 0 }
    } catch (_: Throwable) {
      null
    }
  }

  fun readRootCheck(): RootCheckResult {
    val suPaths = listOf(
      "/system/bin/su",
      "/system/xbin/su",
      "/sbin/su",
      "/su/bin/su",
      "/system/app/Superuser.apk",
      "/data/local/su",
      "/data/local/bin/su",
      "/data/local/xbin/su",
    )
    val foundSu = suPaths.filter { path ->
      runCatching { File(path).exists() }.getOrDefault(false)
    }
    val verifiedBootState = readSystemProperty("ro.boot.verifiedbootstate").ifBlank { "unknown" }
    val magiskDetected = listOf(
      "com.topjohnwu.magisk",
      "io.github.huskydg.magisk",
      "me.weishu.kernelsu",
    ).any { pkg ->
      runCatching {
        context.packageManager.getPackageInfo(pkg, 0)
        true
      }.getOrDefault(false)
    }

    val details = buildList {
      if (foundSu.isNotEmpty()) add("su binary detected: ${foundSu.joinToString()}")
      if (magiskDetected) add("Root manager package detected (Magisk / KernelSU)")
      if (verifiedBootState != "green" && verifiedBootState != "unknown") {
        add("Verified boot state: $verifiedBootState")
      }
      if (isEmpty()) add("No su binaries, Magisk managers, or unlocked boot flags found")
    }

    return RootCheckResult(
      isRooted = foundSu.isNotEmpty() || magiskDetected || verifiedBootState == "orange" || verifiedBootState == "red",
      suBinaryFound = foundSu.isNotEmpty(),
      verifiedBootState = verifiedBootState,
      magiskDetected = magiskDetected,
      details = details,
    )
  }

  private fun readSystemProperty(key: String): String {
    var process: java.lang.Process? = null
    return try {
      process = Runtime.getRuntime().exec(arrayOf("getprop", key))
      val result = process.inputStream.bufferedReader().use { it.readLine()?.trim().orEmpty() }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        process.waitFor(250, java.util.concurrent.TimeUnit.MILLISECONDS)
      }
      result
    } catch (_: Throwable) {
      ""
    } finally {
      runCatching { process?.destroy() }
    }
  }

  fun readUptimeMillis(): Long = SystemClock.elapsedRealtime()

  fun hasUsageStatsPermission(): Boolean {
    return try {
      val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
      val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
      } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
      }
      if (mode == AppOpsManager.MODE_DEFAULT) {
        context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
      } else {
        mode == AppOpsManager.MODE_ALLOWED
      }
    } catch (_: Throwable) {
      false
    }
  }

  fun isIgnoringBatteryOptimizations(): Boolean {
    return try {
      val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
      pm.isIgnoringBatteryOptimizations(context.packageName)
    } catch (_: Throwable) {
      false
    }
  }
}
