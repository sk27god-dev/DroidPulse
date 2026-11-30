package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.SystemSnapshot
import com.example.domain.repository.PreferencesRepository
import com.example.domain.repository.SystemMonitorRepository
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MonitorForegroundService : Service() {

  @Inject lateinit var systemMonitorRepository: SystemMonitorRepository
  @Inject lateinit var preferencesRepository: PreferencesRepository

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var monitorJob: Job? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      serviceScope.launch {
        preferencesRepository.setBackgroundMonitorEnabled(false)
        stopSelf()
      }
      return START_NOT_STICKY
    }

    val notification = buildNotification(null)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }

    startSamplingLoop()
    return START_STICKY
  }

  private fun startSamplingLoop() {
    if (monitorJob?.isActive == true) return
    monitorJob = serviceScope.launch {
      var tick = 0
      runCatching {
        systemMonitorRepository.observeLiveSnapshots(2000L).collect { snapshot ->
          updateNotification(snapshot)
          if (tick % 15 == 0) {
            runCatching {
              systemMonitorRepository.persistSnapshot(snapshot)
              val sevenDaysAgo = System.currentTimeMillis() - SEVEN_DAYS_MILLIS
              systemMonitorRepository.pruneHistoryOlderThan(sevenDaysAgo)
            }
          }
          tick++
        }
      }
    }
  }

  override fun onTimeout(startId: Int, fgsType: Int) {
    // Android 15+ (API 35) enforces a 6-hour limit per 24h for dataSync FGS.
    // Stop cleanly and reflect the state in DataStore so the UI stays honest.
    serviceScope.launch {
      preferencesRepository.setBackgroundMonitorEnabled(false)
    }
    stopSelf()
  }

  override fun onDestroy() {
    monitorJob?.cancel()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun updateNotification(snapshot: SystemSnapshot) {
    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    runCatching {
      manager.notify(NOTIFICATION_ID, buildNotification(snapshot))
    }
  }

  private fun buildNotification(snapshot: SystemSnapshot?): Notification {
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val openPending = PendingIntent.getActivity(
      this,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val stopIntent = Intent(this, MonitorForegroundService::class.java).apply {
      action = ACTION_STOP
    }
    val stopPending = PendingIntent.getService(
      this,
      1,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val contentText = if (snapshot == null) {
      getString(R.string.monitor_notification_text)
    } else {
      val cpu = snapshot.cpuPercent?.let { String.format(Locale.US, "CPU %.0f%%", it) } ?: "CPU --"
      val ram = String.format(Locale.US, "RAM %.0f%%", snapshot.memory.usedPercent)
      val temp = snapshot.batteryTempCelsius?.let { String.format(Locale.US, "%.1f°C", it) } ?: "--°C"
      "$cpu  •  $ram  •  $temp"
    }

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_pulse)
      .setContentTitle(getString(R.string.monitor_notification_title))
      .setContentText(contentText)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setContentIntent(openPending)
      .addAction(0, getString(R.string.monitor_stop_action), stopPending)
      .build()
  }

  companion object {
    const val CHANNEL_ID = "droidpulse_telemetry_channel"
    const val NOTIFICATION_ID = 1042
    const val ACTION_STOP = "com.example.service.ACTION_STOP_MONITOR"
    private const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L
  }
}
