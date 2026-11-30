package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

  @Inject lateinit var preferencesRepository: PreferencesRepository

  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (prefs.backgroundMonitorEnabled) {
          val serviceIntent = Intent(context, MonitorForegroundService::class.java)
          runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
