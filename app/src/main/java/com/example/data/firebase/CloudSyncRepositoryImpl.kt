package com.example.data.firebase

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.example.R
import com.example.domain.model.AuthUser
import com.example.domain.model.CloudPermissionAuditRecord
import com.example.domain.model.CloudSecurityLogRecord
import com.example.domain.model.CloudTelemetryRecord
import com.example.domain.model.PermissionAuditReport
import com.example.domain.model.SecurityLogStatus
import com.example.domain.model.SyncedDeviceProfile
import com.example.domain.model.SystemSnapshot
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Singleton
class CloudSyncRepositoryImpl @Inject constructor(
  @ApplicationContext private val context: Context,
) : CloudSyncRepository {

  private fun firestoreOrNull(): FirebaseFirestore? {
    return try {
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
      if (FirebaseApp.getApps(context).isEmpty()) return null
      // CRITICAL: Always initialize with the named enterprise database ID from firebase_applet_config.xml
      FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    } catch (_: Throwable) {
      null
    }
  }

  private fun currentUidOrNull(): String? =
    runCatching { Firebase.auth.currentUser?.uid }.getOrNull()?.takeIf { it.isNotBlank() }

  private fun requireUserId(): String =
    currentUidOrNull()
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  override fun getCurrentDeviceId(): String {
    val rawSeed = runCatching {
      Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }.getOrNull().orEmpty().ifBlank {
      "${Build.MANUFACTURER}_${Build.MODEL}_${Build.DEVICE}"
    }
    val digest = MessageDigest.getInstance("SHA-256")
      .digest(rawSeed.toByteArray(Charsets.UTF_8))
      .take(12)
      .joinToString("") { "%02x".format(it) }
    return "dev_$digest"
  }

  private fun currentDeviceName(): String {
    val maker = Build.MANUFACTURER.orEmpty().trim().replaceFirstChar { it.uppercase() }
    val model = Build.MODEL.orEmpty().trim()
    val combined = if (model.startsWith(maker, ignoreCase = true)) model else "$maker $model".trim()
    return combined.ifBlank { "Android Device" }.take(120)
  }

  override fun observeDevices(userId: String): Flow<List<SyncedDeviceProfile>> = flow {
    val db = firestoreOrNull() ?: run {
      emit(emptyList())
      return@flow
    }
    if (userId.isBlank() || currentUidOrNull() != userId) {
      emitAll(emptyFlow())
      return@flow
    }
    val path = "users/$userId/devices"
    val localDeviceId = getCurrentDeviceId()
    emitAll(
      db.collection("users").document(userId).collection("devices")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .limit(20)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FirestoreMonitoredDevice::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).map { it.toDomain(localDeviceId) }
        }
        .catch { error ->
          val firestoreError = unwrapFirestoreError(error)
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && currentUidOrNull() == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  override fun observePermissionAudits(userId: String): Flow<List<CloudPermissionAuditRecord>> = flow {
    val db = firestoreOrNull() ?: run {
      emit(emptyList())
      return@flow
    }
    if (userId.isBlank() || currentUidOrNull() != userId) {
      emitAll(emptyFlow())
      return@flow
    }
    val path = "users/$userId/permissionAudits"
    emitAll(
      db.collection("users").document(userId).collection("permissionAudits")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(20)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FirestorePermissionAudit::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).map { it.toDomain() }
        }
        .catch { error ->
          val firestoreError = unwrapFirestoreError(error)
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && currentUidOrNull() == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  override fun observeSecurityLogs(userId: String): Flow<List<CloudSecurityLogRecord>> = flow {
    val db = firestoreOrNull() ?: run {
      emit(emptyList())
      return@flow
    }
    if (userId.isBlank() || currentUidOrNull() != userId) {
      emitAll(emptyFlow())
      return@flow
    }
    val path = "users/$userId/securityLogs"
    emitAll(
      db.collection("users").document(userId).collection("securityLogs")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(25)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FirestoreSecurityLog::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).map { it.toDomain() }
        }
        .catch { error ->
          val firestoreError = unwrapFirestoreError(error)
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && currentUidOrNull() == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  override fun observeTelemetrySnapshots(userId: String): Flow<List<CloudTelemetryRecord>> = flow {
    val db = firestoreOrNull() ?: run {
      emit(emptyList())
      return@flow
    }
    if (userId.isBlank() || currentUidOrNull() != userId) {
      emitAll(emptyFlow())
      return@flow
    }
    val path = "users/$userId/telemetrySnapshots"
    emitAll(
      db.collection("users").document(userId).collection("telemetrySnapshots")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(30)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FirestoreTelemetrySnapshot::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).map { it.toDomain() }
        }
        .catch { error ->
          val firestoreError = unwrapFirestoreError(error)
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && currentUidOrNull() == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  override fun observeSyncedPreferences(userId: String): Flow<UserPreferences?> = flow {
    val db = firestoreOrNull() ?: run {
      emit(null)
      return@flow
    }
    if (userId.isBlank() || currentUidOrNull() != userId) {
      emitAll(emptyFlow())
      return@flow
    }
    val path = "users/$userId/preferences/settings"
    emitAll(
      db.collection("users").document(userId)
        .collection("preferences").document(PREFS_DOC_ID)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              FirestoreSyncedPreferences::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )?.toUserPreferences(UserPreferences())
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError = unwrapFirestoreError(error)
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && currentUidOrNull() == userId) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        },
    )
  }

  override suspend fun upsertUserProfile(user: AuthUser): Result<Unit> {
    var docPath = "users/${user.uid}"
    return try {
      val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
      val uid = requireUserId()
      check(uid == user.uid) { "Signed-in user mismatch" }
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val existing = docRef.get().await()
      val safeName = user.displayName.trim().ifBlank { "DroidPulse User" }.take(120)
      val safeEmail = user.email?.trim()?.takeIf { it.isNotEmpty() }?.take(254)
      val safePhoto = user.photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

      if (existing.exists()) {
        val updatePayload = buildMap<String, Any> {
          put("displayName", safeName)
          safeEmail?.let { put("email", it) }
          safePhoto?.let { put("photoUrl", it) }
          put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.update(updatePayload).await()
      } else {
        val createPayload = buildMap<String, Any> {
          put("userId", uid)
          put("displayName", safeName)
          safeEmail?.let { put("email", it) }
          safePhoto?.let { put("photoUrl", it) }
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.set(createPayload).await()
      }
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun syncPreferences(preferences: UserPreferences): Result<Unit> {
    val uid = currentUidOrNull() ?: return Result.success(Unit)
    var docPath = "users/$uid/preferences/$PREFS_DOC_ID"
    return try {
      val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
      val docRef = db.collection("users").document(uid)
        .collection("preferences").document(PREFS_DOC_ID)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "darkThemeEnabled" to preferences.darkThemeEnabled,
            "dynamicColorEnabled" to preferences.dynamicColorEnabled,
            "backgroundMonitorEnabled" to preferences.backgroundMonitorEnabled,
            "dataSaverEnabled" to preferences.dataSaverEnabled,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "darkThemeEnabled" to preferences.darkThemeEnabled,
            "dynamicColorEnabled" to preferences.dynamicColorEnabled,
            "backgroundMonitorEnabled" to preferences.backgroundMonitorEnabled,
            "dataSaverEnabled" to preferences.dataSaverEnabled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun upsertCurrentDevice(snapshot: SystemSnapshot): Result<Unit> {
    val uid = currentUidOrNull() ?: return Result.success(Unit)
    val deviceId = getCurrentDeviceId()
    var docPath = "users/$uid/devices/$deviceId"
    return try {
      val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
      val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
      docPath = docRef.path

      val totalRamMb = (snapshot.memory.totalBytes / (1024L * 1024L)).coerceIn(0L, 1_048_576L)
      val totalStorageGb = (snapshot.storage.totalBytes / (1024L * 1024L * 1024L)).coerceIn(0L, 65_536L)
      val cpu = (snapshot.cpuPercent ?: 0f).toDouble().coerceIn(0.0, 100.0)
      val ram = snapshot.memory.usedPercent.toDouble().coerceIn(0.0, 100.0)
      val temp = snapshot.batteryTempCelsius?.toDouble()?.coerceIn(-30.0, 120.0)
      val manufacturer = Build.MANUFACTURER.orEmpty().trim().ifBlank { "Android" }.take(80)
      val androidVersion = Build.VERSION.RELEASE.orEmpty().trim().ifBlank { "${Build.VERSION.SDK_INT}" }.take(40)
      val sdkInt = Build.VERSION.SDK_INT.coerceIn(21, 99).toLong()

      val existing = docRef.get().await()
      if (existing.exists()) {
        val updatePayload = buildMap<String, Any> {
          put("deviceName", currentDeviceName())
          put("manufacturer", manufacturer)
          put("androidVersion", androidVersion)
          put("sdkInt", sdkInt)
          put("totalRamMb", totalRamMb)
          put("totalStorageGb", totalStorageGb)
          put("lastHealthStatus", snapshot.healthStatus.name)
          put("lastCpuPercent", cpu)
          put("lastRamPercent", ram)
          temp?.let { put("lastBatteryTempC", it) }
          put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.update(updatePayload).await()
      } else {
        val createPayload = buildMap<String, Any> {
          put("userId", uid)
          put("deviceName", currentDeviceName())
          put("manufacturer", manufacturer)
          put("androidVersion", androidVersion)
          put("sdkInt", sdkInt)
          put("totalRamMb", totalRamMb)
          put("totalStorageGb", totalStorageGb)
          put("lastHealthStatus", snapshot.healthStatus.name)
          put("lastCpuPercent", cpu)
          put("lastRamPercent", ram)
          temp?.let { put("lastBatteryTempC", it) }
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.set(createPayload).await()
      }
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun uploadPermissionAudit(report: PermissionAuditReport): Result<Unit> {
    val uid = currentUidOrNull() ?: return Result.success(Unit)
    var docPath = "users/$uid/permissionAudits"
    return try {
      val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
      val docRef = db.collection("users").document(uid).collection("permissionAudits").document()
      docPath = docRef.path

      val topFlagged = report.auditedApps
        .take(10)
        .map { app ->
          "${app.appName} (${app.riskLevel.label} · ${app.riskScore})".take(160)
        }

      val payload = mapOf(
        "userId" to uid,
        "deviceId" to getCurrentDeviceId(),
        "deviceName" to currentDeviceName(),
        "totalInstalledApps" to report.totalInstalledApps.coerceIn(0, 10_000).toLong(),
        "appsWithDangerousCount" to report.appsWithDangerousPermissions.coerceIn(0, 10_000).toLong(),
        "totalGrantedDangerous" to report.totalGrantedDangerousPermissions.coerceIn(0, 100_000).toLong(),
        "criticalCount" to report.criticalRiskCount.coerceIn(0, 10_000).toLong(),
        "highCount" to report.highRiskCount.coerceIn(0, 10_000).toLong(),
        "moderateCount" to report.moderateRiskCount.coerceIn(0, 10_000).toLong(),
        "lowCount" to report.lowRiskCount.coerceIn(0, 10_000).toLong(),
        "topFlaggedApps" to topFlagged,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun uploadSecurityLog(
    title: String,
    detail: String,
    status: SecurityLogStatus,
    packageTag: String?,
    threatsFound: Int,
    packagesScanned: Int,
  ): Result<Unit> {
    val uid = currentUidOrNull() ?: return Result.success(Unit)
    var docPath = "users/$uid/securityLogs"
    return try {
      val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
      val docRef = db.collection("users").document(uid).collection("securityLogs").document()
      docPath = docRef.path

      val payload = buildMap<String, Any> {
        put("userId", uid)
        put("deviceId", getCurrentDeviceId())
        put("deviceName", currentDeviceName())
        put("title", title.trim().ifBlank { "Security Event" }.take(160))
        put("detail", detail.trim().ifBlank { "Security check completed" }.take(600))
        put("statusBadge", status.name)
        packageTag?.trim()?.takeIf { it.isNotEmpty() }?.let { put("packageTag", it.take(180)) }
        put("threatsFound", threatsFound.coerceIn(0, 10_000).toLong())
        put("packagesScanned", packagesScanned.coerceIn(0, 10_000).toLong())
        put("createdAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun uploadTelemetrySnapshot(snapshot: SystemSnapshot): Result<Unit> {
    val uid = currentUidOrNull() ?: return Result.success(Unit)
    var docPath = "users/$uid/telemetrySnapshots"
    return try {
      val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
      val docRef = db.collection("users").document(uid).collection("telemetrySnapshots").document()
      docPath = docRef.path

      val payload = buildMap<String, Any> {
        put("userId", uid)
        put("deviceId", getCurrentDeviceId())
        put("deviceName", currentDeviceName())
        put("cpuPercent", (snapshot.cpuPercent ?: 0f).toDouble().coerceIn(0.0, 100.0))
        put("ramUsedPercent", snapshot.memory.usedPercent.toDouble().coerceIn(0.0, 100.0))
        put("storageUsedPercent", snapshot.storage.usedPercent.toDouble().coerceIn(0.0, 100.0))
        put("batteryLevel", snapshot.batteryPercent.coerceIn(0, 100).toLong())
        snapshot.batteryTempCelsius?.toDouble()?.coerceIn(-30.0, 120.0)?.let { put("batteryTempC", it) }
        put("healthStatus", snapshot.healthStatus.name)
        put("createdAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun deletePermissionAudit(auditId: String): Result<Unit> {
    val uid = currentUidOrNull() ?: return Result.failure(IllegalStateException("Not signed in"))
    val docPath = "users/$uid/permissionAudits/$auditId"
    return try {
      val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
      require(auditId.isNotBlank()) { "Audit ID cannot be blank" }
      db.collection("users").document(uid)
        .collection("permissionAudits").document(auditId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun deleteSecurityLog(logId: String): Result<Unit> {
    val uid = currentUidOrNull() ?: return Result.failure(IllegalStateException("Not signed in"))
    val docPath = "users/$uid/securityLogs/$logId"
    return try {
      val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
      require(logId.isNotBlank()) { "Log ID cannot be blank" }
      db.collection("users").document(uid)
        .collection("securityLogs").document(logId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  companion object {
    private const val PREFS_DOC_ID = "settings"
  }
}
