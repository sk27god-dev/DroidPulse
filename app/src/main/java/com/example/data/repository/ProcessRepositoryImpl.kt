package com.example.data.repository

import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import com.example.data.source.android.AndroidSystemDataSource
import com.example.data.source.pkg.PackageScannerDataSource
import com.example.domain.model.ProcessDetail
import com.example.domain.model.ProcessEntry
import com.example.domain.model.ProcessStatus
import com.example.domain.repository.ProcessRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class ProcessRepositoryImpl @Inject constructor(
  @ApplicationContext private val context: Context,
  private val packageScannerDataSource: PackageScannerDataSource,
  private val androidSystemDataSource: AndroidSystemDataSource,
) : ProcessRepository {

  override suspend fun loadProcesses(): List<ProcessEntry> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val scanned = packageScannerDataSource.getInstalledPackages()
    val runningPackages = readRunningProcessPackages()
    val recentUsageMap = readRecentUsageTimestamps()
    val storageMap = readPackageFootprintMap(scanned.map { it.packageName }.take(80))
    val now = System.currentTimeMillis()

    scanned.map { rec ->
      val appInfo = runCatching { pm.getApplicationInfo(rec.packageName, 0) }.getOrNull()
      val uid = appInfo?.uid ?: 0
      val targetSdk = appInfo?.targetSdkVersion ?: Build.VERSION.SDK_INT
      val apkBytes = appInfo?.sourceDir?.let { runCatching { File(it).length() }.getOrDefault(0L) } ?: 0L
      val footprintBytes = storageMap[rec.packageName] ?: apkBytes
      val lastActive = recentUsageMap[rec.packageName] ?: 0L
      val isRunning = rec.packageName in runningPackages || rec.packageName == context.packageName
      val recentlyUsed = lastActive > 0L && (now - lastActive) <= 30L * 60L * 1000L

      val status = when {
        rec.packageName == context.packageName -> ProcessStatus.FOREGROUND
        isRunning -> ProcessStatus.RUNNING
        recentlyUsed -> ProcessStatus.BACKGROUND
        rec.isSystemApp -> ProcessStatus.SYSTEM
        else -> ProcessStatus.CACHED
      }

      val dangerousCount = rec.requestedPermissions.count { perm ->
        HIGH_RISK_PERMISSIONS.any { suffix -> perm.endsWith(suffix) }
      }

      val category = resolveCategoryLabel(appInfo, rec.isSystemApp)

      ProcessEntry(
        packageName = rec.packageName,
        appName = rec.appName,
        uid = uid,
        isSystemApp = rec.isSystemApp,
        status = status,
        categoryLabel = category,
        footprintBytes = footprintBytes,
        lastActiveMillis = lastActive,
        dangerousPermissionCount = dangerousCount,
        totalPermissionCount = rec.requestedPermissions.size,
        versionName = rec.versionName,
        targetSdk = targetSdk,
      )
    }.sortedWith(
      compareByDescending<ProcessEntry> { it.status == ProcessStatus.FOREGROUND || it.status == ProcessStatus.RUNNING }
        .thenByDescending { it.lastActiveMillis }
        .thenByDescending { it.footprintBytes },
    )
  }

  override suspend fun getProcessDetail(packageName: String): ProcessDetail? = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
    } else {
      @Suppress("DEPRECATION")
      PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNATURES
    }
    val pkgInfo: PackageInfo = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(packageName, flags)
      }
    }.getOrNull() ?: return@withContext null

    val scanned = packageScannerDataSource.getInstalledPackages().firstOrNull { it.packageName == packageName }
    val appInfo = pkgInfo.applicationInfo
    val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
    val isDebuggable = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val appName = appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() } ?: packageName
    val perms = pkgInfo.requestedPermissions?.toList().orEmpty().distinct()
    val dangerous = perms.filter { perm -> HIGH_RISK_PERMISSIONS.any { suffix -> perm.endsWith(suffix) } }
    val apkSize = appInfo?.sourceDir?.let { runCatching { File(it).length() }.getOrDefault(0L) } ?: 0L
    val storageFootprint = readSinglePackageFootprint(packageName) ?: apkSize
    val running = readRunningProcessPackages()
    val recent = readRecentUsageTimestamps()[packageName] ?: 0L
    val status = when {
      packageName == context.packageName -> ProcessStatus.FOREGROUND
      packageName in running -> ProcessStatus.RUNNING
      recent > 0L -> ProcessStatus.BACKGROUND
      isSystem -> ProcessStatus.SYSTEM
      else -> ProcessStatus.CACHED
    }

    val entry = ProcessEntry(
      packageName = packageName,
      appName = appName,
      uid = appInfo?.uid ?: 0,
      isSystemApp = isSystem,
      status = status,
      categoryLabel = resolveCategoryLabel(appInfo, isSystem),
      footprintBytes = storageFootprint,
      lastActiveMillis = recent,
      dangerousPermissionCount = dangerous.size,
      totalPermissionCount = perms.size,
      versionName = pkgInfo.versionName ?: "1.0",
      targetSdk = appInfo?.targetSdkVersion ?: Build.VERSION.SDK_INT,
    )

    val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      appInfo?.minSdkVersion ?: 24
    } else {
      24
    }

    ProcessDetail(
      entry = entry,
      certSha256 = scanned?.certSha256.orEmpty().ifBlank { "Unavailable" },
      installerPackage = scanned?.installerPackage,
      requestedPermissions = perms,
      dangerousPermissions = dangerous,
      dataDir = appInfo?.dataDir ?: "Restricted",
      minSdk = minSdk,
      isDebuggable = isDebuggable,
    )
  }

  private fun readRunningProcessPackages(): Set<String> {
    return runCatching {
      val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      am?.runningAppProcesses
        ?.flatMap { it.pkgList?.toList().orEmpty() }
        ?.toSet()
        .orEmpty()
    }.getOrDefault(emptySet())
  }

  private fun readRecentUsageTimestamps(): Map<String, Long> {
    if (!androidSystemDataSource.hasUsageStatsPermission()) return emptyMap()
    return runCatching {
      val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        ?: return emptyMap()
      val now = System.currentTimeMillis()
      val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 24L * 60L * 60L * 1000L, now)
      stats.orEmpty()
        .filter { it.lastTimeUsed > 0L }
        .associate { it.packageName to it.lastTimeUsed }
    }.getOrDefault(emptyMap())
  }

  private fun readPackageFootprintMap(packages: List<String>): Map<String, Long> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !androidSystemDataSource.hasUsageStatsPermission()) {
      return emptyMap()
    }
    return runCatching {
      val ssm = context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        ?: return emptyMap()
      val user = Process.myUserHandle()
      buildMap {
        for (pkg in packages) {
          runCatching {
            val stats = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, pkg, user)
            put(pkg, stats.appBytes + stats.dataBytes + stats.cacheBytes)
          }
        }
      }
    }.getOrDefault(emptyMap())
  }

  private fun readSinglePackageFootprint(packageName: String): Long? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !androidSystemDataSource.hasUsageStatsPermission()) {
      return null
    }
    return runCatching {
      val ssm = context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        ?: return null
      val stats = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, packageName, Process.myUserHandle())
      stats.appBytes + stats.dataBytes + stats.cacheBytes
    }.getOrNull()
  }

  private fun resolveCategoryLabel(appInfo: ApplicationInfo?, isSystem: Boolean): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
      when (appInfo.category) {
        ApplicationInfo.CATEGORY_SOCIAL -> return "Social & Chat"
        ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_AUDIO -> return "Streaming Media"
        ApplicationInfo.CATEGORY_GAME -> return "Gaming"
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> return "Productivity"
        ApplicationInfo.CATEGORY_NEWS -> return "News & Reading"
        ApplicationInfo.CATEGORY_MAPS -> return "Navigation"
        ApplicationInfo.CATEGORY_IMAGE -> return "Media & Photos"
      }
    }
    return if (isSystem) "System Core" else "User Application"
  }

  private companion object {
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
