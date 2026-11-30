package com.example.data.repository

import com.example.data.local.PreferencesDataSource
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.UserPreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
  private val preferencesDataSource: PreferencesDataSource,
  private val cloudSyncRepository: CloudSyncRepository,
) : PreferencesRepository {

  override val preferencesFlow: Flow<UserPreferences> = preferencesDataSource.preferencesFlow

  private suspend fun pushCloudPreferences() {
    try {
      val latest = preferencesDataSource.preferencesFlow.first()
      cloudSyncRepository.syncPreferences(latest)
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      // Local DataStore update remains authoritative offline
    }
  }

  override suspend fun setBackgroundMonitorEnabled(enabled: Boolean) {
    preferencesDataSource.setBackgroundMonitorEnabled(enabled)
    pushCloudPreferences()
  }

  override suspend fun setDynamicColorEnabled(enabled: Boolean) {
    preferencesDataSource.setDynamicColorEnabled(enabled)
    pushCloudPreferences()
  }

  override suspend fun setDarkThemeEnabled(enabled: Boolean) {
    preferencesDataSource.setDarkThemeEnabled(enabled)
    pushCloudPreferences()
  }

  override suspend fun setDataSaverEnabled(enabled: Boolean) {
    preferencesDataSource.setDataSaverEnabled(enabled)
    pushCloudPreferences()
  }

  override suspend fun applySyncedPreferences(preferences: UserPreferences) {
    val current = preferencesDataSource.preferencesFlow.first()
    if (current.darkThemeEnabled != preferences.darkThemeEnabled) {
      preferencesDataSource.setDarkThemeEnabled(preferences.darkThemeEnabled)
    }
    if (current.dynamicColorEnabled != preferences.dynamicColorEnabled) {
      preferencesDataSource.setDynamicColorEnabled(preferences.dynamicColorEnabled)
    }
    if (current.backgroundMonitorEnabled != preferences.backgroundMonitorEnabled) {
      preferencesDataSource.setBackgroundMonitorEnabled(preferences.backgroundMonitorEnabled)
    }
    if (current.dataSaverEnabled != preferences.dataSaverEnabled) {
      preferencesDataSource.setDataSaverEnabled(preferences.dataSaverEnabled)
    }
  }

  override suspend fun dismissUsageCard() {
    preferencesDataSource.dismissUsageCard()
  }

  override suspend fun dismissNotificationCard() {
    preferencesDataSource.dismissNotificationCard()
  }

  override suspend fun dismissBatteryCard() {
    preferencesDataSource.dismissBatteryCard()
  }

  override suspend fun applySyncedPreferencesLocally(preferences: UserPreferences) {
    val current = preferencesDataSource.preferencesFlow.first()
    if (current.darkThemeEnabled != preferences.darkThemeEnabled) {
      preferencesDataSource.setDarkThemeEnabled(preferences.darkThemeEnabled)
    }
    if (current.dynamicColorEnabled != preferences.dynamicColorEnabled) {
      preferencesDataSource.setDynamicColorEnabled(preferences.dynamicColorEnabled)
    }
    if (current.backgroundMonitorEnabled != preferences.backgroundMonitorEnabled) {
      preferencesDataSource.setBackgroundMonitorEnabled(preferences.backgroundMonitorEnabled)
    }
    if (current.dataSaverEnabled != preferences.dataSaverEnabled) {
      preferencesDataSource.setDataSaverEnabled(preferences.dataSaverEnabled)
    }
  }
}
