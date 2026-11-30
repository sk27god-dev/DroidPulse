package com.example.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Addchart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.presentation.common.Formatters
import com.example.presentation.common.TelemetryCard
import com.example.presentation.common.TelemetryLineChart
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricSmall

@Composable
fun HistoryScreen(
  modifier: Modifier = Modifier,
  viewModel: HistoryViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val colors = LocalTelemetryColors.current
  val snapshots = uiState.snapshots

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Telemetry History",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "${snapshots.size} persisted samples in ${uiState.window.label} window",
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
          Icon(Icons.Filled.Addchart, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Capture")
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HistoryWindow.entries.forEach { window ->
          FilterChip(
            selected = uiState.window == window,
            onClick = { viewModel.selectWindow(window) },
            label = { Text(window.label) },
            modifier = Modifier.testTag("history_window_${window.label}"),
          )
        }
      }
    }

    if (snapshots.size < 2) {
      item {
        TelemetryCard {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Timeline,
              contentDescription = "No history chart yet",
              tint = colors.cyan,
              modifier = Modifier.size(44.dp),
            )
            Text(
              text = "Collecting Baseline Samples",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Charts appear once at least 2 telemetry samples are saved to Room. Tap Capture twice or enable Background Telemetry on the Dashboard.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = viewModel::captureSampleNow,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("empty_capture_snapshot_button"),
            ) {
              Text("Capture Sample Now")
            }
          }
        }
      }
    } else {
      val ramSeries = snapshots.map { it.memory.usedPercent }
      val cpuSeries = snapshots.mapNotNull { it.cpuPercent }
      val tempSeries = snapshots.mapNotNull { it.batteryTempCelsius }
      val rxSeries = snapshots.map { it.network.rxKbps.toFloat() }
      val txSeries = snapshots.map { it.network.txKbps.toFloat() }

      item {
        TelemetryCard {
          Text(
            text = if (cpuSeries.size == snapshots.size) "CPU & RAM Utilization (%)" else "RAM Utilization (%)",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "${Formatters.formatTimeShort(snapshots.first().timestampMillis)} → ${Formatters.formatTimeShort(snapshots.last().timestampMillis)}",
            style = MonoMetricSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          val series = if (cpuSeries.size >= 2) listOf(cpuSeries, ramSeries) else listOf(ramSeries)
          val lineColors = if (cpuSeries.size >= 2) listOf(colors.cyan, colors.emerald) else listOf(colors.emerald)
          TelemetryLineChart(
            seriesList = series,
            seriesColors = lineColors,
            chartHeight = 190.dp,
          )
        }
      }

      if (tempSeries.size >= 2) {
        item {
          TelemetryCard {
            Text(
              text = "Thermal History (°C)",
              style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(10.dp))
            TelemetryLineChart(
              seriesList = listOf(tempSeries),
              seriesColors = listOf(colors.amber),
              chartHeight = 170.dp,
            )
          }
        }
      }

      item {
        TelemetryCard {
          Text(
            text = "Network Rx / Tx (KB/s)",
            style = MaterialTheme.typography.titleLarge,
          )
          Spacer(modifier = Modifier.height(10.dp))
          TelemetryLineChart(
            seriesList = listOf(rxSeries, txSeries),
            seriesColors = listOf(colors.cyan, colors.emerald),
            chartHeight = 170.dp,
          )
        }
      }
    }
  }
}
