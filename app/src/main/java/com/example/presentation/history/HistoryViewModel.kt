package com.example.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.SystemSnapshot
import com.example.domain.repository.SystemMonitorRepository
import com.example.domain.usecase.ObserveHistoryUseCase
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

enum class HistoryWindow(val label: String, val durationMillis: Long) {
  ONE_HOUR("1H", 60L * 60L * 1000L),
  SIX_HOURS("6H", 6L * 60L * 60L * 1000L),
  TWENTY_FOUR_HOURS("24H", 24L * 60L * 60L * 1000L),
  SEVEN_DAYS("7D", 7L * 24L * 60L * 60L * 1000L),
}

data class HistoryUiState(
  val window: HistoryWindow = HistoryWindow.ONE_HOUR,
  val snapshots: List<SystemSnapshot> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
  private val observeHistoryUseCase: ObserveHistoryUseCase,
  private val systemMonitorRepository: SystemMonitorRepository,
) : ViewModel() {

  private val selectedWindow = MutableStateFlow(HistoryWindow.ONE_HOUR)

  val uiState: StateFlow<HistoryUiState> = selectedWindow
    .flatMapLatest { window ->
      val since = System.currentTimeMillis() - window.durationMillis
      observeHistoryUseCase(since).combine(selectedWindow) { list, activeWindow ->
        HistoryUiState(window = activeWindow, snapshots = list)
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = HistoryUiState(),
    )

  fun selectWindow(window: HistoryWindow) {
    selectedWindow.value = window
  }

  fun captureSampleNow() {
    viewModelScope.launch {
      runCatching {
        val snapshot = systemMonitorRepository.collectSingleSnapshot()
        systemMonitorRepository.persistSnapshot(snapshot)
      }
    }
  }
}
