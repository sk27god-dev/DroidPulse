package com.example.data.repository

import com.example.data.source.network.NetworkDiagnosticsDataSource
import com.example.domain.model.NetworkDiagnostics
import com.example.domain.model.SpeedTestState
import com.example.domain.repository.NetworkDiagnosticsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

@Singleton
class NetworkDiagnosticsRepositoryImpl @Inject constructor(
  private val dataSource: NetworkDiagnosticsDataSource,
) : NetworkDiagnosticsRepository {

  override fun observeNetworkDiagnostics(intervalMillis: Long): Flow<NetworkDiagnostics> = flow {
    while (currentCoroutineContext().isActive) {
      runCatching { dataSource.readDiagnostics() }
        .onSuccess { emit(it) }
      delay(intervalMillis)
    }
  }.flowOn(Dispatchers.IO)

  override fun runSpeedTest(): Flow<SpeedTestState> = dataSource.runSpeedTestFlow()
}
