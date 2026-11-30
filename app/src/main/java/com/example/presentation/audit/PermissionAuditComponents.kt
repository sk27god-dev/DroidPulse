package com.example.presentation.audit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AccessRiskLevel
import com.example.domain.model.AuditedAppPermissions
import com.example.domain.model.DangerousPermissionItem
import com.example.domain.model.PermissionRiskCategory
import com.example.domain.model.RiskCategoryBreakdown
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.ProgressMetricBar
import com.example.presentation.common.StatusPillBadge
import com.example.ui.theme.DisplayStatMedium
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricSmall

@Composable
fun riskColorsFor(level: AccessRiskLevel): Triple<Color, Color, Color> {
  val colors = LocalTelemetryColors.current
  val scheme = MaterialTheme.colorScheme
  return when (level) {
    AccessRiskLevel.CRITICAL -> Triple(scheme.error, scheme.errorContainer, scheme.onErrorContainer)
    AccessRiskLevel.HIGH -> Triple(colors.ochre, colors.tertiaryFixed, colors.onTertiaryFixed)
    AccessRiskLevel.MODERATE -> Triple(colors.cobalt, colors.secondaryFixed, colors.onSecondaryFixed)
    AccessRiskLevel.LOW -> Triple(scheme.primary, colors.primaryFixed, colors.onPrimaryFixed)
  }
}

fun categoryIconFor(category: PermissionRiskCategory): ImageVector = when (category) {
  PermissionRiskCategory.SMS_AND_CALL_LOGS -> Icons.Filled.Sms
  PermissionRiskCategory.LOCATION -> Icons.Filled.LocationOn
  PermissionRiskCategory.CAMERA_AND_MICROPHONE -> Icons.Filled.CameraAlt
  PermissionRiskCategory.CONTACTS_AND_CALENDAR -> Icons.Filled.Contacts
  PermissionRiskCategory.PHONE_AND_IDENTITY -> Icons.Filled.Phone
  PermissionRiskCategory.STORAGE_AND_MEDIA -> Icons.Filled.Folder
  PermissionRiskCategory.SENSORS_AND_ACTIVITY -> Icons.Filled.MonitorHeart
  PermissionRiskCategory.OTHER_DANGEROUS -> Icons.Filled.BluetoothSearching
}

