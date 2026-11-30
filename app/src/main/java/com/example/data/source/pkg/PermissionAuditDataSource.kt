package com.example.data.source.pkg

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import com.example.domain.usecase.ClassifyPermissionRiskUseCase
import com.example.domain.usecase.RawAppPermissionScan
import com.example.domain.usecase.RawScannedPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PermissionAuditDataSource @Inject constructor(
  @ApplicationContext private val context: Context,
) {

  fun scanInstalledAppPermissions(includeSystemApps: Boolean = true): List<RawAppPermissionScan> {
    val pm = context.packageManager
    val flags = PackageManager.GET_PERMISSIONS

    val installedPackages: List<PackageInfo> = try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
      } else {
        @Suppress("DEPRECATION")
        pm.getInstalledPackages(flags)
      }
    } catch (_: Throwable) {
      emptyList()
    }

    val dangerousLookupCache = HashMap<String, Boolean>(64)

    return installedPackages.mapNotNull { pkgInfo ->
      runCatching {
        val appInfo = pkgInfo.applicationInfo
        val isSystemApp = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        if (!includeSystemApps && isSystemApp) return@runCatching null

        val appName = appInfo?.let {
          runCatching { pm.getApplicationLabel(it).toString() }.getOrNull()
        }?.takeIf { it.isNotBlank() } ?: pkgInfo.packageName

        val installerPackage = resolveInstallerPackage(pm, pkgInfo.packageName)
        val requestedPerms = pkgInfo.requestedPermissions ?: emptyArray()
        val permFlags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)

        val scannedPerms = requestedPerms.mapIndexed { idx, permName ->
          val isGranted = idx < permFlags.size &&
            (permFlags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
          val isDangerous = dangerousLookupCache.getOrPut(permName) {
            isPermissionDangerous(pm, permName)
          }
          RawScannedPermission(
            permissionName = permName,
            isGranted = isGranted,
            isDangerous = isDangerous,
          )
        }

        RawAppPermissionScan(
          packageName = pkgInfo.packageName,
          appName = appName,
          versionName = pkgInfo.versionName ?: "1.0",
          isSystemApp = isSystemApp,
          installerPackage = installerPackage,
          permissions = scannedPerms,
        )
      }.getOrNull()
    }.distinctBy { it.packageName }
  }

  private fun isPermissionDangerous(pm: PackageManager, permissionName: String): Boolean {
    val resolvedFromPm = runCatching {
      val info = pm.getPermissionInfo(permissionName, 0)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        info.protection == PermissionInfo.PROTECTION_DANGEROUS
      } else {
        @Suppress("DEPRECATION")
        (info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE) == PermissionInfo.PROTECTION_DANGEROUS
      }
    }.getOrNull()

    if (resolvedFromPm == true) return true
    if (resolvedFromPm == false) {
      // Some OEM / test environments report base protection 0 for newer runtime permissions;
      // cross-check against Android's standard runtime dangerous permission catalog.
      val suffix = permissionName.substringAfterLast('.')
      return permissionName.startsWith("android.permission.") &&
        suffix in ClassifyPermissionRiskUseCase.KNOWN_DANGEROUS_SUFFIXES
    }

    val suffix = permissionName.substringAfterLast('.')
    return suffix in ClassifyPermissionRiskUseCase.KNOWN_DANGEROUS_SUFFIXES
  }

  private fun resolveInstallerPackage(pm: PackageManager, packageName: String): String? {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        pm.getInstallSourceInfo(packageName).installingPackageName
      } else {
        @Suppress("DEPRECATION")
        pm.getInstallerPackageName(packageName)
      }
    } catch (_: Throwable) {
      null
    }
  }
}
