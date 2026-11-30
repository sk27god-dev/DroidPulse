package com.example.presentation.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.MemoryBreakdown
import com.example.domain.model.ProcessEntry
import com.example.domain.model.RamSweepResult
import com.example.domain.repository.ProcessRepository
import com.example.domain.repository.SystemMonitorRepository
import com.example.domain.usecase.GetLiveSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ConsumerSortMode(val label: String) {
  FOOTPRINT("By Footprint"),
  PERMISSIONS("By Permissions"),
}

data class MemoryUiState(
  val memory: MemoryBreakdown = MemoryBreakdown(0L, 0L, 0L, 0L, 0L, "Loading"),
  val totalSparkline: List<Float> = listOf(60f, 61f, 60f, 62f, 61f),
  val availableSparkline: List<Float> = listOf(40f, 39f, 40f, 38f, 39f),
  val consumers: List<ProcessEntry> = emptyList(),
  val totalActivePackages: Int = 0,
  val sortMode: ConsumerSortMode = ConsumerSortMode.FOOTPRINT,
  val isSweeping: Boolean = false,
  val lastSweepResult: RamSweepResult? = null,
)

@HiltViewModel
class MemoryViewModel @Inject constructor(
  getLiveSnapshotUseCase: GetLiveSnapshotUseCase,
  private val systemMonitorRepository: SystemMonitorRepository,
  private val processRepository: ProcessRepository,
) : ViewModel() {

  private val consumersFlow = MutableStateFlow<List<ProcessEntry>>(emptyList())
  private val sortModeFlow = MutableStateFlow(ConsumerSortMode.FOOTPRINT)
  private val isSweepingFlow = MutableStateFlow(false)
  private val lastSweepFlow = MutableStateFlow<RamSweepResult?>(null)
  private val totalSparkFlow = MutableStateFlow(listOf(55f, 56f, 57f, 56f, 58f))
  private val availSparkFlow = MutableStateFlow(listOf(45f, 44f, 43f, 44f, 42f))

  init {
    refreshConsumers()
  }

  val uiState: StateFlow<MemoryUiState> = combine(
    getLiveSnapshotUseCase(2000L),
    consumersFlow,
    sortModeFlow,
    isSweepingFlow,
    lastSweepFlow,
  ) { snap, consumers, sortMode, sweeping, sweepResult ->
    val mem = snap.memory
    val usedPct = mem.usedPercent.coerceIn(0f, 100f)
    val freePct = (100f - usedPct).coerceIn(0f, 100f)

    totalSparkFlow.update { (it + usedPct).takeLast(14) }
    availSparkFlow.update { (it + freePct).takeLast(14) }

    val sorted = when (sortMode) {
      ConsumerSortMode.FOOTPRINT -> consumers.sortedByDescending { it.footprintBytes }
      ConsumerSortMode.PERMISSIONS -> consumers.sortedByDescending { it.totalPermissionCount }
    }

    MemoryUiState(
      memory = mem,
      totalSparkline = totalSparkFlow.value,
      availableSparkline = availSparkFlow.value,
      consumers = sorted.take(6),
      totalActivePackages = consumers.size,
      sortMode = sortMode,
      isSweeping = sweeping,
      lastSweepResult = sweepResult,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = MemoryUiState(),
  )

  fun refreshConsumers() {
    viewModelScope.launch {
      runCatching { processRepository.loadProcesses() }
        .onSuccess { consumersFlow.value = it }
    }
  }

  fun toggleSortMode() {
    sortModeFlow.update {
      if (it == ConsumerSortMode.FOOTPRINT) ConsumerSortMode.PERMISSIONS else ConsumerSortMode.FOOTPRINT
    }
  }

  fun runSmartRamSweep() {
    if (isSweepingFlow.value) return
    viewModelScope.launch {
      isSweepingFlow.value = true
      val result = runCatching { systemMonitorRepository.performCacheSweep() }.getOrNull()
      lastSweepFlow.value = result
      isSweepingFlow.value = false
      refreshConsumers()
    }
  }
}
