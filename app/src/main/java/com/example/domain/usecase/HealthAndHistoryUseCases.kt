package com.example.domain.usecase

import com.example.domain.model.HealthReport
import com.example.domain.model.SystemSnapshot
import com.example.domain.repository.HealthRepository
import com.example.domain.repository.SystemMonitorRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetHealthReportUseCase @Inject constructor(
  private val healthRepository: HealthRepository,
) {
  operator fun invoke(intervalMillis: Long = 3000L): Flow<HealthReport> =
    healthRepository.observeHealthReport(intervalMillis)
}

class ObserveHistoryUseCase @Inject constructor(
  private val systemMonitorRepository: SystemMonitorRepository,
) {
  operator fun invoke(sinceMillis: Long): Flow<List<SystemSnapshot>> =
    systemMonitorRepository.observeHistorySince(sinceMillis)
}
