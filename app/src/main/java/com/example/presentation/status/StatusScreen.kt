package com.example.presentation.status

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Addchart
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalGradientHeroCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.ConcentricCoreRingsGauge
import com.example.presentation.common.Formatters
import com.example.presentation.common.ProgressMetricBar
import com.example.presentation.common.ScreenHeroHeader
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.presentation.common.TelemetryLineChart
import com.example.presentation.common.formatMhzLabel
import com.example.presentation.history.HistoryWindow
import com.example.ui.theme.DisplayStatMedium
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun StatusScreen(
  onNavigateToSecurity: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: StatusViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val colors = LocalTelemetryColors.current
  val context = LocalContext.current
  val telemetry = uiState.telemetry
  val health = uiState.healthReport
  val net = uiState.network

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("status_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header + LIVE ACTIVE pill
    item {
      ScreenHeroHeader(
        title = "Status",
        subtitle = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} Telemetry",
        trailingContent = {
          StatusPillBadge(
            text = "LIVE ACTIVE",
            containerColor = colors.primaryFixed,
            contentColor = colors.onPrimaryFixed,
            showDot = true,
          )
        },
      )
    }

    // Security Status Banner + Run Deep Scan
    item {
      BotanicalGradientHeroCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(50.dp)
              .clip(CircleShape)
              .background(colors.primaryFixed),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = "Security normal badge",
              tint = colors.onPrimaryFixed,
              modifier = Modifier.size(26.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Security Status ${telemetry.healthStatus.label}",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = uiState.latestSecurityLog?.detail
                ?: "Ready to scan installed packages & certificates offline.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
        TactilePillButton(
          text = "Run Deep Scan",
          icon = Icons.Filled.Bolt,
          tone = TactileButtonTone.PRIMARY,
          onClick = onNavigateToSecurity,
          modifier = Modifier.testTag("status_run_deep_scan"),
        )
      }
    }

    // 2x2 Hardware Metric Tiles
    item {
      val (ramNum, ramUnit) = Formatters.formatBytesCompactParts(telemetry.memory.usedBytes)
      val (storNum, storUnit) = Formatters.formatBytesCompactParts(telemetry.storage.usedBytes)
      val (netNum, netUnit) = Formatters.formatBytesCompactParts(net.totalBytesTransferred)
      val cpuLabel = telemetry.cpuPercent?.let { "${it.toInt()}%" } ?: "Active"

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          StatusMetricTile(
            label = "CPU Load",
            value = cpuLabel,
            unit = "",
            subLabel = telemetry.cpuSource.take(20),
            progress = (telemetry.cpuPercent ?: 35f) / 100f,
            footerLeft = "${Runtime.getRuntime().availableProcessors()} cores",
            footerRight = telemetry.healthStatus.label,
            icon = Icons.Filled.Speed,
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          StatusMetricTile(
            label = "RAM Usage",
            value = ramNum,
            unit = ramUnit,
            subLabel = "${Formatters.formatBytes(telemetry.memory.availableBytes)} free",
            progress = telemetry.memory.usedPercent / 100f,
            footerLeft = Formatters.formatBytes(telemetry.memory.totalBytes),
            footerRight = "${telemetry.memory.usedPercent.toInt()}%",
            icon = Icons.Filled.Memory,
            accent = colors.cobalt,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          StatusMetricTile(
            label = "Storage Used",
            value = storNum,
            unit = storUnit,
            subLabel = "${Formatters.formatBytes(telemetry.storage.availableBytes)} available",
            progress = telemetry.storage.usedPercent / 100f,
            footerLeft = Formatters.formatBytes(telemetry.storage.totalBytes),
            footerRight = "${telemetry.storage.usedPercent.toInt()}%",
            icon = Icons.Filled.FolderOpen,
            accent = colors.ochre,
            modifier = Modifier.weight(1f),
          )
          StatusMetricTile(
            label = "Data Transfer",
            value = netNum,
            unit = netUnit,
            subLabel = Formatters.formatSpeedKbps(net.rxKbps),
            progress = (net.signalStrengthPercent / 100f).coerceIn(0.1f, 1f),
            footerLeft = net.transportLabel,
            footerRight = "${net.signalStrengthPercent}%",
            icon = Icons.Filled.Wifi,
            accent = colors.cobalt,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Concentric 3-Ring Core Frequencies Card
    item {
      val clusters = uiState.coreClusters
      val prime = clusters.getOrNull(0)
      val perf = clusters.getOrNull(1)
      val eff = clusters.getOrNull(2)
      val peakGhz = clusters.maxOfOrNull { it.currentGhz } ?: 2.0f

      BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Core Frequencies",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Dynamic thermal & cluster clock profile",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          StatusPillBadge(
            text = "Real-time",
            containerColor = colors.innerTileSurface,
            contentColor = MaterialTheme.colorScheme.primary,
            showDot = true,
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          ConcentricCoreRingsGauge(
            outerFraction = prime?.loadFraction ?: 0.72f,
            middleFraction = perf?.loadFraction ?: 0.56f,
            innerFraction = eff?.loadFraction ?: 0.42f,
            centerValue = formatMhzLabel(peakGhz),
            centerUnit = "GHz",
            centerCaption = "Peak cluster freq",
            badgeLabel = "${Runtime.getRuntime().availableProcessors()}C",
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val clusterColors = listOf(MaterialTheme.colorScheme.primary, colors.cobalt, colors.ochre)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          clusters.forEachIndexed { idx, cluster ->
            BotanicalInnerTile(cornerRadius = 16.dp, contentPadding = 12.dp) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(clusterColors.getOrElse(idx) { MaterialTheme.colorScheme.primary }),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = cluster.name,
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = cluster.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = "${formatMhzLabel(cluster.currentGhz)} GHz",
                  style = MonoMetricMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    // Battery & Thermal Diagnostics Card (preserved from Health)
    if (health != null) {
      item {
        BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.BatteryChargingFull,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Battery & Thermals",
                style = MaterialTheme.typography.titleLarge,
              )
            }
            StatusPillBadge(
              text = health.batteryHealthLabel,
              containerColor = colors.primaryFixed.copy(alpha = 0.6f),
              contentColor = colors.onPrimaryFixed,
              showDot = false,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            BotanicalInnerTile(modifier = Modifier.weight(1f), contentPadding = 10.dp) {
              Text("Charge", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("${health.batteryPercent}%", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
              Text(health.batteryStatusLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BotanicalInnerTile(modifier = Modifier.weight(1f), contentPadding = 10.dp) {
              Text("Temp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = health.batteryTempCelsius?.let { String.format(Locale.US, "%.1f°C", it) } ?: "--",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ochre,
              )
              Text(
                text = if (health.usingThermalFallback) "Battery sensor" else "${health.thermalZones.size} zones",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            BotanicalInnerTile(modifier = Modifier.weight(1f), contentPadding = 10.dp) {
              Text("Voltage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = health.batteryVoltageMv?.let { "${it}mV" } ?: "--",
                style = MaterialTheme.typography.titleMedium,
                color = colors.cobalt,
              )
              Text("Uptime ${Formatters.formatUptime(health.uptimeMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }

          if (health.thermalZones.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.DeviceThermostat, contentDescription = null, tint = colors.ochre, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Active Thermal Zones", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(6.dp))
            health.thermalZones.take(4).forEach { zone ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(zone.type, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                  text = String.format(Locale.US, "%.1f°C", zone.tempCelsius),
                  style = MonoMetricSmall,
                  color = if (zone.tempCelsius >= 45f) colors.crimson else colors.ochre,
                )
              }
            }
          }
        }
      }

      // Root & Verified Boot Integrity Card
      item {
        val root = health.rootCheck
        BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(8.dp))
              Text("System Integrity", style = MaterialTheme.typography.titleLarge)
            }
            StatusPillBadge(
              text = if (root.isRooted) "Modified" else "Verified",
              containerColor = if (root.isRooted) MaterialTheme.colorScheme.errorContainer else colors.primaryFixed,
              contentColor = if (root.isRooted) MaterialTheme.colorScheme.onErrorContainer else colors.onPrimaryFixed,
              showDot = true,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Android ${health.androidVersion} · Boot state: ${root.verifiedBootState} · Battery optimization: ${if (health.isIgnoringBatteryOptimizations) "Unrestricted" else "Standard"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(6.dp))
          root.details.forEach { detail ->
            Text(
              text = "• $detail",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = {
              val intent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
              )
              runCatching { context.startActivity(intent) }
                .onFailure {
                  runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                }
            },
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("status_battery_opt_button"),
          ) {
            Text("Configure OEM Battery Survival")
          }
        }
      }
    }

    // 7-Day Telemetry History Card (Vico Charts preserved)
    item {
      val snapshots = uiState.historySnapshots
      BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Telemetry History", style = MaterialTheme.typography.titleLarge)
            Text(
              text = "${snapshots.size} Room samples in ${uiState.historyWindow.label}",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = viewModel::captureSampleNow,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("record_snapshot_button"),
          ) {
            Icon(Icons.Filled.Addchart, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Capture")
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HistoryWindow.entries.forEach { window ->
            FilterChip(
              selected = uiState.historyWindow == window,
              onClick = { viewModel.selectHistoryWindow(window) },
              label = { Text(window.label) },
              modifier = Modifier.testTag("history_window_${window.label}"),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (snapshots.size < 2) {
          BotanicalInnerTile(cornerRadius = 18.dp, contentPadding = 16.dp) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Timeline,
                contentDescription = "Collecting telemetry history",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
              )
              Text(
                text = "Collecting Baseline Samples",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = "Tap Capture twice to render live Vico RAM, CPU & Thermal trend lines.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          val ramSeries = snapshots.map { it.memory.usedPercent }
          val cpuSeries = snapshots.mapNotNull { it.cpuPercent }
          val tempSeries = snapshots.mapNotNull { it.batteryTempCelsius }

          Text(
            text = if (cpuSeries.size >= 2) "CPU & RAM Utilization (%)" else "RAM Utilization (%)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(8.dp))
          val series = if (cpuSeries.size >= 2) listOf(cpuSeries, ramSeries) else listOf(ramSeries)
          val lineColors = if (cpuSeries.size >= 2) {
            listOf(MaterialTheme.colorScheme.primary, colors.cobalt)
          } else {
            listOf(colors.cobalt)
          }
          TelemetryLineChart(
            seriesList = series,
            seriesColors = lineColors,
            chartHeight = 165.dp,
          )

          if (tempSeries.size >= 2) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = "Thermal History (°C)",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            TelemetryLineChart(
              seriesList = listOf(tempSeries),
              seriesColors = listOf(colors.ochre),
              chartHeight = 140.dp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatusMetricTile(
  label: String,
  value: String,
  unit: String,
  subLabel: String,
  progress: Float,
  footerLeft: String,
  footerRight: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  BotanicalCard(
    modifier = modifier,
    cornerRadius = 22.dp,
    contentPadding = 14.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.Bottom) {
      Text(
        text = value,
        style = DisplayStatMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (unit.isNotEmpty()) {
        Spacer(modifier = Modifier.width(3.dp))
        Text(
          text = unit,
          style = MaterialTheme.typography.labelLarge,
          color = accent,
          modifier = Modifier.padding(bottom = 3.dp),
        )
      }
    }
    Text(
      text = subLabel,
      style = MaterialTheme.typography.bodySmall,
      color = accent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(10.dp))
    ProgressMetricBar(fraction = progress, fillColor = accent)
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = footerLeft,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = footerRight,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
