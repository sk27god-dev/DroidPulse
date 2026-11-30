package com.example.presentation.memory

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ProcessEntry
import com.example.domain.model.ProcessStatus
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.Formatters
import com.example.presentation.common.MiniSparkline
import com.example.presentation.common.ProgressMetricBar
import com.example.presentation.common.RamAllocationDonut
import com.example.presentation.common.ScreenHeroHeader
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.ui.theme.DisplayStatMedium
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun MemoryScreen(
  onViewAllProcesses: () -> Unit,
  onOpenProcessInspector: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MemoryViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val colors = LocalTelemetryColors.current
  val context = LocalContext.current
  val mem = uiState.memory

  val (totalNum, totalUnit) = Formatters.formatBytesCompactParts(mem.totalBytes)
  val (availNum, availUnit) = Formatters.formatBytesCompactParts(mem.availableBytes)
  val freePercent = (100f - mem.usedPercent).coerceIn(0f, 100f)

  val safeTotal = mem.totalBytes.coerceAtLeast(1L).toFloat()
  val activeNonCache = (mem.usedBytes - mem.cachedBytes).coerceAtLeast(0L)
  val estimatedSystemBytes = (activeNonCache * 0.58).toLong()
  val estimatedUserBytes = (activeNonCache - estimatedSystemBytes).coerceAtLeast(0L)
  val cachedBytes = mem.cachedBytes.coerceAtLeast(0L)

  val sysFrac = (estimatedSystemBytes / safeTotal).coerceIn(0f, 1f)
  val userFrac = (estimatedUserBytes / safeTotal).coerceIn(0f, (1f - sysFrac).coerceAtLeast(0f))
  val cacheFrac = (cachedBytes / safeTotal).coerceIn(0f, (1f - sysFrac - userFrac).coerceAtLeast(0f))

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("memory_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header
    item {
      ScreenHeroHeader(
        title = "Memory",
        subtitle = "$totalNum $totalUnit Active · ${mem.sourceLabel}",
        trailingContent = {
          StatusPillBadge(
            text = if (mem.usedPercent < 80f) "Balanced" else "High Load",
            containerColor = colors.primaryFixed,
            contentColor = colors.onPrimaryFixed,
            showDot = true,
          )
        },
      )
    }

    // 2-Column Hero KPI Cards (Total RAM & Available)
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
            Text("TOTAL RAM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(colors.primaryFixed.copy(alpha = 0.55f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(verticalAlignment = Alignment.Bottom) {
            Text(totalNum, style = DisplayStatMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.width(3.dp))
            Text(totalUnit, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 4.dp))
          }
          Text("100% physical cap", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Used", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text("${mem.usedPercent.toInt()}%", style = MonoMetricSmall, color = MaterialTheme.colorScheme.onSurface)
          }
          Spacer(modifier = Modifier.height(6.dp))
          MiniSparkline(
            points = uiState.totalSparkline,
            lineColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .fillMaxWidth()
              .height(26.dp),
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
            Text("AVAILABLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(colors.secondaryFixed),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(16.dp))
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(verticalAlignment = Alignment.Bottom) {
            Text(availNum, style = DisplayStatMedium, color = colors.cobalt)
            Spacer(modifier = Modifier.width(3.dp))
            Text(availUnit, style = MaterialTheme.typography.labelLarge, color = colors.cobalt, modifier = Modifier.padding(bottom = 4.dp))
          }
          Text("${freePercent.toInt()}% free buffer", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Standby", style = MaterialTheme.typography.labelSmall, color = colors.ochre)
            Text(Formatters.formatBytes(cachedBytes), style = MonoMetricSmall, color = MaterialTheme.colorScheme.onSurface)
          }
          Spacer(modifier = Modifier.height(6.dp))
          MiniSparkline(
            points = uiState.availableSparkline,
            lineColor = colors.cobalt,
            modifier = Modifier
              .fillMaxWidth()
              .height(26.dp),
          )
        }
      }
    }

    // RAM Allocation Donut Card
    item {
      val (usedNum, usedUnit) = Formatters.formatBytesCompactParts(mem.usedBytes)
      BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column {
            Text("RAM Allocation", style = MaterialTheme.typography.titleLarge)
            Text(
              text = "Live Memory Breakdown",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          StatusPillBadge(
            text = "Live",
            containerColor = colors.innerTileSurface,
            contentColor = MaterialTheme.colorScheme.primary,
            showDot = true,
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          RamAllocationDonut(
            systemFraction = sysFrac,
            userFraction = userFrac,
            cachedFraction = cacheFrac,
            activeGbText = "$usedNum $usedUnit",
            subtitleText = "${uiState.totalActivePackages} tracked packages",
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        val totalUsedSafe = mem.usedBytes.coerceAtLeast(1L).toDouble()
        val sysPct = ((estimatedSystemBytes / totalUsedSafe) * 100.0).toInt().coerceIn(0, 100)
        val userPct = ((estimatedUserBytes / totalUsedSafe) * 100.0).toInt().coerceIn(0, 100)
        val cachePct = ((cachedBytes / totalUsedSafe) * 100.0).toInt().coerceIn(0, 100)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          AllocationLegendRow(
            dotColor = MaterialTheme.colorScheme.primary,
            title = "System & Framework",
            subtitle = "Core Android OS, kernel buffers & drivers",
            bytesText = Formatters.formatBytes(estimatedSystemBytes),
            percentText = "$sysPct%",
            percentColor = MaterialTheme.colorScheme.primary,
          )
          AllocationLegendRow(
            dotColor = colors.cobalt,
            title = "Active Applications",
            subtitle = "Foreground UI & resident services",
            bytesText = Formatters.formatBytes(estimatedUserBytes),
            percentText = "$userPct%",
            percentColor = colors.cobalt,
          )
          AllocationLegendRow(
            dotColor = colors.ochre,
            title = "Cached & Standby",
            subtitle = "Linux page cache reclaimable by Android",
            bytesText = Formatters.formatBytes(cachedBytes),
            percentText = "$cachePct%",
            percentColor = colors.ochre,
          )
        }

        if (mem.swapTotalBytes > 0L) {
          Spacer(modifier = Modifier.height(12.dp))
          val swapFrac = (mem.swapUsedBytes.toFloat() / mem.swapTotalBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Swap / zRAM Used", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = "${Formatters.formatBytes(mem.swapUsedBytes)} / ${Formatters.formatBytes(mem.swapTotalBytes)}",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Spacer(modifier = Modifier.height(5.dp))
          ProgressMetricBar(fraction = swapFrac, fillColor = colors.cobalt)
        }
      }
    }

    // Smart RAM Sweep Card (honest own-cache sweep + OS Storage Settings handoff)
    item {
      BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(colors.primaryFixed),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.CleaningServices,
              contentDescription = "Cache sweep icon",
              tint = colors.onPrimaryFixed,
              modifier = Modifier.size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("Smart Cache Sweep", style = MaterialTheme.typography.titleLarge)
            Text(
              text = "Purges DroidPulse temporary cache files safely and links to Android Storage for other apps.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        TactilePillButton(
          text = if (uiState.isSweeping) "Sweeping Cache…" else "Clear App Cache & Refresh",
          icon = Icons.Filled.AutoFixHigh,
          tone = TactileButtonTone.PRIMARY,
          enabled = !uiState.isSweeping,
          onClick = viewModel::runSmartRamSweep,
          modifier = Modifier.testTag("memory_sweep_button"),
        )

        uiState.lastSweepResult?.let { res ->
          Spacer(modifier = Modifier.height(10.dp))
          BotanicalInnerTile(cornerRadius = 14.dp, contentPadding = 10.dp) {
            Text(
              text = "Reclaimed ${Formatters.formatBytes(res.reclaimedBytes)} (${res.filesRemoved} files)",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = res.summaryMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = {
            runCatching { context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
          },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("memory_system_storage_button"),
        ) {
          Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Open Android Storage & Cache Settings")
        }
      }
    }

    // Heavy Consumers Card
    item {
      BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Heavy Consumers", style = MaterialTheme.typography.titleLarge)
            Text(
              text = "Top packages · ${uiState.sortMode.label}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = viewModel::toggleSortMode,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(colors.innerTileSurface)
              .testTag("memory_sort_toggle"),
          ) {
            Icon(
              imageVector = Icons.Filled.FilterList,
              contentDescription = "Toggle consumer sort order",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          uiState.consumers.forEach { proc ->
            ConsumerRowItem(
              entry = proc,
              totalMemoryBytes = mem.totalBytes.coerceAtLeast(1L),
              onClick = { onOpenProcessInspector(proc.packageName) },
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        TactilePillButton(
          text = "View All ${uiState.totalActivePackages} Active Tasks",
          icon = Icons.Filled.ChevronRight,
          tone = TactileButtonTone.SUBTLE,
          compact = true,
          onClick = onViewAllProcesses,
          modifier = Modifier.testTag("memory_view_all_tasks"),
        )
      }
    }
  }
}

@Composable
private fun AllocationLegendRow(
  dotColor: Color,
  title: String,
  subtitle: String,
  bytesText: String,
  percentText: String,
  percentColor: Color,
) {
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
            .background(dotColor),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(text = title, style = MaterialTheme.typography.titleSmall)
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(text = bytesText, style = MonoMetricMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(text = percentText, style = MaterialTheme.typography.labelSmall, color = percentColor)
      }
    }
  }
}

@Composable
private fun ConsumerRowItem(
  entry: ProcessEntry,
  totalMemoryBytes: Long,
  onClick: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  val (iconBg, iconTint, badgeBg, badgeFg) = when (entry.status) {
    ProcessStatus.FOREGROUND -> QuadColor(colors.primaryFixed, colors.onPrimaryFixed, colors.primaryFixed, colors.onPrimaryFixed)
    ProcessStatus.RUNNING -> QuadColor(colors.primaryFixed.copy(alpha = 0.65f), MaterialTheme.colorScheme.primary, colors.primaryFixed.copy(alpha = 0.65f), colors.onPrimaryFixed)
    ProcessStatus.BACKGROUND -> QuadColor(colors.secondaryFixed, colors.cobalt, colors.secondaryFixed, colors.onSecondaryFixed)
    ProcessStatus.CACHED -> QuadColor(colors.tertiaryFixed, colors.ochre, colors.tertiaryFixed, colors.onTertiaryFixed)
    ProcessStatus.SYSTEM -> QuadColor(colors.cardSurface, MaterialTheme.colorScheme.onSurfaceVariant, colors.cardSurface, MaterialTheme.colorScheme.onSurfaceVariant)
  }

  val sharePct = ((entry.footprintBytes.toDouble() / totalMemoryBytes.toDouble()) * 100.0)
    .coerceIn(0.1, 99.9)

  BotanicalInnerTile(
    cornerRadius = 16.dp,
    contentPadding = 12.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (entry.isSystemApp) Icons.Filled.Android else Icons.Filled.Apps,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.appName,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          StatusPillBadge(
            text = entry.status.label,
            containerColor = badgeBg,
            contentColor = badgeFg,
            showDot = false,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = entry.categoryLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = Formatters.formatBytes(entry.footprintBytes),
          style = MonoMetricMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = String.format(Locale.US, "%.1f%%", sharePct),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

private data class QuadColor(
  val a: Color,
  val b: Color,
  val c: Color,
  val d: Color,
)
