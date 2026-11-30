package com.example.presentation.cloud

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AuthUser
import com.example.domain.model.CloudPermissionAuditRecord
import com.example.domain.model.CloudSecurityLogRecord
import com.example.domain.model.CloudTelemetryRecord
import com.example.domain.model.RemoteConfigPolicy
import com.example.domain.model.RemoteConfigSource
import com.example.domain.model.SecurityLogStatus
import com.example.domain.model.SyncedDeviceProfile
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalGradientHeroCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.Formatters
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun CloudHubScreen(
  currentUser: AuthUser,
  onNavigateBack: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: CloudHubViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(currentUser.uid) {
    viewModel.bindUser(currentUser.uid)
  }

  LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
      when (effect) {
        is CloudHubEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
      }
    }
  }

  CloudHubContent(
    currentUser = currentUser,
    uiState = uiState,
    snackbarHostState = snackbarHostState,
    onNavigateBack = onNavigateBack,
    onSignOut = onSignOut,
    onEvent = viewModel::onEvent,
    modifier = modifier,
  )
}

@Composable
private fun CloudHubContent(
  currentUser: AuthUser,
  uiState: CloudHubUiState,
  snackbarHostState: SnackbarHostState,
  onNavigateBack: () -> Unit,
  onSignOut: () -> Unit,
  onEvent: (CloudHubEvent) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalTelemetryColors.current

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("cloud_hub_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top navigation header
      item(key = "cloud_header", contentType = "header") {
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
              .testTag("cloud_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.cloud_back_cd),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.cloud_title),
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = stringResource(R.string.cloud_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Google Account + Quick Sync Hero Card
      item(key = "cloud_account_hero", contentType = "hero") {
        val initials = remember(currentUser.displayName) {
          currentUser.displayName
            .split(' ')
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "DP" }
        }

        BotanicalGradientHeroCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = initials,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentUser.displayName,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (!currentUser.email.isNullOrBlank()) {
                Text(
                  text = currentUser.email,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "UID ${currentUser.uid.take(12)}…",
                style = MonoMetricSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            StatusPillBadge(
              text = "Synced",
              containerColor = colors.primaryFixed,
              contentColor = colors.onPrimaryFixed,
              showDot = true,
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // 4-tile summary bar
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CloudStatMiniTile(
              label = "Devices",
              count = uiState.devices.size,
              modifier = Modifier.weight(1f),
            )
            CloudStatMiniTile(
              label = "Audits",
              count = uiState.permissionAudits.size,
              modifier = Modifier.weight(1f),
            )
            CloudStatMiniTile(
              label = "Logs",
              count = uiState.securityLogs.size,
              modifier = Modifier.weight(1f),
            )
            CloudStatMiniTile(
              label = "Samples",
              count = uiState.telemetrySnapshots.size,
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TactilePillButton(
              text = if (uiState.isSyncing) {
                stringResource(R.string.cloud_syncing)
              } else {
                stringResource(R.string.cloud_sync_now)
              },
              icon = Icons.Filled.CloudSync,
              tone = TactileButtonTone.PRIMARY,
              compact = true,
              enabled = !uiState.isSyncing,
              onClick = { onEvent(CloudHubEvent.SyncNow) },
              modifier = Modifier
                .weight(1.3f)
                .testTag("cloud_sync_now_button"),
            )
            OutlinedButton(
              onClick = onSignOut,
              modifier = Modifier
                .weight(0.9f)
                .minimumInteractiveComponentSize()
                .testTag("cloud_sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.cloud_sign_out),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Error banner if present
      uiState.errorMessage?.let { errMsg ->
        item(key = "cloud_error", contentType = "error") {
          BotanicalCard(
            cornerRadius = 20.dp,
            contentPadding = 14.dp,
            containerColor = MaterialTheme.colorScheme.errorContainer,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = errMsg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
              TextButton(onClick = { onEvent(CloudHubEvent.DismissError) }) {
                Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer)
              }
            }
          }
        }
      }

      // Live Firebase Remote Config Inspector Card
      item(key = "remote_config_card", contentType = "remote_config") {
        RemoteConfigInspectorCard(
          policy = uiState.remoteConfigPolicy,
          isRefreshing = uiState.isRefreshingConfig,
          onRefresh = { onEvent(CloudHubEvent.RefreshRemoteConfig) },
        )
      }

      // Multi-Device Firestore Collections Switcher
      item(key = "cloud_tabs", contentType = "tabs") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Firestore Cloud Records",
              style = MaterialTheme.typography.headlineSmall,
            )
            StatusPillBadge(
              text = "Real-time",
              containerColor = colors.secondaryFixed,
              contentColor = colors.onSecondaryFixed,
              showDot = true,
            )
          }

          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val tabs = listOf(
              CloudTab.DEVICES to R.string.cloud_tab_devices,
              CloudTab.AUDITS to R.string.cloud_tab_audits,
              CloudTab.SECURITY to R.string.cloud_tab_security,
              CloudTab.TELEMETRY to R.string.cloud_tab_telemetry,
            )
            tabs.forEachIndexed { index, (tab, labelRes) ->
              SegmentedButton(
                selected = uiState.selectedTab == tab,
                onClick = { onEvent(CloudHubEvent.SelectTab(tab)) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                modifier = Modifier.testTag("cloud_tab_${tab.name.lowercase()}"),
              ) {
                Text(
                  text = stringResource(labelRes),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // Active tab list content
      when (uiState.selectedTab) {
        CloudTab.DEVICES -> {
          if (uiState.devices.isEmpty()) {
            item(key = "empty_devices", contentType = "empty") {
              EmptyCloudCard(message = stringResource(R.string.cloud_empty_devices))
            }
          } else {
            items(
              items = uiState.devices,
              key = { it.deviceId },
              contentType = { "device" },
            ) { device ->
              SyncedDeviceCard(device = device)
            }
          }
        }
        CloudTab.AUDITS -> {
          if (uiState.permissionAudits.isEmpty()) {
            item(key = "empty_audits", contentType = "empty") {
              EmptyCloudCard(message = stringResource(R.string.cloud_empty_audits))
            }
          } else {
            items(
              items = uiState.permissionAudits,
              key = { it.id },
              contentType = { "audit" },
            ) { audit ->
              CloudAuditCard(
                audit = audit,
                onDelete = { onEvent(CloudHubEvent.DeletePermissionAudit(audit.id)) },
              )
            }
          }
        }
        CloudTab.SECURITY -> {
          if (uiState.securityLogs.isEmpty()) {
            item(key = "empty_security", contentType = "empty") {
              EmptyCloudCard(message = stringResource(R.string.cloud_empty_security))
            }
          } else {
            items(
              items = uiState.securityLogs,
              key = { it.id },
              contentType = { "security" },
            ) { log ->
              CloudSecurityLogCard(
                log = log,
                onDelete = { onEvent(CloudHubEvent.DeleteSecurityLog(log.id)) },
              )
            }
          }
        }
        CloudTab.TELEMETRY -> {
          if (uiState.telemetrySnapshots.isEmpty()) {
            item(key = "empty_telemetry", contentType = "empty") {
              EmptyCloudCard(message = stringResource(R.string.cloud_empty_telemetry))
            }
          } else {
            items(
              items = uiState.telemetrySnapshots,
              key = { it.id },
              contentType = { "telemetry" },
            ) { snap ->
              CloudTelemetryCard(record = snap)
            }
          }
        }
      }

      item(key = "cloud_bottom_spacer") {
        Spacer(modifier = Modifier.height(24.dp))
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(16.dp),
    )
  }
}

@Composable
private fun CloudStatMiniTile(
  label: String,
  count: Int,
  modifier: Modifier = Modifier,
) {
  BotanicalInnerTile(
    modifier = modifier,
    cornerRadius = 14.dp,
    contentPadding = 10.dp,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "$count",
        style = MonoMetricMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun RemoteConfigInspectorCard(
  policy: RemoteConfigPolicy,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  val isRemote = policy.source == RemoteConfigSource.REMOTE

  BotanicalCard(
    cornerRadius = 26.dp,
    contentPadding = 18.dp,
    modifier = Modifier.testTag("cloud_remote_config_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.secondaryFixed),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Tune,
            contentDescription = null,
            tint = colors.cobalt,
            modifier = Modifier.size(20.dp),
          )
        }
        Column {
          Text("Firebase Remote Config", style = MaterialTheme.typography.titleMedium)
          Text(
            text = if (policy.lastFetchedMillis > 0L) {
              "Last fetched ${Formatters.formatRelativeMinutes(policy.lastFetchedMillis)}"
            } else {
              "Built-in safe defaults active · Console overrides ready"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      StatusPillBadge(
        text = if (isRemote) "Remote" else "Defaults",
        containerColor = if (isRemote) colors.primaryFixed else colors.innerTileSurface,
        contentColor = if (isRemote) colors.onPrimaryFixed else MaterialTheme.colorScheme.onSurfaceVariant,
        showDot = isRemote,
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 4 Remote Config groups
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      BotanicalInnerTile(cornerRadius = 16.dp, contentPadding = 12.dp) {
        Text(
          text = "RISK THRESHOLDS & THREAT RULES",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Critical >= ${policy.riskThresholdCritical} · High >= ${policy.riskThresholdHigh} · Moderate >= ${policy.riskThresholdModerate} · Sideload +${policy.riskSideloadBonus}",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (policy.extraThreatPackages.isNotEmpty()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "+${policy.extraThreatPackages.size} remote threat signature(s) active",
            style = MaterialTheme.typography.bodySmall,
            color = colors.ochre,
          )
        }
      }

      BotanicalInnerTile(cornerRadius = 16.dp, contentPadding = 12.dp) {
        Text(
          text = "PERMISSION AUDIT CATEGORY WEIGHTS",
          style = MaterialTheme.typography.labelSmall,
          color = colors.cobalt,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "SMS/Call ${policy.weightSmsCallLog} · Location ${policy.weightBackgroundLocation} · Cam/Mic ${policy.weightCameraMic} · Contacts ${policy.weightContactsCalendar} · Phone ${policy.weightPhoneIdentity} · Storage ${policy.weightStorageMedia}",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      BotanicalInnerTile(cornerRadius = 16.dp, contentPadding = 12.dp) {
        Text(
          text = "TELEMETRY POLLING & RETENTION",
          style = MaterialTheme.typography.labelSmall,
          color = colors.ochre,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Live ${policy.telemetryPollIntervalMs}ms · Saver ${policy.dataSaverPollIntervalMs}ms · Retain ${policy.historyRetentionDays}d · Auto-Sync ${if (policy.autoSyncTelemetryEnabled) "ON" else "OFF"}",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      BotanicalInnerTile(cornerRadius = 16.dp, contentPadding = 12.dp) {
        Text(
          text = "FEATURE FLAGS & BANNERS",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "APK Scanner: ${if (policy.featureApkScannerEnabled) "Enabled" else "Paused"} · Speed Test: ${if (policy.featureSpeedTestEnabled) "Enabled" else "Paused"} · Banner: ${if (policy.maintenanceBannerEnabled) policy.maintenanceBannerSeverity.name else "Off"}",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    TactilePillButton(
      text = if (isRefreshing) {
        stringResource(R.string.cloud_refreshing_config)
      } else {
        stringResource(R.string.cloud_refresh_config)
      },
      icon = Icons.Filled.Refresh,
      tone = TactileButtonTone.SECONDARY,
      compact = true,
      enabled = !isRefreshing,
      onClick = onRefresh,
      modifier = Modifier.testTag("cloud_refresh_config_button"),
    )
  }
}

@Composable
private fun SyncedDeviceCard(device: SyncedDeviceProfile) {
  val colors = LocalTelemetryColors.current
  BotanicalCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(if (device.isCurrentDevice) colors.primaryFixed else colors.innerTileSurface),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Devices,
          contentDescription = null,
          tint = if (device.isCurrentDevice) colors.onPrimaryFixed else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = device.deviceName,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (device.isCurrentDevice) {
            StatusPillBadge(
              text = "This Device",
              containerColor = colors.primaryFixed,
              contentColor = colors.onPrimaryFixed,
              showDot = false,
            )
          }
        }
        Text(
          text = "Android ${device.androidVersion} (API ${device.sdkInt}) · ${device.totalRamMb} MB RAM · ${device.totalStorageGb} GB",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "CPU ${String.format(Locale.US, "%.0f%%", device.lastCpuPercent)} · RAM ${String.format(Locale.US, "%.0f%%", device.lastRamPercent)} · Synced ${Formatters.formatRelativeMinutes(device.updatedAtMillis)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun CloudAuditCard(
  audit: CloudPermissionAuditRecord,
  onDelete: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  BotanicalCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(colors.tertiaryFixed),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Shield, contentDescription = null, tint = colors.ochre, modifier = Modifier.size(20.dp))
        }
        Column {
          Text(audit.deviceName, style = MaterialTheme.typography.titleSmall)
          Text(
            text = Formatters.formatLogTimestamp(audit.createdAtMillis),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = stringResource(R.string.cloud_delete_record_cd),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "${audit.appsWithDangerousCount}/${audit.totalInstalledApps} apps · Critical ${audit.criticalCount} · High ${audit.highCount} · Mod ${audit.moderateCount} · Low ${audit.lowCount}",
      style = MonoMetricSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    if (audit.topFlaggedApps.isNotEmpty()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Top flagged: ${audit.topFlaggedApps.take(3).joinToString(", ")}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CloudSecurityLogCard(
  log: CloudSecurityLogRecord,
  onDelete: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  val (pillBg, pillFg) = when (log.status) {
    SecurityLogStatus.CRITICAL -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    SecurityLogStatus.WARNING -> colors.tertiaryFixed to colors.onTertiaryFixed
    SecurityLogStatus.CLEAN -> colors.primaryFixed to colors.onPrimaryFixed
    SecurityLogStatus.UPDATED -> colors.secondaryFixed to colors.onSecondaryFixed
    SecurityLogStatus.INFO -> colors.innerTileSurface to MaterialTheme.colorScheme.onSurface
  }
  BotanicalCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(pillBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Security, contentDescription = null, tint = pillFg, modifier = Modifier.size(18.dp))
        }
        Column {
          Text(log.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(
            text = "${log.deviceName} · ${Formatters.formatLogTimestamp(log.createdAtMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = stringResource(R.string.cloud_delete_record_cd),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
  }
}

@Composable
private fun CloudTelemetryCard(record: CloudTelemetryRecord) {
  val colors = LocalTelemetryColors.current
  BotanicalCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(colors.primaryFixed.copy(alpha = 0.55f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        Column {
          Text(record.deviceName, style = MaterialTheme.typography.titleSmall)
          Text(
            text = Formatters.formatLogTimestamp(record.createdAtMillis),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      StatusPillBadge(
        text = record.healthStatus.label,
        containerColor = colors.innerTileSurface,
        contentColor = MaterialTheme.colorScheme.primary,
        showDot = false,
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    val tempText = record.batteryTempC?.let { String.format(Locale.US, " · %.1f°C", it) } ?: ""
    Text(
      text = "CPU ${String.format(Locale.US, "%.0f%%", record.cpuPercent)} · RAM ${String.format(Locale.US, "%.0f%%", record.ramUsedPercent)} · Storage ${String.format(Locale.US, "%.0f%%", record.storageUsedPercent)} · Bat ${record.batteryLevel}%$tempText",
      style = MonoMetricSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun EmptyCloudCard(message: String) {
  BotanicalCard(cornerRadius = 22.dp, contentPadding = 18.dp) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CloudDone,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
