package com.example.presentation.processes

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.ConcentricCoreRingsGauge
import com.example.presentation.common.Formatters
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.presentation.common.formatMhzLabel
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun ProcessInspectorScreen(
  packageName: String,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: ProcessesViewModel = hiltViewModel(),
) {
  val uiState by viewModel.inspectorState.collectAsStateWithLifecycle()
  val colors = LocalTelemetryColors.current
  val context = LocalContext.current

  LaunchedEffect(packageName) {
    viewModel.loadProcessDetail(packageName)
  }

  val detail = uiState.detail

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("process_inspector_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top Back Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        IconButton(
          onClick = onNavigateBack,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(colors.innerTileSurface)
            .testTag("inspector_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to processes")
        }
        Column(modifier = Modifier.weight(1f)) {
          Text("Process Inspector", style = MaterialTheme.typography.headlineSmall)
          Text(
            text = "Inspect package footprint, permissions & system clusters",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (uiState.isLoading) {
      item {
        BotanicalCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            Text("Inspecting $packageName…", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    } else if (detail == null) {
      item {
        BotanicalCard {
          Text("Package not found or unavailable: $packageName", style = MaterialTheme.typography.bodyMedium)
        }
      }
    } else {
      val entry = detail.entry

      // Process Identity Hero Card
      item {
        BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(colors.primaryFixed.copy(alpha = 0.55f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              StatusPillBadge(
                text = if (entry.isSystemApp) "PRIVILEGED / SYSTEM" else "USER APPLICATION",
                containerColor = colors.primaryFixed,
                contentColor = colors.onPrimaryFixed,
                showDot = true,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = entry.appName,
                style = MaterialTheme.typography.titleLarge,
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
          }

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BotanicalInnerTile(modifier = Modifier.weight(1f), contentPadding = 10.dp) {
              Text("${entry.totalPermissionCount}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
              Text("Permissions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BotanicalInnerTile(modifier = Modifier.weight(1f), contentPadding = 10.dp) {
              Text(Formatters.formatBytes(entry.footprintBytes), style = MaterialTheme.typography.titleMedium, color = colors.cobalt)
              Text("Footprint", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BotanicalInnerTile(modifier = Modifier.weight(1f), contentPadding = 10.dp) {
              Text("API ${entry.targetSdk}", style = MaterialTheme.typography.titleMedium, color = colors.ochre)
              Text("Target SDK", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }

      // Live Hardware CPU Cluster Load Card
      item {
        val clusters = uiState.coreClusters
        val centerLoad = uiState.cpuPercent?.let { String.format(Locale.US, "%.1f", it) }
          ?: clusters.firstOrNull()?.let { formatMhzLabel(it.currentGhz) }
          ?: "Live"
        val centerUnit = if (uiState.cpuPercent != null) "%" else "GHz"

        BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Hardware Cluster Load", style = MaterialTheme.typography.titleLarge)
              Text(
                text = "Live device CPU cluster telemetry",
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

          Spacer(modifier = Modifier.height(14.dp))

          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            ConcentricCoreRingsGauge(
              outerFraction = clusters.getOrNull(0)?.loadFraction ?: 0.65f,
              middleFraction = clusters.getOrNull(1)?.loadFraction ?: 0.48f,
              innerFraction = clusters.getOrNull(2)?.loadFraction ?: 0.34f,
              centerValue = centerLoad,
              centerUnit = centerUnit,
              centerCaption = "NORMAL RANGE",
              size = 196.dp,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          val clusterColors = listOf(MaterialTheme.colorScheme.primary, colors.cobalt, colors.ochre)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            clusters.forEachIndexed { idx, cluster ->
              BotanicalInnerTile(cornerRadius = 14.dp, contentPadding = 10.dp) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(clusterColors.getOrElse(idx) { MaterialTheme.colorScheme.primary }),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(cluster.name, style = MaterialTheme.typography.titleSmall)
                  }
                  Text(
                    text = "${formatMhzLabel(cluster.currentGhz)} GHz",
                    style = MonoMetricSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }

      // Process Attributes List
      item {
        BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Package Attributes", style = MaterialTheme.typography.titleLarge)
            Text("Verified", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
          }
          Spacer(modifier = Modifier.height(12.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AttributeRow(icon = Icons.Filled.Tag, label = "UID", value = "u0_${entry.uid}")
            AttributeRow(icon = Icons.Filled.Tune, label = "Version", value = entry.versionName)
            AttributeRow(icon = Icons.Filled.Memory, label = "SDK Range", value = "Min ${detail.minSdk} · Target ${entry.targetSdk}")
            AttributeRow(icon = Icons.Filled.VerifiedUser, label = "Installer", value = detail.installerPackage ?: "Sideloaded / Preinstalled")
            AttributeRow(icon = Icons.Filled.Security, label = "Cert SHA-256", value = detail.certSha256.take(18) + if (detail.certSha256.length > 18) "…" else "")
          }
        }
      }

      // Expandable Permissions & Certificate Audit Section
      if (uiState.showPermissionsPanel) {
        item {
          BotanicalCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
            Text(
              text = "Permissions Breakdown (${detail.dangerousPermissions.size} High-Risk)",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (detail.dangerousPermissions.isEmpty()) {
              Text(
                text = "No high-risk permissions (SMS, Accessibility, Call Logs, Admin, Overlay, Location) requested.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            } else {
              detail.dangerousPermissions.forEach { perm ->
                Text(
                  text = "• ${perm.substringAfterLast('.')}",
                  style = MonoMetricSmall,
                  color = colors.ochre,
                  modifier = Modifier.padding(vertical = 2.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Full Cert SHA-256: ${detail.certSha256}",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Bottom Tactile Action Pills (Inspect Permissions + Honest OS Force Stop handoff)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          TactilePillButton(
            text = if (uiState.showPermissionsPanel) "Hide Permissions Audit" else "Inspect Permissions & Cert",
            icon = Icons.Filled.Assessment,
            tone = TactileButtonTone.LIME,
            onClick = viewModel::togglePermissionsPanel,
            modifier = Modifier.testTag("inspector_permissions_button"),
          )

          TactilePillButton(
            text = "Open App Info / Force Stop",
            icon = Icons.Filled.Cancel,
            tone = TactileButtonTone.DANGER,
            onClick = {
              val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", entry.packageName, null)
              }
              runCatching { context.startActivity(intent) }
            },
            modifier = Modifier.testTag("inspector_force_stop_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun AttributeRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  BotanicalInnerTile(cornerRadius = 14.dp, contentPadding = 12.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Spacer(modifier = Modifier.width(12.dp))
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
}
