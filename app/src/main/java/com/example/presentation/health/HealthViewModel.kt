package com.example.presentation.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.HealthReport
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.UserPreferences
import com.example.domain.usecase.GetHealthReportUseCase
import com.example.service.MonitorServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HealthUiState(
  val report: HealthReport? = null,
  val temperatureTrend: List<Float> = emptyList(),
  val preferences: UserPreferences = UserPreferences(),
)

@HiltViewModel
class HealthViewModel @Inject constructor(
  getHealthReportUseCase: GetHealthReportUseCase,
  private val preferencesRepository: PreferencesRepository,
  private val monitorServiceController: MonitorServiceController,
) : ViewModel() {

  private val tempBuffer = MutableStateFlow<List<Float>>(emptyList())

  val uiState: StateFlow<HealthUiState> = combine(
    getHealthReportUseCase(3000L),
    tempBuffer,
    preferencesRepository.preferencesFlow,
  ) { report, trend, prefs ->
    val currentTemp = report.thermalZones.maxOfOrNull { it.tempCelsius } ?: report.batteryTempCelsius
    if (currentTemp != null) {
      val last = trend.lastOrNull()
      if (trend.size < 2 || last == null || trend.size < 24) {
        tempBuffer.update { (it + currentTemp).takeLast(24) }
      }
    }
    HealthUiState(
      report = report,
      temperatureTrend = tempBuffer.value,
      preferences = prefs,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = HealthUiState(),
  )

  fun setDynamicColorEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setDynamicColorEnabled(enabled)
    }
  }

  fun setBackgroundMonitoring(enabled: Boolean) {
    viewModelScope.launch {
      monitorServiceController.setMonitoringEnabled(enabled)
    }
  }
}
