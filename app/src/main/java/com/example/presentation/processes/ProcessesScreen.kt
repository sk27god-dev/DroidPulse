package com.example.presentation.processes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ProcessEntry
import com.example.domain.model.ProcessStatus
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.Formatters
import com.example.presentation.common.ProgressMetricBar
import com.example.presentation.common.ScreenHeroHeader
import com.example.presentation.common.StatusPillBadge
import com.example.ui.theme.DisplayStatMedium
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun ProcessesScreen(
  onInspectProcess: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: ProcessesViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val colors = LocalTelemetryColors.current
  val telemetry = uiState.telemetry
  val activeCount = uiState.allProcesses.count {
    it.status == ProcessStatus.FOREGROUND || it.status == ProcessStatus.RUNNING
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("processes_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    item {
      ScreenHeroHeader(
        title = "Processes",
        subtitle = "${uiState.allProcesses.size} installed packages · $activeCount active",
        trailingContent = {
          IconButton(
            onClick = viewModel::refreshProcesses,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(colors.innerTileSurface)
              .testTag("processes_refresh_button"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh process list", tint = MaterialTheme.colorScheme.onSurface)
          }
        },
      )
    }

    // Search bar + All Apps count pill
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = viewModel::onSearchQueryChanged,
          placeholder = { Text("Search packages or apps") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = CircleShape,
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.cardSurface,
            unfocusedContainerColor = colors.cardSurface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = colors.cardBorder,
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("processes_search_field"),
        )
        StatusPillBadge(
          text = "${uiState.filteredProcesses.size}",
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          showDot = false,
        )
      }
    }

    // Filter chips
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ProcessFilterChip.entries.forEach { chip ->
          FilterChip(
            selected = uiState.filter == chip,
            onClick = { viewModel.onSelectFilter(chip) },
            label = { Text(chip.label) },
            modifier = Modifier.testTag("process_filter_${chip.name.lowercase()}"),
          )
        }
      }
    }

    // 2x2 Summary Stat Grid Card
    item {
      val (ramNum, ramUnit) = Formatters.formatBytesCompactParts(telemetry.memory.usedBytes)
      val cpuLabel = telemetry.cpuPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "Live"
      BotanicalCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          SummaryQuadrant(
            label = "Tracked Packages",
            value = "${uiState.allProcesses.size}",
            caption = "$activeCount active now",
            progress = (activeCount.toFloat() / uiState.allProcesses.size.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          SummaryQuadrant(
            label = "Processor Load",
            value = cpuLabel,
            caption = "${Runtime.getRuntime().availableProcessors()} cores",
            progress = (telemetry.cpuPercent ?: 32f) / 100f,
            accent = colors.cobalt,
            modifier = Modifier.weight(1f),
          )
        }
        HorizontalDivider(
          color = colors.cardBorder,
          modifier = Modifier.padding(vertical = 12.dp),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          SummaryQuadrant(
            label = "RAM Allocated",
            value = "$ramNum $ramUnit",
            caption = "${telemetry.memory.usedPercent.toInt()}% of ${Formatters.formatBytes(telemetry.memory.totalBytes)}",
            progress = telemetry.memory.usedPercent / 100f,
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          SummaryQuadrant(
            label = "Malware Status",
            value = if (uiState.isSecurityClean) "Clean" else "Alert",
            caption = if (uiState.isSecurityClean) "Protected offline" else "Review Threats",
            progress = if (uiState.isSecurityClean) 1f else 0.45f,
            accent = if (uiState.isSecurityClean) MaterialTheme.colorScheme.primary else colors.ochre,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Sort Toolbar Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Tap any package to inspect permissions & App Info",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        TextButton(
          onClick = viewModel::cycleSortOption,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("processes_sort_button"),
        ) {
          Icon(Icons.Filled.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(uiState.sortOption.label)
        }
      }
    }

    // Table Header
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
          .background(colors.innerTileSurface)
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("PACKAGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.9f))
        Text("STATUS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.95f))
        Text("PERMS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.55f))
        Text("SIZE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.8f))
      }
    }

    if (uiState.filteredProcesses.isEmpty()) {
      item {
        BotanicalCard(cornerRadius = 20.dp, contentPadding = 18.dp) {
          Text(
            text = if (uiState.isLoading) "Loading installed packages…" else "No packages match your current filter.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      itemsIndexed(
        items = uiState.filteredProcesses.take(60),
        key = { _, item -> item.packageName },
      ) { idx, proc ->
        ProcessTableRow(
          entry = proc,
          onClick = { onInspectProcess(proc.packageName) },
          modifier = Modifier.testTag(if (idx == 0) "process_row_first" else "process_row_${proc.packageName}"),
        )
      }
    }
  }
}

@Composable
private fun SummaryQuadrant(
  label: String,
  value: String,
  caption: String,
  progress: Float,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = value,
      style = DisplayStatMedium,
      color = accent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = caption,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(6.dp))
    ProgressMetricBar(fraction = progress, fillColor = accent, height = 5.dp)
  }
}

@Composable
private fun ProcessTableRow(
  entry: ProcessEntry,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalTelemetryColors.current
  val (pillBg, pillFg) = when (entry.status) {
    ProcessStatus.FOREGROUND, ProcessStatus.RUNNING -> colors.primaryFixed to colors.onPrimaryFixed
    ProcessStatus.BACKGROUND -> colors.secondaryFixed to colors.onSecondaryFixed
    ProcessStatus.CACHED -> colors.tertiaryFixed to colors.onTertiaryFixed
    ProcessStatus.SYSTEM -> colors.innerTileSurface to MaterialTheme.colorScheme.onSurfaceVariant
  }

  BotanicalCard(
    modifier = modifier,
    cornerRadius = 18.dp,
    contentPadding = 12.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1.9f).padding(end = 6.dp)) {
        Text(
          text = entry.appName,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = entry.packageName,
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Box(modifier = Modifier.weight(0.95f)) {
        StatusPillBadge(
          text = entry.status.label,
          containerColor = pillBg,
          contentColor = pillFg,
          showDot = false,
        )
      }

      Text(
        text = "${entry.dangerousPermissionCount}/${entry.totalPermissionCount}",
        style = MonoMetricSmall,
        color = if (entry.dangerousPermissionCount >= 3) colors.ochre else MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(0.55f),
      )

      Text(
        text = Formatters.formatBytes(entry.footprintBytes),
        style = MonoMetricSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        modifier = Modifier.weight(0.8f),
      )
    }
  }
}
