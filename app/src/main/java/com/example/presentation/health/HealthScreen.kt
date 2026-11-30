package com.example.presentation.health

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.HealthReport
import com.example.presentation.common.Formatters
import com.example.presentation.common.TelemetryCard
import com.example.presentation.common.TelemetryLineChart
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun HealthScreen(
  modifier: Modifier = Modifier,
  viewModel: HealthViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val report = uiState.report
  val colors = LocalTelemetryColors.current
  val context = LocalContext.current

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("health_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column {
        Text(
          text = "Device Health & Integrity",
          style = MaterialTheme.typography.headlineMedium,
        )
        Text(
          text = report?.let { "${it.deviceManufacturer} ${it.deviceModel} • ${it.androidVersion}" }
            ?: "Reading device telemetry...",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (report == null) {
      item {
        TelemetryCard {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.width(12.dp))
            Text("Inspecting battery, thermal sensors, and integrity...")
          }
        }
      }
    } else {
      // Battery Health Card
      item {
        TelemetryCard {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.BatteryChargingFull,
              contentDescription = "Battery icon",
              tint = colors.emerald,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Battery Diagnostics", style = MaterialTheme.typography.titleLarge)
          }
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HealthMiniMetric("Charge", "${report.batteryPercent}%", colors.emerald, Modifier.weight(1f))
            HealthMiniMetric("Health", report.batteryHealthLabel, colors.cyan, Modifier.weight(1f))
            HealthMiniMetric(
              "Temp",
              report.batteryTempCelsius?.let { String.format(Locale.US, "%.1f°C", it) } ?: "N/A",
              colors.amber,
              Modifier.weight(1f),
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "State: ${report.batteryStatusLabel}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            report.batteryVoltageMv?.let { mv ->
              Text(
                text = "Voltage: $mv mV",
                style = MonoMetricSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Thermal Zones & Live Temperature Trend Card
      item {
        TelemetryCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Thermostat,
                contentDescription = "Thermal icon",
                tint = colors.amber,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = "Thermal Sensors", style = MaterialTheme.typography.titleLarge)
            }
            Text(
              text = if (report.usingThermalFallback) "BatteryManager Fallback" else "${report.thermalZones.size} Zones",
              style = MonoMetricSmall,
              color = if (report.usingThermalFallback) colors.amber else colors.cyan,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))

          if (report.usingThermalFallback) {
            Text(
              text = "SoC /sys/class/thermal nodes are restricted on this device. Falling back to BatteryManager temperature.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              report.thermalZones.take(8).forEach { zone ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${zone.type} (${zone.zoneName})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = String.format(Locale.US, "%.1f°C", zone.tempCelsius),
                    style = MonoMetricSmall,
                    color = if (zone.tempCelsius >= 45f) colors.crimson else colors.emerald,
                  )
                }
              }
            }
          }

          if (uiState.temperatureTrend.size >= 2) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = "Session Temperature Trend (°C)",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            TelemetryLineChart(
              seriesList = listOf(uiState.temperatureTrend),
              seriesColors = listOf(colors.amber),
              chartHeight = 140.dp,
            )
          }
        }
      }

      // Root & Uptime Card
      item {
        val root = report.rootCheck
        TelemetryCard(
          borderColor = if (root.isRooted) colors.amber.copy(alpha = 0.5f) else colors.cardBorder,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = "Integrity icon",
                tint = if (root.isRooted) colors.amber else colors.emerald,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = "Integrity & Uptime", style = MaterialTheme.typography.titleLarge)
            }
            Icon(
              imageVector = if (root.isRooted) Icons.Filled.Warning else Icons.Filled.CheckCircle,
              contentDescription = if (root.isRooted) "Root detected" else "Integrity clean",
              tint = if (root.isRooted) colors.amber else colors.emerald,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = if (root.isRooted) "Root / Bootloader Modification Detected" else "Standard Non-Root Environment",
            style = MaterialTheme.typography.titleMedium,
            color = if (root.isRooted) colors.amber else colors.emerald,
          )
          Spacer(modifier = Modifier.height(6.dp))
          root.details.forEach { detail ->
            Text(
              text = "• $detail",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = null,
                tint = colors.cyan,
                modifier = Modifier.padding(end = 6.dp),
              )
              Text(
                text = "Uptime: ${Formatters.formatUptime(report.uptimeMillis)}",
                style = MonoMetricSmall,
              )
            }
            Text(
              text = "Verified Boot: ${root.verifiedBootState}",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Theme & Background Preferences
      item {
        TelemetryCard {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Palette,
              contentDescription = "Appearance",
              tint = colors.cyan,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Theme & Preferences", style = MaterialTheme.typography.titleLarge)
          }
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text("Material 3 Dynamic Color", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Blend wallpaper colors on Android 12+ instead of Telemetry Console palette",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = uiState.preferences.dynamicColorEnabled,
              onCheckedChange = viewModel::setDynamicColorEnabled,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("dynamic_color_switch"),
            )
          }
        }
      }

      // OEM Battery Optimization Survival Guide
      item {
        OemSurvivalGuideCard(
          report = report,
          onOpenBatterySettings = {
            runCatching {
              context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
          },
        )
      }
    }
  }
}

@Composable
private fun HealthMiniMetric(
  label: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MonoMetricMedium,
        color = accent,
      )
    }
  }
}

@Composable
private fun OemSurvivalGuideCard(
  report: HealthReport,
  onOpenBatterySettings: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  val mfg = report.deviceManufacturer.lowercase()
  val oemTips = when {
    mfg.contains("samsung") -> listOf(
      "Settings → Apps → DroidPulse → Battery → Unrestricted.",
      "Device Care → Battery → Background usage limits → add DroidPulse to 'Never sleeping apps'.",
    )
    mfg.contains("xiaomi") || mfg.contains("redmi") || mfg.contains("poco") -> listOf(
      "App Info → Autostart → Enable for DroidPulse.",
      "Battery saver → Select 'No restrictions' and lock DroidPulse in Recents.",
    )
    mfg.contains("oneplus") || mfg.contains("oppo") || mfg.contains("realme") -> listOf(
      "App Info → Battery usage → Enable 'Allow background activity' & 'Allow auto launch'.",
    )
    else -> listOf(
      "App Info → App battery usage → Choose 'Unrestricted' so background telemetry is not throttled by Doze.",
    )
  }

  TelemetryCard(borderColor = colors.cyan.copy(alpha = 0.35f)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.PhoneAndroid,
          contentDescription = "OEM Survival Guide",
          tint = colors.cyan,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "OEM Battery Survival Guide", style = MaterialTheme.typography.titleLarge)
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = if (report.isIgnoringBatteryOptimizations) {
        "Status: Battery optimizations disabled for DroidPulse."
      } else {
        "Status: Standard Doze/App Standby active (recommended if using background monitor)."
      },
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
      color = if (report.isIgnoringBatteryOptimizations) colors.emerald else colors.amber,
    )
    Spacer(modifier = Modifier.height(8.dp))
    oemTips.forEach { tip ->
      Text(
        text = "• $tip",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 2.dp),
      )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Button(
      onClick = onOpenBatterySettings,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("open_battery_settings_button"),
    ) {
      Text("Open Battery Optimization Settings")
    }
  }
}
