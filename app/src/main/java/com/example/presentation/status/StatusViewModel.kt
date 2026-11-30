package com.example.presentation.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.CoreClusterSummary
import com.example.domain.model.HealthReport
import com.example.domain.model.NetworkDiagnostics
import com.example.domain.model.SecurityLogEntry
import com.example.domain.model.SystemSnapshot
import com.example.domain.repository.NetworkDiagnosticsRepository
import com.example.domain.repository.SecurityRepository
import com.example.domain.repository.SystemMonitorRepository
import com.example.domain.usecase.DashboardState
import com.example.domain.usecase.GetHealthReportUseCase
import com.example.domain.usecase.GetLiveSnapshotUseCase
import com.example.domain.usecase.ObserveHistoryUseCase
import com.example.presentation.common.Formatters
import com.example.presentation.history.HistoryWindow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StatusUiState(
  val telemetry: DashboardState = DashboardState(),
  val healthReport: HealthReport? = null,
  val network: NetworkDiagnostics = NetworkDiagnostics(),
  val coreClusters: List<CoreClusterSummary> = emptyList(),
  val latestSecurityLog: SecurityLogEntry? = null,
  val historyWindow: HistoryWindow = HistoryWindow.ONE_HOUR,
  val historySnapshots: List<SystemSnapshot> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatusViewModel @Inject constructor(
  getLiveSnapshotUseCase: GetLiveSnapshotUseCase,
  getHealthReportUseCase: GetHealthReportUseCase,
  networkDiagnosticsRepository: NetworkDiagnosticsRepository,
  securityRepository: SecurityRepository,
  private val observeHistoryUseCase: ObserveHistoryUseCase,
  private val systemMonitorRepository: SystemMonitorRepository,
) : ViewModel() {

  private val selectedWindow = MutableStateFlow(HistoryWindow.ONE_HOUR)

  private val historyFlow = selectedWindow.flatMapLatest { window ->
    val since = System.currentTimeMillis() - window.durationMillis
    observeHistoryUseCase(since).combine(selectedWindow) { list, activeWindow ->
      activeWindow to list
    }
  }

  private val telemetryBundle = combine(
    getLiveSnapshotUseCase(2000L),
    getHealthReportUseCase(3000L),
    networkDiagnosticsRepository.observeNetworkDiagnostics(2500L),
  ) { snap, health, net ->
    Triple(snap, health, net)
  }

  val uiState: StateFlow<StatusUiState> = combine(
    telemetryBundle,
    securityRepository.observeSecurityLogs(),
    historyFlow,
  ) { (snap, health, net), logs, (window, history) ->
    val clusters = Formatters.buildCoreClusters(snap.coreFrequencies, snap.cpuPercent)
    StatusUiState(
      telemetry = snap,
      healthReport = health,
      network = net,
      coreClusters = clusters,
      latestSecurityLog = logs.firstOrNull(),
      historyWindow = window,
      historySnapshots = history,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = StatusUiState(),
  )

  fun selectHistoryWindow(window: HistoryWindow) {
    selectedWindow.value = window
  }

  fun captureSampleNow() {
    viewModelScope.launch {
      runCatching {
        val live = systemMonitorRepository.collectSingleSnapshot()
        systemMonitorRepository.persistSnapshot(live)
      }
    }
  }
}
