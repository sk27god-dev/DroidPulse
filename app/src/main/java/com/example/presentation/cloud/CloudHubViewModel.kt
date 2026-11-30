package com.example.presentation.cloud

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.domain.model.CloudPermissionAuditRecord
import com.example.domain.model.CloudSecurityLogRecord
import com.example.domain.model.CloudTelemetryRecord
import com.example.domain.model.RemoteConfigPolicy
import com.example.domain.model.SyncedDeviceProfile
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.SystemMonitorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CloudTab {
  DEVICES,
  AUDITS,
  SECURITY,
  TELEMETRY,
}

@Immutable
data class CloudHubUiState(
  val selectedTab: CloudTab = CloudTab.DEVICES,
  val devices: List<SyncedDeviceProfile> = emptyList(),
  val permissionAudits: List<CloudPermissionAuditRecord> = emptyList(),
  val securityLogs: List<CloudSecurityLogRecord> = emptyList(),
  val telemetrySnapshots: List<CloudTelemetryRecord> = emptyList(),
  val remoteConfigPolicy: RemoteConfigPolicy = RemoteConfigPolicy(),
  val isSyncing: Boolean = false,
  val isRefreshingConfig: Boolean = false,
  val errorMessage: String? = null,
)

sealed interface CloudHubEvent {
  data class SelectTab(val tab: CloudTab) : CloudHubEvent
  data object SyncNow : CloudHubEvent
  data object RefreshRemoteConfig : CloudHubEvent
  data class DeletePermissionAudit(val auditId: String) : CloudHubEvent
  data class DeleteSecurityLog(val logId: String) : CloudHubEvent
  data object DismissError : CloudHubEvent
}

