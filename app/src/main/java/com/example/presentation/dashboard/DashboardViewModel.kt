package com.example.presentation.dashboard

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.source.android.AndroidSystemDataSource
import com.example.domain.model.NetworkDiagnostics
import com.example.domain.model.ProcessEntry
import com.example.domain.model.RemoteConfigPolicy
import com.example.domain.model.SecurityLogEntry
import com.example.domain.repository.NetworkDiagnosticsRepository
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.ProcessRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.SecurityRepository
import com.example.domain.repository.SystemMonitorRepository
import com.example.domain.repository.UserPreferences
import com.example.domain.usecase.DashboardState
import com.example.domain.usecase.GetLiveSnapshotUseCase
import com.example.service.MonitorServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SetupBannerVisibility(
  val showUsageAccessCard: Boolean = false,
  val showNotificationCard: Boolean = false,
  val showBatteryOptimizationCard: Boolean = false,
)

data class SparklineSeries(
  val cpuHistory: List<Float> = listOf(18f, 22f, 20f, 24f, 21f),
  val ramHistory: List<Float> = listOf(58f, 60f, 59f, 61f, 60f),
  val storageHistory: List<Float> = listOf(65f, 65f, 65f, 65f, 65f),
  val networkHistory: List<Float> = listOf(10f, 24f, 18f, 35f, 28f),
)

data class DashboardUiState(
  val telemetry: DashboardState = DashboardState(),
  val network: NetworkDiagnostics = NetworkDiagnostics(),
  val preferences: UserPreferences = UserPreferences(),
  val banners: SetupBannerVisibility = SetupBannerVisibility(),
  val sparklines: SparklineSeries = SparklineSeries(),
  val activeProcesses: List<ProcessEntry> = emptyList(),
  val totalProcessCount: Int = 0,
  val latestSecurityLog: SecurityLogEntry? = null,
  val hasSecurityAlert: Boolean = false,
  val remoteConfigPolicy: RemoteConfigPolicy = RemoteConfigPolicy(),
  val dismissedMaintenanceBanner: Boolean = false,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
  @ApplicationContext private val context: Context,
  getLiveSnapshotUseCase: GetLiveSnapshotUseCase,
  networkDiagnosticsRepository: NetworkDiagnosticsRepository,
  securityRepository: SecurityRepository,
  remoteConfigRepository: RemoteConfigRepository,
  private val processRepository: ProcessRepository,
  private val preferencesRepository: PreferencesRepository,
  private val androidSystemDataSource: AndroidSystemDataSource,
  private val monitorServiceController: MonitorServiceController,
  private val systemMonitorRepository: SystemMonitorRepository,
) : ViewModel() {

  private val permissionRefreshTrigger = MutableStateFlow(0)
  private val processesFlow = MutableStateFlow<List<ProcessEntry>>(emptyList())
  private val sparklinesFlow = MutableStateFlow(SparklineSeries())
  private val dismissedMaintenanceBannerFlow = MutableStateFlow(false)
  private var lastPersistedMillis = 0L

  init {
    refreshProcesses()
  }

  private val baseSignals = combine(
    getLiveSnapshotUseCase(2000L),
    networkDiagnosticsRepository.observeNetworkDiagnostics(2500L),
    preferencesRepository.preferencesFlow,
    securityRepository.observeSecurityLogs(),
  ) { snapshot, net, prefs, logs ->
    Quad(snapshot, net, prefs, logs)
  }

  private val policyAndFlags = combine(
    remoteConfigRepository.policyFlow,
    dismissedMaintenanceBannerFlow,
  ) { policy, dismissed ->
    policy to dismissed
  }

  val uiState: StateFlow<DashboardUiState> = combine(
    baseSignals,
    processesFlow,
    permissionRefreshTrigger,
    policyAndFlags,
  ) { (snapshot, net, prefs, logs), procs, _, (policy, dismissedBanner) ->
    if (!snapshot.isFromCache && snapshot.lastUpdatedMillis - lastPersistedMillis >= 30_000L) {
      lastPersistedMillis = snapshot.lastUpdatedMillis
      viewModelScope.launch {
        runCatching {
          val live = systemMonitorRepository.collectSingleSnapshot()
          systemMonitorRepository.persistSnapshot(live)
        }
      }
    }

    sparklinesFlow.update { current ->
      val cpuVal = snapshot.cpuPercent ?: (snapshot.coreFrequencies.firstOrNull()?.currentKhz?.div(30_000f) ?: 22f)
      val ramVal = snapshot.memory.usedPercent
      val freePct = (100f - snapshot.storage.usedPercent).coerceIn(0f, 100f)
      val netVal = (net.rxKbps + net.txKbps).toFloat().coerceAtLeast(1f)
      current.copy(
        cpuHistory = (current.cpuHistory + cpuVal).takeLast(14),
        ramHistory = (current.ramHistory + ramVal).takeLast(14),
        storageHistory = (current.storageHistory + freePct).takeLast(14),
        networkHistory = (current.networkHistory + netVal).takeLast(14),
      )
    }

    val hasUsage = androidSystemDataSource.hasUsageStatsPermission()
    val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
    val ignoringBattery = androidSystemDataSource.isIgnoringBatteryOptimizations()
    val latestLog = logs.firstOrNull()
    val hasAlert = latestLog?.status?.name in setOf("CRITICAL", "WARNING")

    DashboardUiState(
      telemetry = snapshot,
      network = net,
      preferences = prefs,
      banners = SetupBannerVisibility(
        showUsageAccessCard = !hasUsage && !prefs.dismissedUsageCard,
        showNotificationCard = !hasNotifications && !prefs.dismissedNotificationCard,
        showBatteryOptimizationCard = !ignoringBattery && !prefs.dismissedBatteryCard,
      ),
      sparklines = sparklinesFlow.value,
      activeProcesses = procs.take(5),
      totalProcessCount = procs.size,
      latestSecurityLog = latestLog,
      hasSecurityAlert = hasAlert,
      remoteConfigPolicy = policy,
      dismissedMaintenanceBanner = dismissedBanner,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = DashboardUiState(),
  )

  fun refreshProcesses() {
    viewModelScope.launch {
      runCatching { processRepository.loadProcesses() }
        .onSuccess { processesFlow.value = it }
    }
  }

  fun refreshPermissionState() {
    permissionRefreshTrigger.value++
    refreshProcesses()
  }

  fun setBackgroundMonitoring(enabled: Boolean) {
    viewModelScope.launch {
      monitorServiceController.setMonitoringEnabled(enabled)
    }
  }

  fun setDarkThemeEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setDarkThemeEnabled(enabled) }
  }

  fun setDynamicColorEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setDynamicColorEnabled(enabled) }
  }

  fun dismissUsageCard() {
    viewModelScope.launch { preferencesRepository.dismissUsageCard() }
  }

  fun dismissNotificationCard() {
    viewModelScope.launch { preferencesRepository.dismissNotificationCard() }
  }

  fun dismissBatteryCard() {
    viewModelScope.launch { preferencesRepository.dismissBatteryCard() }
  }

  fun dismissMaintenanceBanner() {
    dismissedMaintenanceBannerFlow.update { true }
  }

  private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
