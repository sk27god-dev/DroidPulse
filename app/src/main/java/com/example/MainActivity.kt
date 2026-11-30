package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.domain.model.AuthUser
import com.example.domain.repository.CloudSyncRepository
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.RemoteConfigRepository
import com.example.domain.repository.SystemMonitorRepository
import com.example.domain.repository.UserPreferences
import com.example.presentation.auth.AuthScreen
import com.example.presentation.auth.observeAuthState
import com.example.presentation.auth.signOutGoogleSession
import com.example.presentation.auth.toDomainAuthUser
import com.example.presentation.navigation.DroidPulseAppScaffold
import com.example.service.MonitorServiceController
import com.example.ui.theme.DroidPulseTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

  @Inject
  lateinit var preferencesRepository: PreferencesRepository

  @Inject
  lateinit var monitorServiceController: MonitorServiceController

  @Inject
  lateinit var cloudSyncRepository: CloudSyncRepository

  @Inject
  lateinit var remoteConfigRepository: RemoteConfigRepository

  @Inject
  lateinit var systemMonitorRepository: SystemMonitorRepository

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )
    setContent {
      val prefs by preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = UserPreferences(),
      )
      val authFlow = remember { observeAuthState(this@MainActivity) }
      val firebaseUser by authFlow.collectAsStateWithLifecycle(initialValue = null)
      val currentUser = remember(firebaseUser) { firebaseUser?.toDomainAuthUser() }
      val credentialManager = remember { CredentialManager.create(this@MainActivity) }
      val windowSizeClass = calculateWindowSizeClass(this)

      SideEffect {
        val barStyle = if (prefs.darkThemeEnabled) {
          SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
          statusBarStyle = barStyle,
          navigationBarStyle = barStyle,
        )
      }

      DroidPulseTheme(
        darkTheme = prefs.darkThemeEnabled,
        useDynamicColor = prefs.dynamicColorEnabled,
      ) {
        DroidPulseRootContent(
          currentUser = currentUser,
          widthSizeClass = windowSizeClass.widthSizeClass,
          preferences = prefs,
          onUserSessionActive = { activeUser ->
            cloudSyncRepository.upsertUserProfile(activeUser)
            remoteConfigRepository.fetchAndActivate(forceRefresh = false)
            runCatching { systemMonitorRepository.collectSingleSnapshot() }
              .onSuccess { snapshot -> cloudSyncRepository.upsertCurrentDevice(snapshot) }
            cloudSyncRepository.observeSyncedPreferences(activeUser.uid)
              .catch { err ->
                val firestoreErr = unwrapFirestoreError(err)
                if (firestoreErr == null && err is CancellationException) throw err
              }
              .collect { remotePrefs ->
                if (remotePrefs != null) {
                  preferencesRepository.applySyncedPreferences(remotePrefs)
                }
              }
          },
          onToggleDarkTheme = { enabled ->
            lifecycleScope.launch { preferencesRepository.setDarkThemeEnabled(enabled) }
          },
          onToggleDynamicColor = { enabled ->
            lifecycleScope.launch { preferencesRepository.setDynamicColorEnabled(enabled) }
          },
          onToggleBackgroundMonitor = { enabled ->
            lifecycleScope.launch { monitorServiceController.setMonitoringEnabled(enabled) }
          },
          onToggleDataSaver = { enabled ->
            lifecycleScope.launch { preferencesRepository.setDataSaverEnabled(enabled) }
          },
          onSignOut = {
            signOutGoogleSession(
              credentialManager = credentialManager,
              scope = lifecycleScope,
            )
          },
        )
      }
    }
  }
}

@Composable
internal fun DroidPulseRootContent(
  currentUser: AuthUser?,
  widthSizeClass: WindowWidthSizeClass,
  preferences: UserPreferences,
  onUserSessionActive: suspend (AuthUser) -> Unit,
  onToggleDarkTheme: (Boolean) -> Unit,
  onToggleDynamicColor: (Boolean) -> Unit,
  onToggleBackgroundMonitor: (Boolean) -> Unit,
  onToggleDataSaver: (Boolean) -> Unit,
  onSignOut: () -> Unit,
) {
  if (currentUser == null) {
    AuthScreen(
      onAuthSuccess = {
        // Firebase AuthStateListener automatically emits the signed-in user into MainActivity
      },
    )
  } else {
    key(currentUser.uid) {
      LaunchedEffect(currentUser.uid) {
        onUserSessionActive(currentUser)
      }
      DroidPulseAppScaffold(
        widthSizeClass = widthSizeClass,
        currentUser = currentUser,
        preferences = preferences,
        onToggleDarkTheme = onToggleDarkTheme,
        onToggleDynamicColor = onToggleDynamicColor,
        onToggleBackgroundMonitor = onToggleBackgroundMonitor,
        onToggleDataSaver = onToggleDataSaver,
        onSignOut = onSignOut,
      )
    }
  }
}