sealed interface CloudHubEffect {
  data class ShowMessage(val message: String) : CloudHubEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CloudHubViewModel @Inject constructor(
  private val cloudSyncRepository: CloudSyncRepository,
  private val remoteConfigRepository: RemoteConfigRepository,
  private val systemMonitorRepository: SystemMonitorRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val activeUserId = MutableStateFlow<String?>(null)
  private val selectedTabFlow = MutableStateFlow(CloudTab.DEVICES)
  private val isSyncingFlow = MutableStateFlow(false)
  private val isRefreshingConfigFlow = MutableStateFlow(false)
  private val errorMessageFlow = MutableStateFlow<String?>(null)

  private val _effects = Channel<CloudHubEffect>(Channel.BUFFERED)
  val effects: Flow<CloudHubEffect> = _effects.receiveAsFlow()

  private fun <T> safeCloudListFlow(
    source: (String) -> Flow<List<T>>,
  ): Flow<List<T>> = activeUserId.flatMapLatest { uid ->
    if (uid.isNullOrBlank()) {
      flowOf(emptyList())
    } else {
      source(uid).catch { err ->
        val firestoreErr = unwrapFirestoreError(err)
        if (firestoreErr == null && err is CancellationException) throw err
        errorMessageFlow.update {
          firestoreErr?.localizedMessage ?: err.localizedMessage ?: "Cloud sync temporarily unavailable."
        }
        emit(emptyList())
      }
    }
  }

  private val cloudCollectionsFlow = combine(
    safeCloudListFlow { cloudSyncRepository.observeDevices(it) },
    safeCloudListFlow { cloudSyncRepository.observePermissionAudits(it) },
    safeCloudListFlow { cloudSyncRepository.observeSecurityLogs(it) },
    safeCloudListFlow { cloudSyncRepository.observeTelemetrySnapshots(it) },
  ) { devices, audits, logs, telemetry ->
    CloudCollections(
      devices = devices,
      audits = audits,
      logs = logs,
      telemetry = telemetry,
    )
  }

  private val controlsFlow = combine(
    selectedTabFlow,
    isSyncingFlow,
    isRefreshingConfigFlow,
    errorMessageFlow,
  ) { tab, syncing, refreshing, err ->
    CloudControls(
      selectedTab = tab,
      isSyncing = syncing,
      isRefreshingConfig = refreshing,
      errorMessage = err,
    )
  }

  val uiState: StateFlow<CloudHubUiState> = combine(
    cloudCollectionsFlow,
    remoteConfigRepository.policyFlow,
    controlsFlow,
  ) { collections, policy, controls ->
    CloudHubUiState(
      selectedTab = controls.selectedTab,
      devices = collections.devices,
      permissionAudits = collections.audits,
      securityLogs = collections.logs,
      telemetrySnapshots = collections.telemetry,
      remoteConfigPolicy = policy,
      isSyncing = controls.isSyncing,
      isRefreshingConfig = controls.isRefreshingConfig,
      errorMessage = controls.errorMessage,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = CloudHubUiState(),
  )

  fun bindUser(userId: String) {
    if (activeUserId.value != userId) {
      errorMessageFlow.update { null }
      activeUserId.value = userId
    }
  }

  fun onEvent(event: CloudHubEvent) {
    when (event) {
      is CloudHubEvent.SelectTab -> selectedTabFlow.update { event.tab }
      is CloudHubEvent.DismissError -> errorMessageFlow.update { null }
      is CloudHubEvent.SyncNow -> syncDeviceNow()
      is CloudHubEvent.RefreshRemoteConfig -> refreshRemoteConfig()
      is CloudHubEvent.DeletePermissionAudit -> deletePermissionAudit(event.auditId)
      is CloudHubEvent.DeleteSecurityLog -> deleteSecurityLog(event.logId)
    }
  }

  private fun syncDeviceNow() {
    if (isSyncingFlow.value) return
    viewModelScope.launch {
      isSyncingFlow.update { true }
      errorMessageFlow.update { null }
      try {
        val snapshot = systemMonitorRepository.collectSingleSnapshot()
        systemMonitorRepository.persistSnapshot(snapshot)
        val prefs = preferencesRepository.preferencesFlow.first()

        val deviceResult = cloudSyncRepository.upsertCurrentDevice(snapshot)
        val telemetryResult = cloudSyncRepository.uploadTelemetrySnapshot(snapshot)
        val prefsResult = cloudSyncRepository.syncPreferences(prefs)

        val failure = deviceResult.exceptionOrNull()
          ?: telemetryResult.exceptionOrNull()
          ?: prefsResult.exceptionOrNull()

        if (failure != null) {
          errorMessageFlow.update {
            failure.localizedMessage ?: "Cloud sync could not complete."
          }
        } else {
          _effects.send(CloudHubEffect.ShowMessage("Device telemetry & settings synced to Cloud Firestore."))
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        errorMessageFlow.update { e.localizedMessage ?: "Cloud sync failed." }
      } finally {
        isSyncingFlow.update { false }
      }
    }
  }

  private fun refreshRemoteConfig() {
    if (isRefreshingConfigFlow.value) return
    viewModelScope.launch {
      isRefreshingConfigFlow.update { true }
      errorMessageFlow.update { null }
      try {
        val result = remoteConfigRepository.fetchAndActivate(forceRefresh = true)
        result.onSuccess { policy ->
          _effects.send(
            CloudHubEffect.ShowMessage(
              "Remote Config refreshed (${policy.source.label}).",
            ),
          )
        }.onFailure { err ->
          errorMessageFlow.update {
            err.localizedMessage ?: "Unable to fetch Firebase Remote Config; using active defaults."
          }
        }
      } catch (ce: CancellationException) {
        throw ce
      } finally {
        isRefreshingConfigFlow.update { false }
      }
    }
  }

  private fun deletePermissionAudit(auditId: String) {
    viewModelScope.launch {
      cloudSyncRepository.deletePermissionAudit(auditId)
        .onSuccess { _effects.send(CloudHubEffect.ShowMessage("Removed cloud permission audit.")) }
        .onFailure { err ->
          errorMessageFlow.update { err.localizedMessage ?: "Failed to delete permission audit." }
        }
    }
  }

  private fun deleteSecurityLog(logId: String) {
    viewModelScope.launch {
      cloudSyncRepository.deleteSecurityLog(logId)
        .onSuccess { _effects.send(CloudHubEffect.ShowMessage("Removed cloud security log.")) }
        .onFailure { err ->
          errorMessageFlow.update { err.localizedMessage ?: "Failed to delete security log." }
        }
    }
  }

  private data class CloudCollections(
    val devices: List<SyncedDeviceProfile>,
    val audits: List<CloudPermissionAuditRecord>,
    val logs: List<CloudSecurityLogRecord>,
    val telemetry: List<CloudTelemetryRecord>,
  )

  private data class CloudControls(
    val selectedTab: CloudTab,
    val isSyncing: Boolean,
    val isRefreshingConfig: Boolean,
    val errorMessage: String?,
  )
}
