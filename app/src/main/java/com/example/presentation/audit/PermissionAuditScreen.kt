package com.example.presentation.audit

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AccessRiskLevel
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalGradientHeroCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.Formatters
import com.example.presentation.common.SegmentedHorizontalBar
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.ui.theme.LocalTelemetryColors

@Composable
fun PermissionAuditScreen(
  onNavigateBack: () -> Unit,
  onInspectPackage: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: PermissionAuditViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
      when (effect) {
        is PermissionAuditEffect.NavigateToProcessInspector -> {
          onInspectPackage(effect.packageName)
        }
        is PermissionAuditEffect.LaunchAppSettings -> {
          val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", effect.packageName, null)
          }
          runCatching { context.startActivity(intent) }
        }
      }
    }
  }

  PermissionAuditContent(
    uiState = uiState,
    onEvent = viewModel::onEvent,
    onNavigateBack = onNavigateBack,
    modifier = modifier,
  )
}

@Composable
fun PermissionAuditContent(
  uiState: PermissionAuditUiState,
  onEvent: (PermissionAuditEvent) -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalTelemetryColors.current
  val report = uiState.report

  val criticalCount = uiState.filteredRiskCounts[AccessRiskLevel.CRITICAL] ?: 0
  val highCount = uiState.filteredRiskCounts[AccessRiskLevel.HIGH] ?: 0
  val moderateCount = uiState.filteredRiskCounts[AccessRiskLevel.MODERATE] ?: 0
  val lowCount = uiState.filteredRiskCounts[AccessRiskLevel.LOW] ?: 0
  val scopedTotal = criticalCount + highCount + moderateCount + lowCount

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("permission_audit_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header with Back + Rescan
    item(key = "header", contentType = "header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(colors.innerTileSurface)
              .testTag("audit_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.audit_back_cd),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.audit_title),
              style = MaterialTheme.typography.headlineMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val subtitle = when {
              uiState.isScanning -> stringResource(R.string.audit_subtitle_loading)
              report != null -> "$scopedTotal apps with Dangerous permissions · ${report.totalInstalledApps} scanned"
              else -> stringResource(R.string.audit_home_card_subtitle)
            }
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        IconButton(
          onClick = { onEvent(PermissionAuditEvent.RunScan) },
          enabled = !uiState.isScanning,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(colors.innerTileSurface)
            .testTag("audit_rescan_icon_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = stringResource(R.string.audit_rescan),
          )
        }
      }
    }

    // Risk Posture Hero Card
    item(key = "hero", contentType = "hero") {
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
              imageVector = Icons.Filled.AdminPanelSettings,
              contentDescription = stringResource(R.string.audit_shield_cd),
              tint = colors.onPrimaryFixed,
              modifier = Modifier.size(28.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.audit_hero_title),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val detailText = when {
              uiState.isScanning -> "Inspecting Android PackageManager protectionLevel flags across installed apps…"
              uiState.errorMessage != null -> uiState.errorMessage
              report != null -> {
                val scopeLabel = if (uiState.includeSystemApps) "user & system apps" else "user-installed apps"
                "Showing $scopeLabel · ${report.totalGrantedDangerousPermissions} granted dangerous permissions · scanned ${Formatters.formatRelativeMinutes(report.scannedAtMillis)}."
              }
              else -> ""
            }
            Text(
              text = detailText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (uiState.isScanning) {
          Spacer(modifier = Modifier.height(12.dp))
          LinearProgressIndicator(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(CircleShape),
          )
        } else if (scopedTotal > 0) {
          Spacer(modifier = Modifier.height(14.dp))
          SegmentedHorizontalBar(
            segments = listOf(
              criticalCount.toFloat() to MaterialTheme.colorScheme.error,
              highCount.toFloat() to colors.ochre,
              moderateCount.toFloat() to colors.cobalt,
              lowCount.toFloat() to MaterialTheme.colorScheme.primary,
            ),
            height = 10.dp,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        TactilePillButton(
          text = if (uiState.isScanning) stringResource(R.string.audit_scanning) else stringResource(R.string.audit_rescan),
          icon = Icons.Filled.Refresh,
          tone = TactileButtonTone.PRIMARY,
          enabled = !uiState.isScanning,
          onClick = { onEvent(PermissionAuditEvent.RunScan) },
          modifier = Modifier.testTag("audit_rescan_button"),
        )
      }
    }

    // 2x2 Access Risk Tier Selector Grid
    item(key = "risk_tiers", contentType = "risk_tiers") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          RiskTierFilterTile(
            level = AccessRiskLevel.CRITICAL,
            count = criticalCount,
            selected = uiState.selectedRiskFilter == AccessRiskLevel.CRITICAL,
            onClick = { onEvent(PermissionAuditEvent.SelectRiskFilter(AccessRiskLevel.CRITICAL)) },
            modifier = Modifier.weight(1f),
          )
          RiskTierFilterTile(
            level = AccessRiskLevel.HIGH,
            count = highCount,
            selected = uiState.selectedRiskFilter == AccessRiskLevel.HIGH,
            onClick = { onEvent(PermissionAuditEvent.SelectRiskFilter(AccessRiskLevel.HIGH)) },
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          RiskTierFilterTile(
            level = AccessRiskLevel.MODERATE,
            count = moderateCount,
            selected = uiState.selectedRiskFilter == AccessRiskLevel.MODERATE,
            onClick = { onEvent(PermissionAuditEvent.SelectRiskFilter(AccessRiskLevel.MODERATE)) },
            modifier = Modifier.weight(1f),
          )
          RiskTierFilterTile(
            level = AccessRiskLevel.LOW,
            count = lowCount,
            selected = uiState.selectedRiskFilter == AccessRiskLevel.LOW,
            onClick = { onEvent(PermissionAuditEvent.SelectRiskFilter(AccessRiskLevel.LOW)) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Search + Filter Chips + View Mode Switcher
    item(key = "controls", contentType = "controls") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = { onEvent(PermissionAuditEvent.SearchChanged(it)) },
          placeholder = { Text(stringResource(R.string.audit_search_placeholder)) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { onEvent(PermissionAuditEvent.SearchChanged("")) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = stringResource(R.string.audit_clear_search_cd),
                )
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
            .fillMaxWidth()
            .testTag("audit_search_field"),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = uiState.grantedOnly,
            onClick = { onEvent(PermissionAuditEvent.ToggleGrantedOnly) },
            label = { Text(stringResource(R.string.audit_filter_granted_only)) },
            modifier = Modifier.testTag("audit_filter_granted_only"),
          )
          FilterChip(
            selected = uiState.includeSystemApps,
            onClick = { onEvent(PermissionAuditEvent.ToggleIncludeSystemApps) },
            label = { Text(stringResource(R.string.audit_filter_system)) },
            modifier = Modifier.testTag("audit_filter_include_system"),
          )
          uiState.selectedCategoryFilter?.let { activeCategory ->
            FilterChip(
              selected = true,
              onClick = { onEvent(PermissionAuditEvent.SelectCategoryFilter(null)) },
              label = { Text("${activeCategory.title} ✕") },
              modifier = Modifier.testTag("audit_clear_category_filter"),
            )
          }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = uiState.viewMode == AuditViewMode.APPS_BY_RISK,
            onClick = { onEvent(PermissionAuditEvent.SelectViewMode(AuditViewMode.APPS_BY_RISK)) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("audit_mode_apps"),
          ) {
            Text(stringResource(R.string.audit_tab_apps))
          }
          SegmentedButton(
            selected = uiState.viewMode == AuditViewMode.RISK_CATEGORIES,
            onClick = { onEvent(PermissionAuditEvent.SelectViewMode(AuditViewMode.RISK_CATEGORIES)) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("audit_mode_categories"),
          ) {
            Text(stringResource(R.string.audit_tab_categories))
          }
        }
      }
    }

    // Active Risk Tier Guidance Banner when filtered
    uiState.selectedRiskFilter?.let { activeTier ->
      item(key = "tier_guidance", contentType = "banner") {
        val (accent, bg, fg) = riskColorsFor(activeTier)
        BotanicalInnerTile(containerColor = bg, cornerRadius = 18.dp, contentPadding = 12.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${activeTier.label} Access Risk",
                style = MaterialTheme.typography.titleSmall,
                color = fg,
              )
              Text(
                text = activeTier.guidance,
                style = MaterialTheme.typography.bodySmall,
                color = fg.copy(alpha = 0.85f),
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPillBadge(
              text = "Clear",
              containerColor = colors.cardSurface,
              contentColor = accent,
              showDot = false,
              modifier = Modifier
                .clip(CircleShape)
                .clickable { onEvent(PermissionAuditEvent.SelectRiskFilter(null)) }
                .minimumInteractiveComponentSize()
                .testTag("audit_clear_risk_filter"),
            )
          }
        }
      }
    }

    // Main List Body
    if (uiState.viewMode == AuditViewMode.APPS_BY_RISK) {
      if (!uiState.isScanning && uiState.visibleApps.isEmpty()) {
        item(key = "empty_apps", contentType = "empty") {
          AuditEmptyStateCard()
        }
      } else {
        items(
          items = uiState.visibleApps,
          key = { it.packageName },
          contentType = { "audited_app" },
        ) { app ->
          AuditedAppRiskCard(
            app = app,
            isExpanded = app.packageName in uiState.expandedPackages,
            onToggleExpand = { onEvent(PermissionAuditEvent.ToggleExpandApp(app.packageName)) },
            onInspectPackage = { onEvent(PermissionAuditEvent.InspectPackage(app.packageName)) },
            onOpenSettings = { onEvent(PermissionAuditEvent.OpenSystemSettings(app.packageName)) },
            modifier = Modifier.testTag("audit_app_${app.packageName}"),
          )
        }
      }
    } else {
      if (!uiState.isScanning && uiState.visibleCategories.isEmpty()) {
        item(key = "empty_categories", contentType = "empty") {
          AuditEmptyStateCard()
        }
      } else {
        items(
          items = uiState.visibleCategories,
          key = { it.category.name },
          contentType = { "risk_category" },
        ) { breakdown ->
          RiskCategoryBreakdownCard(
            breakdown = breakdown,
            totalAuditedApps = scopedTotal,
            onSelectCategory = { onEvent(PermissionAuditEvent.SelectCategoryFilter(breakdown.category)) },
            onInspectApp = { pkg -> onEvent(PermissionAuditEvent.InspectPackage(pkg)) },
            modifier = Modifier.testTag("audit_category_${breakdown.category.name.lowercase()}"),
          )
        }
      }
    }
  }
}

@Composable
private fun AuditEmptyStateCard() {
  BotanicalCard(cornerRadius = 24.dp, contentPadding = 22.dp) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.VerifiedUser,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(38.dp),
      )
      Text(
        text = stringResource(R.string.audit_empty_title),
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = stringResource(R.string.audit_empty_body),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
