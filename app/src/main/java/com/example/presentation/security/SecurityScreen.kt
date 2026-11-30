package com.example.presentation.security

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.FlaggedApp
import com.example.domain.model.SecurityLogEntry
import com.example.domain.model.SecurityLogStatus
import com.example.domain.model.ThreatSeverity
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalGradientHeroCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.Formatters
import com.example.presentation.common.GuardianShieldMascot
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricSmall

@Composable
fun SecurityScreen(
  onNavigateBack: (() -> Unit)? = null,
  onNavigateToPermissionAudit: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  viewModel: SecurityViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val colors = LocalTelemetryColors.current
  val context = LocalContext.current

  val apkPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      viewModel.inspectApkUri(uri.toString())
    }
  }

  val report = (uiState.scanState as? SecurityScanState.Success)?.report
  val isClean = report == null || (report.criticalCount == 0 && report.warningCount == 0)
  val filteredLogs = uiState.logs.filter { log ->
    uiState.searchQuery.isBlank() ||
      log.title.contains(uiState.searchQuery, ignoreCase = true) ||
      log.detail.contains(uiState.searchQuery, ignoreCase = true)
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("security_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header with Back button + Search toggle
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          if (onNavigateBack != null) {
            IconButton(
              onClick = onNavigateBack,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(colors.innerTileSurface)
                .testTag("security_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(12.dp))
          }
          Column {
            Text("Security Alerts", style = MaterialTheme.typography.headlineMedium)
            Text(
              text = "Review security logs, offline threats & permissions",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        IconButton(
          onClick = viewModel::toggleSearchBar,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(colors.innerTileSurface)
            .testTag("security_search_toggle"),
        ) {
          Icon(
            imageVector = if (uiState.showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
            contentDescription = "Search security logs",
          )
        }
      }
    }

    if (uiState.showSearchBar) {
      item {
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = viewModel::onSearchQueryChanged,
          placeholder = { Text("Filter alerts or package logs") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          shape = CircleShape,
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.cardSurface,
            unfocusedContainerColor = colors.cardSurface,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("security_search_input"),
        )
      }
    }

    // Active Protection Banner + Run full scan
    item {
      BotanicalGradientHeroCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(52.dp)
              .clip(CircleShape)
              .background(colors.primaryFixed),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = "DroidPulse Protection",
              tint = colors.onPrimaryFixed,
              modifier = Modifier.size(28.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "DroidPulse Protection",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              StatusPillBadge(
                text = "ACTIVE",
                containerColor = colors.primaryFixed,
                contentColor = colors.onPrimaryFixed,
                showDot = true,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            val statusSummary = when (val st = uiState.scanState) {
              is SecurityScanState.Loading -> "Scanning installed packages against ${uiState.threatDbSignaturesCount} offline signatures…"
              is SecurityScanState.Error -> st.message
              is SecurityScanState.Success -> {
                val r = st.report
                val verdict = if (r.criticalCount == 0 && r.warningCount == 0) "Clean" else "${r.criticalCount} critical, ${r.warningCount} warnings"
                "Status: $verdict · ${r.totalPackagesScanned} packages verified on ${Build.MODEL}."
              }
            }
            Text(
              text = statusSummary,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (uiState.scanState is SecurityScanState.Loading) {
          Spacer(modifier = Modifier.height(10.dp))
          LinearProgressIndicator(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(CircleShape),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Filled.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Offline heuristics",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          TactilePillButton(
            text = "Run full scan",
            icon = Icons.Filled.Radar,
            tone = TactileButtonTone.PRIMARY,
            compact = true,
            enabled = uiState.scanState !is SecurityScanState.Loading,
            onClick = viewModel::runPackageScan,
            modifier = Modifier
              .weight(1.1f)
              .testTag("run_security_scan_button"),
          )
        }
      }
    }

    // Security & Malware Logs (Persisted in Room)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Security & Malware Logs", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.width(8.dp))
            StatusPillBadge(
              text = "${filteredLogs.size}",
              containerColor = colors.innerTileSurface,
              contentColor = MaterialTheme.colorScheme.onSurface,
              showDot = false,
            )
          }
          if (uiState.logs.isNotEmpty()) {
            TextButton(
              onClick = viewModel::clearHistoryLogs,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("security_clear_logs_button"),
            ) {
              Text("Clear history", color = MaterialTheme.colorScheme.primary)
            }
          }
        }

        if (filteredLogs.isEmpty()) {
          BotanicalCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
            Text(
              text = "No security audit logs recorded yet. Tap Run full scan to log a verification snapshot.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            filteredLogs.take(5).forEach { log ->
              SecurityLogCard(entry = log)
            }
          }
        }
      }
    }

    // Guardian Mascot Status Card
    item {
      BotanicalCard(
        cornerRadius = 26.dp,
        contentPadding = 18.dp,
        containerColor = colors.innerTileSurface,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "GUARDIAN STATUS",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (isClean) "You're completely guarded" else "Review flagged packages",
              style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (isClean) {
                "Offline signature matching & certificate auditing found zero high-risk threats."
              } else {
                "Inspect sideloaded or high-privilege apps below and revoke unnecessary access."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          GuardianShieldMascot(isClean = isClean)
        }
      }
    }

    // Active Protection Modules + APK Inspector SAF Launcher
    item {
      BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Active Protection Modules", style = MaterialTheme.typography.titleLarge)
          Text("4 of 4 Live", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (onNavigateToPermissionAudit != null) {
            ProtectionModuleRow(
              icon = Icons.Filled.AdminPanelSettings,
              iconBg = colors.tertiaryFixed,
              iconTint = colors.ochre,
              title = "Dangerous Permission Audit",
              subtitle = "Scan all apps & categorize by access risk",
              pillText = "Open Audit",
              pillBg = colors.tertiaryFixed,
              pillFg = colors.onTertiaryFixed,
              onClick = onNavigateToPermissionAudit,
              modifier = Modifier.testTag("security_open_permission_audit"),
            )
          }
          ProtectionModuleRow(
            icon = Icons.Filled.Shield,
            iconBg = colors.primaryFixed,
            iconTint = colors.onPrimaryFixed,
            title = "Offline Threat Database",
            subtitle = "${uiState.threatDbSignaturesCount} local package & SHA-256 signatures",
            pillText = "Enabled",
            pillBg = colors.primaryFixed,
            pillFg = colors.onPrimaryFixed,
          )
          ProtectionModuleRow(
            icon = Icons.Filled.Wifi,
            iconBg = colors.secondaryFixed,
            iconTint = colors.cobalt,
            title = "Certificate & Installer Audit",
            subtitle = "Flags sideloaded high-privilege apps",
            pillText = "Protected",
            pillBg = colors.secondaryFixed,
            pillFg = colors.onSecondaryFixed,
          )
          if (uiState.featureApkScannerEnabled) {
            ProtectionModuleRow(
              icon = Icons.Filled.FileOpen,
              iconBg = colors.primaryFixed.copy(alpha = 0.7f),
              iconTint = MaterialTheme.colorScheme.primary,
              title = "APK File Inspector (SAF)",
              subtitle = "Inspect any local .apk before installing",
              pillText = "Inspect",
              pillBg = colors.primaryFixed,
              pillFg = colors.onPrimaryFixed,
              onClick = { apkPickerLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
              modifier = Modifier.testTag("inspect_apk_button"),
            )
          } else {
            ProtectionModuleRow(
              icon = Icons.Filled.FileOpen,
              iconBg = colors.innerTileSurface,
              iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
              title = "APK File Inspector (SAF)",
              subtitle = stringResource(R.string.cloud_feature_disabled_apk),
              pillText = "Paused",
              pillBg = colors.innerTileSurface,
              pillFg = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        uiState.apkInspectionResult?.let { apk ->
          Spacer(modifier = Modifier.height(12.dp))
          BotanicalInnerTile(cornerRadius = 16.dp, contentPadding = 12.dp) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(apk.fileName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
              TextButton(onClick = viewModel::clearApkResult) { Text("Dismiss") }
            }
            Text(apk.verdict, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            apk.certSha256?.let { sha ->
              Text("SHA-256: ${sha.take(24)}…", style = MonoMetricSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }

    // Detailed Flagged Apps & Permission Groups Audit (preserved)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = uiState.tabMode == SecurityTabMode.FLAGGED_APPS,
            onClick = { viewModel.selectTabMode(SecurityTabMode.FLAGGED_APPS) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("security_mode_flagged"),
          ) {
            Text("Flagged Apps")
          }
          SegmentedButton(
            selected = uiState.tabMode == SecurityTabMode.PERMISSION_GROUPS,
            onClick = { viewModel.selectTabMode(SecurityTabMode.PERMISSION_GROUPS) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("security_mode_permissions"),
          ) {
            Text("Permission Groups")
          }
        }

        if (uiState.tabMode == SecurityTabMode.FLAGGED_APPS) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = uiState.selectedSeverity == null,
              onClick = { viewModel.selectSeverityFilter(null) },
              label = { Text("All") },
              modifier = Modifier.testTag("filter_all"),
            )
            FilterChip(
              selected = uiState.selectedSeverity == ThreatSeverity.CRITICAL,
              onClick = { viewModel.selectSeverityFilter(ThreatSeverity.CRITICAL) },
              label = { Text("Critical") },
              modifier = Modifier.testTag("filter_critical"),
            )
            FilterChip(
              selected = uiState.selectedSeverity == ThreatSeverity.WARNING,
              onClick = { viewModel.selectSeverityFilter(ThreatSeverity.WARNING) },
              label = { Text("Warning") },
              modifier = Modifier.testTag("filter_warning"),
            )
          }
        }
      }
    }

    if (report != null) {
      if (uiState.tabMode == SecurityTabMode.FLAGGED_APPS) {
        val visibleApps = report.flaggedApps.filter { app ->
          uiState.selectedSeverity == null || app.severity == uiState.selectedSeverity
        }
        if (visibleApps.isEmpty()) {
          item {
            BotanicalCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
              Text(
                text = "No flagged packages for this severity filter.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          items(visibleApps, key = { it.packageName }) { app ->
            FlaggedPackageCard(
              app = app,
              onOpenSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                  data = Uri.fromParts("package", app.packageName, null)
                }
                runCatching { context.startActivity(intent) }
              },
            )
          }
        }
      } else {
        if (report.permissionGroups.isEmpty()) {
          item {
            BotanicalCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
              Text(
                text = "No high-risk permission clusters detected across user-installed packages.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          items(report.permissionGroups, key = { it.groupName }) { group ->
            BotanicalCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(group.groupName, style = MaterialTheme.typography.titleMedium)
                StatusPillBadge(
                  text = "${group.apps.size} apps",
                  containerColor = colors.tertiaryFixed,
                  contentColor = colors.onTertiaryFixed,
                  showDot = false,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(group.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(modifier = Modifier.height(6.dp))
              group.apps.take(4).forEach { app ->
                Text("• ${app.appName} (${app.packageName})", style = MonoMetricSmall)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SecurityLogCard(entry: SecurityLogEntry) {
  val colors = LocalTelemetryColors.current
  val (icon, iconBg, iconTint, pillBg, pillFg) = when (entry.status) {
    SecurityLogStatus.CLEAN -> LogVisual(Icons.Filled.CheckCircle, colors.primaryFixed, colors.onPrimaryFixed, colors.primaryFixed, colors.onPrimaryFixed)
    SecurityLogStatus.WARNING -> LogVisual(Icons.Filled.Warning, colors.tertiaryFixed, colors.ochre, colors.tertiaryFixed, colors.onTertiaryFixed)
    SecurityLogStatus.CRITICAL -> LogVisual(Icons.Filled.Security, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
    SecurityLogStatus.UPDATED -> LogVisual(Icons.Filled.VerifiedUser, colors.secondaryFixed, colors.cobalt, colors.secondaryFixed, colors.onSecondaryFixed)
    SecurityLogStatus.INFO -> LogVisual(Icons.Filled.Shield, colors.innerTileSurface, MaterialTheme.colorScheme.primary, colors.innerTileSurface, MaterialTheme.colorScheme.onSurface)
  }

  BotanicalCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(8.dp))
          StatusPillBadge(
            text = entry.status.label,
            containerColor = pillBg,
            contentColor = pillFg,
            showDot = true,
          )
        }
        Text(
          text = Formatters.formatLogTimestamp(entry.timestampMillis),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = entry.detail,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (!entry.packageTag.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(6.dp))
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(colors.innerTileSurface)
              .padding(horizontal = 8.dp, vertical = 3.dp),
          ) {
            Text(
              text = entry.packageTag,
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

private data class LogVisual(
  val icon: ImageVector,
  val iconBg: Color,
  val iconTint: Color,
  val pillBg: Color,
  val pillFg: Color,
)

@Composable
private fun ProtectionModuleRow(
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  title: String,
  subtitle: String,
  pillText: String,
  pillBg: Color,
  pillFg: Color,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  BotanicalInnerTile(
    modifier = modifier,
    cornerRadius = 18.dp,
    contentPadding = 12.dp,
    onClick = onClick,
  ) {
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
            .background(iconBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(title, style = MaterialTheme.typography.titleSmall)
          Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      StatusPillBadge(
        text = pillText,
        containerColor = pillBg,
        contentColor = pillFg,
        showDot = true,
      )
    }
  }
}

@Composable
private fun FlaggedPackageCard(
  app: FlaggedApp,
  onOpenSettings: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  val (pillBg, pillFg) = when (app.severity) {
    ThreatSeverity.CRITICAL -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    ThreatSeverity.WARNING -> colors.tertiaryFixed to colors.onTertiaryFixed
    ThreatSeverity.INFO -> colors.secondaryFixed to colors.onSecondaryFixed
  }
  BotanicalCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(app.appName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(app.packageName, style = MonoMetricSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      StatusPillBadge(
        text = "${app.severity.label} ${app.riskScore}",
        containerColor = pillBg,
        contentColor = pillFg,
        showDot = true,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(app.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    Spacer(modifier = Modifier.height(10.dp))
    OutlinedButton(
      onClick = onOpenSettings,
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize(),
    ) {
      Text("Open Android App Info")
    }
  }
}