@Composable
fun RiskTierFilterTile(
  level: AccessRiskLevel,
  count: Int,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalTelemetryColors.current
  val (accent, containerBg, onContainer) = riskColorsFor(level)

  Surface(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .testTag("audit_risk_tier_${level.name.lowercase()}"),
    shape = RoundedCornerShape(22.dp),
    color = if (selected) containerBg else colors.cardSurface,
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) accent else colors.cardBorder,
    ),
    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(accent),
        )
        Text(
          text = level.label.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) onContainer else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Bold,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "$count",
        style = DisplayStatMedium,
        color = if (selected) onContainer else accent,
      )
      Text(
        text = if (count == 1) "1 app" else "$count apps",
        style = MaterialTheme.typography.bodySmall,
        color = if (selected) onContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuditedAppRiskCard(
  app: AuditedAppPermissions,
  isExpanded: Boolean,
  onToggleExpand: () -> Unit,
  onInspectPackage: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalTelemetryColors.current
  val (accent, pillBg, pillFg) = riskColorsFor(app.riskLevel)

  BotanicalCard(
    modifier = modifier,
    cornerRadius = 24.dp,
    contentPadding = 16.dp,
    onClick = onToggleExpand,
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
            .size(42.dp)
            .clip(CircleShape)
            .background(pillBg),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "${app.riskScore}",
            style = MaterialTheme.typography.labelLarge,
            color = pillFg,
            fontWeight = FontWeight.ExtraBold,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = app.appName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = app.packageName,
            style = MonoMetricSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Row(verticalAlignment = Alignment.CenterVertically) {
        StatusPillBadge(
          text = app.riskLevel.label,
          containerColor = pillBg,
          contentColor = pillFg,
          showDot = true,
          dotColor = accent,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
          imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = stringResource(R.string.audit_expand_cd),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(22.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = app.riskSummary,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(8.dp))

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (app.isSideloaded) {
        StatusPillBadge(
          text = stringResource(R.string.audit_badge_sideloaded),
          containerColor = MaterialTheme.colorScheme.errorContainer,
          contentColor = MaterialTheme.colorScheme.onErrorContainer,
          showDot = false,
        )
      }
      if (app.isSystemApp) {
        StatusPillBadge(
          text = stringResource(R.string.audit_badge_system),
          containerColor = colors.innerTileSurface,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          showDot = false,
        )
      }
      app.topCategories.forEach { category ->
        StatusPillBadge(
          text = category.title,
          containerColor = colors.innerTileSurface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          showDot = false,
        )
      }
    }

    AnimatedVisibility(visible = isExpanded) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = colors.cardBorder)
        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = "Dangerous Permissions (${app.grantedDangerousCount} granted / ${app.requestedDangerousCount} declared)",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          app.dangerousPermissions.forEach { perm ->
            DangerousPermissionRow(item = perm)
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onInspectPackage,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("audit_inspect_${app.packageName}"),
          ) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.audit_inspect_package),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          OutlinedButton(
            onClick = onOpenSettings,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("audit_settings_${app.packageName}"),
          ) {
            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.audit_open_app_settings),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DangerousPermissionRow(item: DangerousPermissionItem) {
  val colors = LocalTelemetryColors.current
  val (pillBg, pillFg, labelRes) = if (item.isGranted) {
    Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, R.string.audit_badge_granted)
  } else {
    Triple(colors.cardSurface, MaterialTheme.colorScheme.onSurfaceVariant, R.string.audit_badge_declared)
  }

  BotanicalInnerTile(cornerRadius = 14.dp, contentPadding = 10.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = categoryIconFor(item.category),
          contentDescription = null,
          tint = if (item.isGranted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.shortName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = item.category.title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      StatusPillBadge(
        text = stringResource(labelRes),
        containerColor = pillBg,
        contentColor = pillFg,
        showDot = item.isGranted,
      )
    }
  }
}

@Composable
fun RiskCategoryBreakdownCard(
  breakdown: RiskCategoryBreakdown,
  totalAuditedApps: Int,
  onSelectCategory: () -> Unit,
  onInspectApp: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalTelemetryColors.current
  val (accent, pillBg, pillFg) = riskColorsFor(breakdown.highestRiskLevel)
  val ratio = (breakdown.totalAppsCount.toFloat() / totalAuditedApps.coerceAtLeast(1).toFloat())
    .coerceIn(0.05f, 1f)

  BotanicalCard(
    modifier = modifier,
    cornerRadius = 24.dp,
    contentPadding = 16.dp,
    onClick = onSelectCategory,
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
            .size(42.dp)
            .clip(CircleShape)
            .background(pillBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = categoryIconFor(breakdown.category),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = breakdown.category.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = breakdown.category.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      StatusPillBadge(
        text = "${breakdown.grantedAppsCount} granted",
        containerColor = pillBg,
        contentColor = pillFg,
        showDot = breakdown.grantedAppsCount > 0,
        dotColor = accent,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "${breakdown.totalAppsCount} apps declare this access",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Peak: ${breakdown.highestRiskLevel.label}",
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
    }

    Spacer(modifier = Modifier.height(6.dp))
    ProgressMetricBar(fraction = ratio, fillColor = accent, height = 6.dp)

    if (breakdown.apps.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        breakdown.apps.take(3).forEach { app ->
          BotanicalInnerTile(
            cornerRadius = 12.dp,
            contentPadding = 10.dp,
            onClick = { onInspectApp(app.packageName) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.appName,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = app.packageName,
                  style = MonoMetricSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = "Inspect ${app.appName}",
                tint = colors.cobalt,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }
  }
}
