package com.example.presentation.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ApkInspectionResult
import com.example.domain.model.SecurityLogEntry
import com.example.domain.model.SecurityReport
import com.example.domain.model.ThreatSeverity
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.SecurityRepository
import com.example.domain.usecase.ScanForMalwareUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SecurityScanState {
  data object Loading : SecurityScanState
  data class Success(val report: SecurityReport) : SecurityScanState
  data class Error(val message: String) : SecurityScanState
}

enum class SecurityTabMode {
  FLAGGED_APPS,
  PERMISSION_GROUPS,
}

data class SecurityUiState(
  val scanState: SecurityScanState = SecurityScanState.Loading,
  val selectedSeverity: ThreatSeverity? = null,
  val tabMode: SecurityTabMode = SecurityTabMode.FLAGGED_APPS,
  val threatDbSignaturesCount: Int = 0,
  val apkInspectionResult: ApkInspectionResult? = null,
  val isInspectingApk: Boolean = false,
  val logs: List<SecurityLogEntry> = emptyList(),
  val searchQuery: String = "",
  val showSearchBar: Boolean = false,
  val featureApkScannerEnabled: Boolean = true,
  val remoteThreatRuleCount: Int = 0,
)

@HiltViewModel
class SecurityViewModel @Inject constructor(
  private val scanForMalwareUseCase: ScanForMalwareUseCase,
  private val securityRepository: SecurityRepository,
  remoteConfigRepository: RemoteConfigRepository,
) : ViewModel() {

  private val internalState = MutableStateFlow(SecurityUiState())

  val uiState: StateFlow<SecurityUiState> = combine(
    internalState,
    securityRepository.observeSecurityLogs(),
    remoteConfigRepository.policyFlow,
  ) { state, logs, policy ->
    state.copy(
      logs = logs,
      featureApkScannerEnabled = policy.featureApkScannerEnabled,
      remoteThreatRuleCount = policy.extraThreatPackages.size,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = SecurityUiState(),
  )

  init {
    runPackageScan()
  }

  fun runPackageScan() {
    viewModelScope.launch {
      internalState.update { it.copy(scanState = SecurityScanState.Loading) }
      runCatching {
        val dbCount = scanForMalwareUseCase.getThreatSignatureCount()
        val report = scanForMalwareUseCase()
        dbCount to report
      }.onSuccess { (dbCount, report) ->
        internalState.update {
          it.copy(
            scanState = SecurityScanState.Success(report),
            threatDbSignaturesCount = dbCount,
          )
        }
      }.onFailure { err ->
        internalState.update {
          it.copy(scanState = SecurityScanState.Error(err.message ?: "Package scan failed"))
        }
      }
    }
  }

  fun clearHistoryLogs() {
    viewModelScope.launch {
      runCatching { securityRepository.clearSecurityLogs() }
    }
  }

  fun toggleSearchBar() {
    internalState.update {
      val next = !it.showSearchBar
      it.copy(showSearchBar = next, searchQuery = if (next) it.searchQuery else "")
    }
  }

  fun onSearchQueryChanged(query: String) {
    internalState.update { it.copy(searchQuery = query) }
  }

  fun selectSeverityFilter(severity: ThreatSeverity?) {
    internalState.update { it.copy(selectedSeverity = severity) }
  }

  fun selectTabMode(mode: SecurityTabMode) {
    internalState.update { it.copy(tabMode = mode) }
  }

  fun inspectApkUri(uriString: String) {
    viewModelScope.launch {
      internalState.update { it.copy(isInspectingApk = true) }
      val result = runCatching { scanForMalwareUseCase.inspectApk(uriString) }.getOrNull()
      internalState.update {
        it.copy(
          isInspectingApk = false,
          apkInspectionResult = result,
        )
      }
    }
  }

  fun clearApkResult() {
    internalState.update { it.copy(apkInspectionResult = null) }
  }
}
