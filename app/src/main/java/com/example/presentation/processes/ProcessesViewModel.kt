package com.example.presentation.processes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.CoreClusterSummary
import com.example.domain.model.ProcessDetail
import com.example.domain.model.ProcessEntry
import com.example.domain.model.ProcessStatus
import com.example.domain.repository.ProcessRepository
import com.example.domain.repository.SecurityRepository
import com.example.domain.usecase.DashboardState
import com.example.domain.usecase.GetLiveSnapshotUseCase
import com.example.presentation.common.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProcessFilterChip(val label: String) {
  ALL("All Processes"),
  ACTIVE("Active"),
  USER("User Apps"),
  SYSTEM("System"),
}

enum class ProcessSortOption(val label: String) {
  FOOTPRINT("Sort: Footprint"),
  PERMISSIONS("Sort: Permissions"),
  NAME("Sort: Name"),
}

data class ProcessesUiState(
  val allProcesses: List<ProcessEntry> = emptyList(),
  val filteredProcesses: List<ProcessEntry> = emptyList(),
  val searchQuery: String = "",
  val filter: ProcessFilterChip = ProcessFilterChip.ALL,
  val sortOption: ProcessSortOption = ProcessSortOption.FOOTPRINT,
  val telemetry: DashboardState = DashboardState(),
  val isSecurityClean: Boolean = true,
  val isLoading: Boolean = true,
)

data class ProcessInspectorUiState(
  val detail: ProcessDetail? = null,
  val coreClusters: List<CoreClusterSummary> = emptyList(),
  val cpuPercent: Float? = null,
  val isLoading: Boolean = true,
  val showPermissionsPanel: Boolean = false,
)

@HiltViewModel
class ProcessesViewModel @Inject constructor(
  private val processRepository: ProcessRepository,
  getLiveSnapshotUseCase: GetLiveSnapshotUseCase,
  securityRepository: SecurityRepository,
) : ViewModel() {

  private val rawProcessesFlow = MutableStateFlow<List<ProcessEntry>>(emptyList())
  private val isLoadingFlow = MutableStateFlow(true)
  private val searchQueryFlow = MutableStateFlow("")
  private val filterFlow = MutableStateFlow(ProcessFilterChip.ALL)
  private val sortFlow = MutableStateFlow(ProcessSortOption.FOOTPRINT)

  private val _inspectorState = MutableStateFlow(ProcessInspectorUiState())
  val inspectorState: StateFlow<ProcessInspectorUiState> = _inspectorState.asStateFlow()

  init {
    refreshProcesses()
  }

  private val controlsFlow = combine(
    searchQueryFlow,
    filterFlow,
    sortFlow,
  ) { query, filter, sort ->
    Triple(query, filter, sort)
  }

  val uiState: StateFlow<ProcessesUiState> = combine(
    rawProcessesFlow,
    isLoadingFlow,
    controlsFlow,
    getLiveSnapshotUseCase(2500L),
    securityRepository.observeSecurityLogs(),
  ) { all, loading, (query, filter, sort), snap, logs ->
    val filtered = all
      .filter { entry ->
        when (filter) {
          ProcessFilterChip.ALL -> true
          ProcessFilterChip.ACTIVE -> entry.status == ProcessStatus.FOREGROUND || entry.status == ProcessStatus.RUNNING
          ProcessFilterChip.USER -> !entry.isSystemApp
          ProcessFilterChip.SYSTEM -> entry.isSystemApp
        }
      }
      .filter { entry ->
        query.isBlank() ||
          entry.appName.contains(query, ignoreCase = true) ||
          entry.packageName.contains(query, ignoreCase = true)
      }
      .let { list ->
        when (sort) {
          ProcessSortOption.FOOTPRINT -> list.sortedByDescending { it.footprintBytes }
          ProcessSortOption.PERMISSIONS -> list.sortedByDescending { it.dangerousPermissionCount * 10 + it.totalPermissionCount }
          ProcessSortOption.NAME -> list.sortedBy { it.appName.lowercase() }
        }
      }

    // Keep inspector's live CPU clusters updated when inspecting
    val clusters = Formatters.buildCoreClusters(snap.coreFrequencies, snap.cpuPercent)
    _inspectorState.update { it.copy(coreClusters = clusters, cpuPercent = snap.cpuPercent) }

    val latest = logs.firstOrNull()
    val clean = latest == null || latest.status.name !in setOf("CRITICAL", "WARNING")

    ProcessesUiState(
      allProcesses = all,
      filteredProcesses = filtered,
      searchQuery = query,
      filter = filter,
      sortOption = sort,
      telemetry = snap,
      isSecurityClean = clean,
      isLoading = loading,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = ProcessesUiState(),
  )

  fun refreshProcesses() {
    viewModelScope.launch {
      isLoadingFlow.value = true
      runCatching { processRepository.loadProcesses() }
        .onSuccess { rawProcessesFlow.value = it }
      isLoadingFlow.value = false
    }
  }

  fun onSearchQueryChanged(query: String) {
    searchQueryFlow.value = query
  }

  fun onSelectFilter(filter: ProcessFilterChip) {
    filterFlow.value = filter
  }

  fun cycleSortOption() {
    sortFlow.update { current ->
      val values = ProcessSortOption.entries
      values[(values.indexOf(current) + 1) % values.size]
    }
  }

  fun loadProcessDetail(packageName: String) {
    viewModelScope.launch {
      _inspectorState.update { it.copy(isLoading = true, showPermissionsPanel = false) }
      val detail = runCatching { processRepository.getProcessDetail(packageName) }.getOrNull()
      _inspectorState.update { it.copy(detail = detail, isLoading = false) }
    }
  }

  fun togglePermissionsPanel() {
    _inspectorState.update { it.copy(showPermissionsPanel = !it.showPermissionsPanel) }
  }
}
