package com.example.presentation.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.NetworkDiagnostics
import com.example.domain.model.SpeedTestState
import com.example.domain.repository.NetworkDiagnosticsRepository
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NetworkUiState(
  val diagnostics: NetworkDiagnostics = NetworkDiagnostics(),
  val throughputSparkline: List<Float> = listOf(4f, 8f, 12f, 9f, 14f),
  val speedTestState: SpeedTestState = SpeedTestState.Idle,
  val preferences: UserPreferences = UserPreferences(),
  val featureSpeedTestEnabled: Boolean = true,
  val dataSaverPollSeconds: Int = 5,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NetworkViewModel @Inject constructor(
  private val networkDiagnosticsRepository: NetworkDiagnosticsRepository,
  private val preferencesRepository: PreferencesRepository,
  remoteConfigRepository: RemoteConfigRepository,
) : ViewModel() {

  private val speedTestFlow = MutableStateFlow<SpeedTestState>(SpeedTestState.Idle)
  private val sparklineFlow = MutableStateFlow(listOf(6f, 12f, 9f, 18f, 15f))
  private var speedTestJob: Job? = null

  private val diagnosticsFlow = combine(
    preferencesRepository.preferencesFlow,
    remoteConfigRepository.policyFlow,
  ) { prefs, policy ->
    if (prefs.dataSaverEnabled) policy.dataSaverPollIntervalMs else policy.telemetryPollIntervalMs
  }.flatMapLatest { interval ->
    networkDiagnosticsRepository.observeNetworkDiagnostics(interval.coerceIn(1000L, 30_000L))
  }

  val uiState: StateFlow<NetworkUiState> = combine(
    diagnosticsFlow,
    speedTestFlow,
    preferencesRepository.preferencesFlow,
    remoteConfigRepository.policyFlow,
  ) { diag, speedState, prefs, policy ->
    val throughput = (diag.rxKbps + diag.txKbps).toFloat().coerceAtLeast(1f)
    sparklineFlow.update { (it + throughput).takeLast(14) }
    NetworkUiState(
      diagnostics = diag,
      throughputSparkline = sparklineFlow.value,
      speedTestState = speedState,
      preferences = prefs,
      featureSpeedTestEnabled = policy.featureSpeedTestEnabled,
      dataSaverPollSeconds = (policy.dataSaverPollIntervalMs / 1000L).toInt().coerceAtLeast(1),
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = NetworkUiState(),
  )

  fun runSpeedTest() {
    speedTestJob?.cancel()
    speedTestJob = viewModelScope.launch {
      networkDiagnosticsRepository.runSpeedTest().collect { state ->
        speedTestFlow.value = state
      }
    }
  }

  fun setDataSaverEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setDataSaverEnabled(enabled)
    }
  }
}
