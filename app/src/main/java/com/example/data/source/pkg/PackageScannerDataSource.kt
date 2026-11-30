package com.example.data.source.pkg

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class ScannedPackageRecord(
  val packageName: String,
  val appName: String,
  val versionName: String,
  val certSha256: String,
  val installerPackage: String?,
  val isSystemApp: Boolean,
  val requestedPermissions: List<String>,
)

data class ParsedApkRecord(
  val fileName: String,
  val packageName: String?,
  val appName: String?,
  val certSha256: String?,
  val fileSha256: String?,
  val requestedPermissions: List<String>,
)

@Singleton
class PackageScannerDataSource @Inject constructor(
  @ApplicationContext private val context: Context,
) {

  fun getInstalledPackages(): List<ScannedPackageRecord> {
    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
    } else {
      @Suppress("DEPRECATION")
      PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNATURES
    }

    val packages: List<PackageInfo> = try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
      } else {
        @Suppress("DEPRECATION")
        pm.getInstalledPackages(flags)
      }
    } catch (_: Throwable) {
      emptyList()
    }

    return packages.mapNotNull { info ->
      runCatching {
        val appInfo = info.applicationInfo
        val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val appName = appInfo?.let { pm.getApplicationLabel(it).toString() } ?: info.packageName
        val installer = resolveInstallerPackage(pm, info.packageName)
        val certHash = extractCertSha256(info)
        val perms = info.requestedPermissions?.toList().orEmpty()
        ScannedPackageRecord(
          packageName = info.packageName,
          appName = appName,
          versionName = info.versionName ?: "1.0",
          certSha256 = certHash,
          installerPackage = installer,
          isSystemApp = isSystem,
          requestedPermissions = perms,
        )
      }.getOrNull()
    }.distinctBy { it.packageName }
  }

  fun parseApkFromUri(uriString: String): ParsedApkRecord {
    val uri = Uri.parse(uriString)
    val fileName = queryFileName(uri) ?: "selected.apk"
    val tempFile = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.apk")
    return try {
      context.contentResolver.openInputStream(uri)?.use { input ->
        tempFile.outputStream().use { output -> input.copyTo(output) }
      } ?: return ParsedApkRecord(fileName, null, null, null, null, emptyList())

      val fileSha256 = sha256Hex(tempFile.readBytes())
      val pm = context.packageManager
      val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES
      } else {
        @Suppress("DEPRECATION")
        PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNATURES
      }
      val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageArchiveInfo(tempFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageArchiveInfo(tempFile.absolutePath, flags)
      }
      val appInfo = info?.applicationInfo?.apply {
        sourceDir = tempFile.absolutePath
        publicSourceDir = tempFile.absolutePath
      }
      val appName = appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() }
      val certSha256 = info?.let { extractCertSha256(it) }?.ifBlank { null }
      val perms = info?.requestedPermissions?.toList().orEmpty()

      ParsedApkRecord(
        fileName = fileName,
        packageName = info?.packageName,
        appName = appName,
        certSha256 = certSha256,
        fileSha256 = fileSha256,
        requestedPermissions = perms,
      )
    } catch (_: Throwable) {
      ParsedApkRecord(fileName, null, null, null, null, emptyList())
    } finally {
      runCatching { tempFile.delete() }
    }
  }

  private fun queryFileName(uri: Uri): String? {
    return runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
          } else {
            null
          }
        }
    }.getOrNull()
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

  private fun extractCertSha256(packageInfo: PackageInfo): String {
    return try {
      val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo.signingInfo?.apkContentsSigners
      } else {
        @Suppress("DEPRECATION")
        packageInfo.signatures
      }
      val firstBytes = signatures?.firstOrNull()?.toByteArray() ?: return ""
      sha256Hex(firstBytes)
    } catch (_: Throwable) {
      ""
    }
  }

  private fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString(separator = "") { "%02x".format(it) }
  }
}
