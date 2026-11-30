package com.example.presentation.network

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.SpeedTestState
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.Formatters
import com.example.presentation.common.MiniSparkline
import com.example.presentation.common.ProgressMetricBar
import com.example.presentation.common.ScreenHeroHeader
import com.example.presentation.common.SegmentedHorizontalBar
import com.example.presentation.common.SignalStrengthBars
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.ui.theme.DisplayStatMedium
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun NetworkScreen(
  modifier: Modifier = Modifier,
  viewModel: NetworkViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val colors = LocalTelemetryColors.current
  val context = LocalContext.current
  val diag = uiState.diagnostics

  val (totalNum, totalUnit) = Formatters.formatBytesCompactParts(diag.totalBytesTransferred)
  val subtitle = if (diag.isConnected) {
    "${diag.transportLabel} Connected (${diag.bandLabel})"
  } else {
    "Offline · No active internet link"
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("network_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header
    item {
      ScreenHeroHeader(
        title = "Network",
        subtitle = subtitle,
        dotColor = if (diag.isConnected) MaterialTheme.colorScheme.primary else colors.ochre,
      )
    }

    // 2-Column Hero KPI Cards (Data Usage & Network State)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        BotanicalCard(
          modifier = Modifier.weight(1f),
          cornerRadius = 24.dp,
          contentPadding = 14.dp,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.innerTileSurface),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.DataUsage, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            StatusPillBadge(
              text = Formatters.formatSpeedKbps(diag.rxKbps),
              containerColor = colors.innerTileSurface,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              showDot = false,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text("Data Since Boot", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(verticalAlignment = Alignment.Bottom) {
            Text(totalNum, style = DisplayStatMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.width(3.dp))
            Text(totalUnit, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 4.dp))
          }
          Spacer(modifier = Modifier.height(8.dp))
          MiniSparkline(
            points = uiState.throughputSparkline,
            lineColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .fillMaxWidth()
              .height(26.dp),
          )
          Spacer(modifier = Modifier.height(8.dp))
          val rxFrac = if (diag.totalBytesTransferred > 0L) {
            (diag.rxBytes.toFloat() / diag.totalBytesTransferred.toFloat()).coerceIn(0.05f, 1f)
          } else {
            0.5f
          }
          ProgressMetricBar(fraction = rxFrac, fillColor = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.height(5.dp))
          Text(
            text = "Tx ${Formatters.formatSpeedKbps(diag.txKbps)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        BotanicalCard(
          modifier = Modifier.weight(1f),
          cornerRadius = 24.dp,
          contentPadding = 14.dp,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.primaryFixed),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Wifi, contentDescription = null, tint = colors.onPrimaryFixed, modifier = Modifier.size(18.dp))
            }
            StatusPillBadge(
              text = if (diag.isConnected) "Connected" else "Offline",
              containerColor = if (diag.isConnected) MaterialTheme.colorScheme.primary else colors.innerTileSurface,
              contentColor = if (diag.isConnected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              showDot = true,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text("Network State", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            text = diag.bandLabel,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(10.dp))
          SignalStrengthBars(
            activeBars = diag.signalBars,
            activeColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Signal: ${diag.signalStrengthPercent}% (${if (diag.signalStrengthPercent >= 75) "Optimal" else if (diag.isConnected) "Fair" else "None"})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Data Usage Breakdown Card
    item {
      val accentPalette = listOf(MaterialTheme.colorScheme.primary, colors.cobalt, colors.ochre)
      val bgPalette = listOf(colors.primaryFixed, colors.secondaryFixed, colors.tertiaryFixed)
      val iconList = listOf(Icons.Filled.Wifi, Icons.Filled.Download, Icons.Filled.SwapVert)

      BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Traffic Breakdown", style = MaterialTheme.typography.titleLarge)
            Text(
              text = "Live TrafficStats interface telemetry",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          StatusPillBadge(
            text = if (diag.isMetered) "Metered" else "Unmetered",
            containerColor = colors.innerTileSurface,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            showDot = false,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SegmentedHorizontalBar(
          segments = diag.categoryBreakdown.mapIndexed { idx, item ->
            item.sharePercent.coerceAtLeast(4).toFloat() to accentPalette.getOrElse(idx) { MaterialTheme.colorScheme.primary }
          },
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          diag.categoryBreakdown.forEachIndexed { idx, category ->
            val accent = accentPalette.getOrElse(idx) { MaterialTheme.colorScheme.primary }
            val badgeBg = bgPalette.getOrElse(idx) { colors.innerTileSurface }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(badgeBg),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = iconList.getOrElse(idx) { Icons.Filled.DataUsage },
                      contentDescription = null,
                      tint = accent,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(category.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                      text = category.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Row(verticalAlignment = Alignment.Bottom) {
                  Text(Formatters.formatBytes(category.bytes), style = MonoMetricMedium)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("(${category.sharePercent}%)", style = MaterialTheme.typography.labelSmall, color = accent)
                }
              }
              ProgressMetricBar(fraction = category.sharePercent / 100f, fillColor = accent, height = 6.dp)
            }
          }
        }
      }
    }

    // Access Point & Link Details Card
    item {
      BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.innerTileSurface),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Router, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text("ACCESS POINT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = diag.ssidOrCarrier,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          StatusPillBadge(
            text = if (diag.isConnected) "Active" else "Idle",
            containerColor = colors.primaryFixed,
            contentColor = colors.onPrimaryFixed,
            showDot = false,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        BotanicalInnerTile(cornerRadius = 18.dp, contentPadding = 14.dp) {
          Row(modifier = Modifier.fillMaxWidth()) {
            LinkDetailCell(label = "IP Address", value = diag.ipAddress, modifier = Modifier.weight(1f))
            LinkDetailCell(label = "Gateway", value = diag.gatewayAddress, modifier = Modifier.weight(1f))
          }
          Spacer(modifier = Modifier.height(12.dp))
          Row(modifier = Modifier.fillMaxWidth()) {
            LinkDetailCell(
              label = "Link Speed",
              value = diag.linkSpeedMbps?.let { "$it Mbps" } ?: "Unavailable",
              modifier = Modifier.weight(1f),
            )
            LinkDetailCell(
              label = "Frequency",
              value = diag.frequencyMhz?.let { "$it MHz" } ?: diag.transportLabel,
              modifier = Modifier.weight(1f),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (diag.isConnected) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = diag.securityLabel,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    // Run Speed Test Tactile Pill + Result Card (controlled by Remote Config)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (uiState.featureSpeedTestEnabled) {
          val isRunning = uiState.speedTestState is SpeedTestState.Running
          TactilePillButton(
            text = if (isRunning) "Testing Connection…" else "Run Speed Test",
            icon = Icons.Filled.Speed,
            tone = TactileButtonTone.PRIMARY,
            enabled = !isRunning,
            onClick = viewModel::runSpeedTest,
            modifier = Modifier.testTag("network_speed_test_button"),
          )
        } else {
          BotanicalCard(
            cornerRadius = 22.dp,
            contentPadding = 14.dp,
            containerColor = colors.innerTileSurface,
          ) {
            Text(
              text = stringResource(R.string.cloud_feature_disabled_speed),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        when (val st = uiState.speedTestState) {
          is SpeedTestState.Idle -> Unit
          is SpeedTestState.Running -> {
            BotanicalCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
              Text(st.stage, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.height(8.dp))
              LinearProgressIndicator(
                progress = { st.progress },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(CircleShape),
              )
            }
          }
          is SpeedTestState.Completed -> {
            val res = st.result
            BotanicalCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Speed Test Result", style = MaterialTheme.typography.titleMedium)
                StatusPillBadge(
                  text = res.serverLabel,
                  containerColor = colors.primaryFixed.copy(alpha = 0.6f),
                  contentColor = colors.onPrimaryFixed,
                  showDot = false,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                BotanicalInnerTile(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                  Text("HTTPS Latency", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text("${res.latencyMs} ms", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                BotanicalInnerTile(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                  Text("Download", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    text = String.format(Locale.US, "%.1f Mbps", res.downloadMbps),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.cobalt,
                  )
                }
              }
            }
          }
          is SpeedTestState.Failed -> {
            BotanicalCard(
              cornerRadius = 22.dp,
              contentPadding = 14.dp,
              containerColor = MaterialTheme.colorScheme.errorContainer,
            ) {
              Text(
                text = st.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }
    }

    // Data Saver Mode Card
    item {
      BotanicalCard(cornerRadius = 26.dp, contentPadding = 16.dp) {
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
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.innerTileSurface),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.DataSaverOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text("Data Saver Mode", style = MaterialTheme.typography.titleMedium)
              Text(
                text = if (uiState.preferences.dataSaverEnabled) {
                  "Reduced polling interval (${uiState.dataSaverPollSeconds}s) active"
                } else {
                  "Throttle background telemetry polling"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Switch(
            checked = uiState.preferences.dataSaverEnabled,
            onCheckedChange = viewModel::setDataSaverEnabled,
            modifier = Modifier.testTag("network_data_saver_switch"),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = {
            runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
          },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("network_system_settings_button"),
        ) {
          Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Open Android Network & Data Settings")
        }
      }
    }
  }
}

@Composable
private fun LinkDetailCell(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style = MonoMetricSmall,
      color = MaterialTheme.colorScheme.onSurface,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
