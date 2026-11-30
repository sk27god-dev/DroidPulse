package com.example.presentation.dashboard

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.domain.model.BannerSeverity
import com.example.domain.model.ProcessEntry
import com.example.domain.model.ProcessStatus
import com.example.domain.model.RemoteConfigSource
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalGradientHeroCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.Formatters
import com.example.presentation.common.KpiSparklineTile
import com.example.presentation.common.ScreenHeroHeader
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun DashboardScreen(
  onNavigateToStatus: () -> Unit,
  onNavigateToMemory: () -> Unit,
  onNavigateToNetwork: () -> Unit,
  onNavigateToProcesses: () -> Unit,
  onNavigateToSecurity: () -> Unit,
  onNavigateToPermissionAudit: () -> Unit,
  onNavigateToCloudHub: () -> Unit = {},
  onOpenProcessInspector: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: DashboardViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val colors = LocalTelemetryColors.current
  val telemetry = uiState.telemetry
  val net = uiState.network

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    viewModel.refreshPermissionState()
    if (granted) {
      viewModel.setBackgroundMonitoring(true)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissionState()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val deviceLabel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
  val statusSubtitle = "$deviceLabel · ${if (uiState.hasSecurityAlert) "Attention Needed" else "Clean"}"

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("home_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      ScreenHeroHeader(
        title = "Home",
        subtitle = statusSubtitle,
        dotColor = if (uiState.hasSecurityAlert) colors.ochre else MaterialTheme.colorScheme.primary,
      )
    }

    // Live Firebase Remote Config Maintenance / Announcement Banner
    val rcPolicy = uiState.remoteConfigPolicy
    if (rcPolicy.maintenanceBannerEnabled &&
      rcPolicy.maintenanceBannerMessage.isNotBlank() &&
      !uiState.dismissedMaintenanceBanner
    ) {
      item(key = "home_remote_banner") {
        val (containerBg, contentFg, bannerIcon) = when (rcPolicy.maintenanceBannerSeverity) {
          BannerSeverity.CRITICAL -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Filled.Warning,
          )
          BannerSeverity.WARNING -> Triple(
            colors.tertiaryFixed,
            colors.onTertiaryFixed,
            Icons.Filled.Warning,
          )
          BannerSeverity.INFO -> Triple(
            colors.secondaryFixed,
            colors.onSecondaryFixed,
            Icons.Filled.Info,
          )
        }
        BotanicalCard(
          containerColor = containerBg,
          cornerRadius = 22.dp,
          contentPadding = 14.dp,
          modifier = Modifier.testTag("home_remote_banner"),
        ) {
          Row(verticalAlignment = Alignment.Top) {
            Icon(
              imageVector = bannerIcon,
              contentDescription = null,
              tint = contentFg,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = rcPolicy.maintenanceBannerTitle.ifBlank { "Live Policy Notice" },
                style = MaterialTheme.typography.titleSmall,
                color = contentFg,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = rcPolicy.maintenanceBannerMessage,
                style = MaterialTheme.typography.bodySmall,
                color = contentFg,
              )
            }
            IconButton(
              onClick = viewModel::dismissMaintenanceBanner,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("home_remote_banner_dismiss"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Dismiss announcement", tint = contentFg)
            }
          }
        }
      }
    }

    // Dismissible honest Android permission setup cards
    if (uiState.banners.showUsageAccessCard) {
      item {
        SetupBannerCard(
          title = "Enable Usage Access",
          body = "Allows DroidPulse to show accurate per-app storage footprints and recent activity.",
          icon = Icons.Filled.DataUsage,
          actionLabel = "Grant Access",
          actionTag = "banner_usage_grant",
          dismissTag = "banner_usage_dismiss",
          onAction = {
            runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
          },
          onDismiss = viewModel::dismissUsageCard,
        )
      }
    }

    if (uiState.banners.showNotificationCard && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      item {
        SetupBannerCard(
          title = "Allow Telemetry Notifications",
          body = "Needed only if you enable continuous background system monitoring.",
          icon = Icons.Filled.NotificationsActive,
          actionLabel = "Allow",
          actionTag = "banner_notif_grant",
          dismissTag = "banner_notif_dismiss",
          onAction = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
          onDismiss = viewModel::dismissNotificationCard,
        )
      }
    }

    // Hero Security Status Card
    item {
      BotanicalGradientHeroCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(54.dp)
              .clip(CircleShape)
              .background(colors.primaryFixed.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = "Security status emblem",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .size(18.dp)
                .align(Alignment.BottomEnd),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (uiState.hasSecurityAlert) "Security Review Suggested" else "Security Status Optimal",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val lastScan = uiState.latestSecurityLog?.let {
              "Last checked ${Formatters.formatRelativeMinutes(it.timestampMillis)} across ${Formatters.formatBytes(telemetry.storage.totalBytes)} storage."
            } ?: "Offline package & certificate verification ready across ${Runtime.getRuntime().availableProcessors()} CPU cores."
            Text(
              text = lastScan,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          StatusPillBadge(
            text = if (uiState.preferences.backgroundMonitorEnabled) "Live Shield On" else "Offline Guard Ready",
            containerColor = colors.innerTileSurface,
            contentColor = MaterialTheme.colorScheme.primary,
            showDot = true,
            modifier = Modifier.weight(1f),
          )
          TactilePillButton(
            text = "Scan Now",
            icon = Icons.Filled.Refresh,
            tone = TactileButtonTone.PRIMARY,
            compact = true,
            onClick = onNavigateToSecurity,
            modifier = Modifier
              .weight(1f)
              .testTag("home_scan_now_button"),
          )
        }
      }
    }

    // 2x2 KPI Sparkline Grid
    item {
      val cpuValue = telemetry.cpuPercent?.let { String.format(Locale.US, "%.0f", it) }
        ?: telemetry.coreFrequencies.maxOfOrNull { it.currentKhz / 1_000_000f }
          ?.let { String.format(Locale.US, "%.1f", it) }
        ?: "--"
      val cpuUnit = if (telemetry.cpuPercent != null) "%" else if (telemetry.coreFrequencies.isNotEmpty()) "GHz" else ""
      val cpuProgress = (telemetry.cpuPercent ?: 32f) / 100f

      val (ramNum, ramUnit) = Formatters.formatBytesCompactParts(telemetry.memory.usedBytes)
      val (ramTotNum, ramTotUnit) = Formatters.formatBytesCompactParts(telemetry.memory.totalBytes)

      val (storageFreeNum, storageFreeUnit) = Formatters.formatBytesCompactParts(telemetry.storage.availableBytes)
      val (storageTotNum, storageTotUnit) = Formatters.formatBytesCompactParts(telemetry.storage.totalBytes)

      val (dataNum, dataUnit) = Formatters.formatBytesCompactParts(net.totalBytesTransferred)

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KpiSparklineTile(
            label = "CPU Load",
            valueText = cpuValue,
            unitText = cpuUnit,
            icon = Icons.Filled.Speed,
            accentColor = MaterialTheme.colorScheme.primary,
            iconContainerColor = colors.primaryFixed.copy(alpha = 0.55f),
            sparklinePoints = uiState.sparklines.cpuHistory,
            deltaLabel = if (telemetry.cpuPercent != null) "Live /proc" else "Core Clock",
            statusLabel = telemetry.healthStatus.label,
            progressFraction = cpuProgress,
            footerText = "${Runtime.getRuntime().availableProcessors()} CPU cores",
            onClick = onNavigateToStatus,
            modifier = Modifier
              .weight(1f)
              .testTag("home_kpi_cpu"),
          )

          KpiSparklineTile(
            label = "RAM Usage",
            valueText = ramNum,
            unitText = ramUnit,
            icon = Icons.Filled.Memory,
            accentColor = colors.cobalt,
            iconContainerColor = colors.secondaryFixed,
            sparklinePoints = uiState.sparklines.ramHistory,
            deltaLabel = "${String.format(Locale.US, "%.0f%%", telemetry.memory.usedPercent)} used",
            statusLabel = "Active",
            progressFraction = telemetry.memory.usedPercent / 100f,
            footerText = "of $ramTotNum $ramTotUnit RAM",
            onClick = onNavigateToMemory,
            modifier = Modifier
              .weight(1f)
              .testTag("home_kpi_ram"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KpiSparklineTile(
            label = "Storage Free",
            valueText = storageFreeNum,
            unitText = storageFreeUnit,
            icon = Icons.Filled.FolderOpen,
            accentColor = colors.ochre,
            iconContainerColor = colors.tertiaryFixed,
            sparklinePoints = uiState.sparklines.storageHistory,
            deltaLabel = "${String.format(Locale.US, "%.0f%%", 100f - telemetry.storage.usedPercent)} free",
            statusLabel = if (telemetry.storage.usedPercent < 80f) "Ample" else "Tight",
            progressFraction = (100f - telemetry.storage.usedPercent) / 100f,
            footerText = "of $storageTotNum $storageTotUnit",
            onClick = {
              runCatching { context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
            },
            modifier = Modifier
              .weight(1f)
              .testTag("home_kpi_storage"),
          )

          KpiSparklineTile(
            label = "Data Transfer",
            valueText = dataNum,
            unitText = dataUnit,
            icon = Icons.Filled.SwapVert,
            accentColor = MaterialTheme.colorScheme.primary,
            iconContainerColor = colors.primaryFixed.copy(alpha = 0.55f),
            sparklinePoints = uiState.sparklines.networkHistory,
            deltaLabel = Formatters.formatSpeedKbps(net.rxKbps),
            statusLabel = net.transportLabel,
            progressFraction = (net.signalStrengthPercent / 100f).coerceIn(0.1f, 1f),
            footerText = net.bandLabel,
            onClick = onNavigateToNetwork,
            modifier = Modifier
              .weight(1f)
              .testTag("home_kpi_network"),
          )
        }
      }
    }

    // Diagnostics & Modules 2x3 Grid
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Diagnostics & Modules",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          StatusPillBadge(
            text = "6 Monitored",
            containerColor = colors.innerTileSurface,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            showDot = false,
          )
        }

        val peakGhz = telemetry.coreFrequencies.maxOfOrNull { it.currentKhz / 1_000_000f }
        val peakText = peakGhz?.let { String.format(Locale.US, "%.2f GHz peak", it) }
          ?: "${Runtime.getRuntime().availableProcessors()} cores live"
        val cpuPctText = telemetry.cpuPercent?.let { "${it.toInt()}%" } ?: "Live"

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ModuleActionCard(
            title = "CPU Speed",
            subtitle = "${Runtime.getRuntime().availableProcessors()}-core processor",
            badgeText = telemetry.healthStatus.label,
            badgeBg = colors.primaryFixed.copy(alpha = 0.55f),
            badgeFg = colors.onPrimaryFixed,
            icon = Icons.Filled.Speed,
            iconTint = MaterialTheme.colorScheme.primary,
            iconBg = colors.primaryFixed.copy(alpha = 0.5f),
            metricLeft = peakText,
            metricRight = cpuPctText,
            metricRightColor = MaterialTheme.colorScheme.primary,
            actionLabel = "Inspect",
            actionTone = TactileButtonTone.SUBTLE,
            onAction = onNavigateToStatus,
            modifier = Modifier
              .weight(1f)
              .testTag("module_cpu_card"),
          )

          ModuleActionCard(
            title = "Memory",
            subtitle = "${Formatters.formatBytes(telemetry.memory.totalBytes)} RAM",
            badgeText = if (telemetry.memory.usedPercent < 80f) "Optimal" else "Busy",
            badgeBg = colors.secondaryFixed,
            badgeFg = colors.onSecondaryFixed,
            icon = Icons.Filled.Memory,
            iconTint = colors.cobalt,
            iconBg = colors.secondaryFixed,
            metricLeft = "${Formatters.formatBytes(telemetry.memory.usedBytes)} used",
            metricRight = "${telemetry.memory.usedPercent.toInt()}%",
            metricRightColor = colors.cobalt,
            actionLabel = "Clean",
            actionTone = TactileButtonTone.SECONDARY,
            onAction = onNavigateToMemory,
            modifier = Modifier
              .weight(1f)
              .testTag("module_memory_card"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ModuleActionCard(
            title = "Storage",
            subtitle = "${Formatters.formatBytes(telemetry.storage.totalBytes)} Internal",
            badgeText = if (telemetry.storage.usedPercent < 85f) "Healthy" else "Full",
            badgeBg = colors.tertiaryFixed,
            badgeFg = colors.onTertiaryFixed,
            icon = Icons.Filled.Storage,
            iconTint = colors.ochre,
            iconBg = colors.tertiaryFixed,
            metricLeft = "${Formatters.formatBytes(telemetry.storage.usedBytes)} used",
            metricRight = "${telemetry.storage.usedPercent.toInt()}%",
            metricRightColor = colors.ochre,
            actionLabel = "Manage",
            actionTone = TactileButtonTone.SUBTLE,
            onAction = {
              runCatching { context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
            },
            modifier = Modifier
              .weight(1f)
              .testTag("module_storage_card"),
          )

          ModuleActionCard(
            title = "Network",
            subtitle = net.bandLabel,
            badgeText = if (net.isConnected) "Fast" else "Offline",
            badgeBg = colors.primaryFixed.copy(alpha = 0.55f),
            badgeFg = colors.onPrimaryFixed,
            icon = Icons.Filled.Wifi,
            iconTint = MaterialTheme.colorScheme.primary,
            iconBg = colors.primaryFixed.copy(alpha = 0.5f),
            metricLeft = net.linkSpeedMbps?.let { "$it Mbps" } ?: net.transportLabel,
            metricRight = "${net.signalStrengthPercent}%",
            metricRightColor = MaterialTheme.colorScheme.primary,
            actionLabel = "Test",
            actionTone = TactileButtonTone.SUBTLE,
            onAction = onNavigateToNetwork,
            modifier = Modifier
              .weight(1f)
              .testTag("module_network_card"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ModuleActionCard(
            title = "Malware",
            subtitle = "Offline Guard",
            badgeText = if (uiState.hasSecurityAlert) "Review" else "Secure",
            badgeBg = if (uiState.hasSecurityAlert) colors.tertiaryFixed else colors.primaryFixed.copy(alpha = 0.55f),
            badgeFg = if (uiState.hasSecurityAlert) colors.onTertiaryFixed else colors.onPrimaryFixed,
            icon = Icons.Filled.VerifiedUser,
            iconTint = MaterialTheme.colorScheme.primary,
            iconBg = colors.primaryFixed.copy(alpha = 0.5f),
            metricLeft = "Pkg & Cert",
            metricRight = if (uiState.hasSecurityAlert) "Alert" else "Clean",
            metricRightColor = if (uiState.hasSecurityAlert) colors.ochre else MaterialTheme.colorScheme.primary,
            actionLabel = "Scan",
            actionTone = TactileButtonTone.PRIMARY,
            onAction = onNavigateToSecurity,
            modifier = Modifier
              .weight(1f)
              .testTag("module_malware_card"),
          )

          ModuleActionCard(
            title = "Battery",
            subtitle = telemetry.batteryTempCelsius?.let { String.format(Locale.US, "%.1f°C thermal", it) } ?: "Thermal live",
            badgeText = if (telemetry.batteryPercent >= 30) "Good" else "Low",
            badgeBg = colors.tertiaryFixed,
            badgeFg = colors.onTertiaryFixed,
            icon = Icons.Filled.BatteryChargingFull,
            iconTint = colors.ochre,
            iconBg = colors.tertiaryFixed,
            metricLeft = "Level",
            metricRight = "${telemetry.batteryPercent}%",
            metricRightColor = colors.ochre,
            actionLabel = "Health",
            actionTone = TactileButtonTone.SUBTLE,
            onAction = onNavigateToStatus,
            modifier = Modifier
              .weight(1f)
              .testTag("module_battery_card"),
          )
        }
      }
    }

    // Dedicated Permission Audit Module Card
    item {
      BotanicalCard(
        modifier = Modifier.testTag("home_permission_audit_card"),
        cornerRadius = 24.dp,
        contentPadding = 16.dp,
        onClick = onNavigateToPermissionAudit,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(colors.secondaryFixed),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.AdminPanelSettings,
              contentDescription = null,
              tint = colors.cobalt,
              modifier = Modifier.size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = stringResource(R.string.audit_home_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              StatusPillBadge(
                text = "Risk Tiers",
                containerColor = colors.secondaryFixed,
                contentColor = colors.onSecondaryFixed,
                showDot = false,
              )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = stringResource(R.string.audit_home_card_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        TactilePillButton(
          text = stringResource(R.string.audit_home_card_cta),
          icon = Icons.Filled.AdminPanelSettings,
          tone = TactileButtonTone.SECONDARY,
          compact = true,
          onClick = onNavigateToPermissionAudit,
          modifier = Modifier.testTag("home_permission_audit_button"),
        )
      }
    }

    // Cloud Sync & Live Remote Config Hub Card
    item(key = "home_cloud_hub_card") {
      val isRemote = uiState.remoteConfigPolicy.source == RemoteConfigSource.REMOTE
      BotanicalCard(
        modifier = Modifier.testTag("home_cloud_hub_card"),
        cornerRadius = 24.dp,
        contentPadding = 16.dp,
        onClick = onNavigateToCloudHub,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(colors.primaryFixed.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.CloudSync,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = stringResource(R.string.cloud_home_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              StatusPillBadge(
                text = if (isRemote) "Remote Active" else "Defaults",
                containerColor = if (isRemote) colors.primaryFixed else colors.innerTileSurface,
                contentColor = if (isRemote) colors.onPrimaryFixed else MaterialTheme.colorScheme.onSurfaceVariant,
                showDot = isRemote,
              )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = stringResource(R.string.cloud_home_card_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        TactilePillButton(
          text = stringResource(R.string.cloud_home_card_cta),
          icon = Icons.Filled.CloudSync,
          tone = TactileButtonTone.SUBTLE,
          compact = true,
          onClick = onNavigateToCloudHub,
          modifier = Modifier.testTag("home_cloud_hub_button"),
        )
      }
    }

    // Opt-in Background Telemetry Service Card
    item {
      BotanicalCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Background Telemetry Monitor",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (uiState.preferences.backgroundMonitorEnabled) {
                "Foreground service active · logging 7-day history"
              } else {
                "Opt-in persistent notification & 30s history logging"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Switch(
            checked = uiState.preferences.backgroundMonitorEnabled,
            onCheckedChange = { enabled ->
              if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                viewModel.setBackgroundMonitoring(enabled)
              }
            },
            modifier = Modifier.testTag("background_monitor_switch"),
          )
        }
      }
    }

    // Active Processes Top-5 Section
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "Active Processes",
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusPillBadge(
              text = "${uiState.totalProcessCount}",
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              showDot = false,
            )
          }
          TextButton(
            onClick = onNavigateToProcesses,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("home_view_all_processes"),
          ) {
            Text("View All", color = MaterialTheme.colorScheme.primary)
          }
        }

        BotanicalCard(cornerRadius = 24.dp, contentPadding = 12.dp) {
          if (uiState.activeProcesses.isEmpty()) {
            Text(
              text = "Scanning installed packages and active tasks…",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(8.dp),
            )
          } else {
            uiState.activeProcesses.forEachIndexed { index, proc ->
              HomeProcessRow(
                entry = proc,
                onClick = { onOpenProcessInspector(proc.packageName) },
              )
              if (index < uiState.activeProcesses.lastIndex) {
                HorizontalDivider(
                  color = colors.cardBorder.copy(alpha = 0.7f),
                  modifier = Modifier.padding(vertical = 6.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ModuleActionCard(
  title: String,
  subtitle: String,
  badgeText: String,
  badgeBg: Color,
  badgeFg: Color,
  icon: ImageVector,
  iconTint: Color,
  iconBg: Color,
  metricLeft: String,
  metricRight: String,
  metricRightColor: Color,
  actionLabel: String,
  actionTone: TactileButtonTone,
  onAction: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BotanicalCard(
    modifier = modifier,
    cornerRadius = 24.dp,
    contentPadding = 14.dp,
    onClick = onAction,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(20.dp),
        )
      }
      StatusPillBadge(
        text = badgeText,
        containerColor = badgeBg,
        contentColor = badgeFg,
        showDot = false,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )

    Spacer(modifier = Modifier.height(10.dp))

    BotanicalInnerTile(
      cornerRadius = 12.dp,
      contentPadding = 8.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = metricLeft,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = metricRight,
          style = MaterialTheme.typography.labelLarge,
          color = metricRightColor,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    TactilePillButton(
      text = actionLabel,
      tone = actionTone,
      compact = true,
      onClick = onAction,
    )
  }
}

@Composable
private fun HomeProcessRow(
  entry: ProcessEntry,
  onClick: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  val (pillBg, pillFg) = when (entry.status) {
    ProcessStatus.FOREGROUND, ProcessStatus.RUNNING -> colors.primaryFixed.copy(alpha = 0.65f) to colors.onPrimaryFixed
    ProcessStatus.BACKGROUND -> colors.secondaryFixed to colors.onSecondaryFixed
    ProcessStatus.CACHED, ProcessStatus.SYSTEM -> colors.innerTileSurface to MaterialTheme.colorScheme.onSurfaceVariant
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 6.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(colors.innerTileSurface),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (entry.isSystemApp) Icons.Filled.SettingsApplications else Icons.Filled.Security,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
    }

    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = entry.appName,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(8.dp))
        StatusPillBadge(
          text = entry.status.label,
          containerColor = pillBg,
          contentColor = pillFg,
          showDot = false,
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "${entry.categoryLabel} · UID ${entry.uid} · ${Formatters.formatBytes(entry.footprintBytes)}",
        style = MonoMetricSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(colors.innerTileSurface),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "${entry.totalPermissionCount}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun SetupBannerCard(
  title: String,
  body: String,
  icon: ImageVector,
  actionLabel: String,
  actionTag: String,
  dismissTag: String,
  onAction: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  BotanicalCard(
    containerColor = colors.innerTileSurface,
    cornerRadius = 22.dp,
    contentPadding = 14.dp,
  ) {
    Row(verticalAlignment = Alignment.Top) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag(dismissTag),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Dismiss $title")
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      TactilePillButton(
        text = actionLabel,
        tone = TactileButtonTone.PRIMARY,
        compact = true,
        onClick = onAction,
        modifier = Modifier
          .width(150.dp)
          .testTag(actionTag),
      )
    }
  }
}
