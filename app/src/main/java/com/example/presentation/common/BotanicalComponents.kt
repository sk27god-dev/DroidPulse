package com.example.presentation.common

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DisplayStatMedium
import com.example.ui.theme.LocalTelemetryColors

@Composable
fun BotanicalCard(
  modifier: Modifier = Modifier,
  containerColor: Color = LocalTelemetryColors.current.cardSurface,
  borderColor: Color = LocalTelemetryColors.current.cardBorder,
  cornerRadius: Dp = 26.dp,
  contentPadding: Dp = 18.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Surface(
    modifier = modifier
      .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
    shape = shape,
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    shadowElevation = if (LocalTelemetryColors.current.isDark) 0.dp else 2.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(contentPadding),
      content = content,
    )
  }
}

@Composable
fun BotanicalGradientHeroCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = LocalTelemetryColors.current
  val shape = RoundedCornerShape(28.dp)
  val brush = if (colors.isDark) {
    Brush.verticalGradient(
      colors = listOf(
        colors.cardSurface,
        colors.innerTileSurface,
      ),
    )
  } else {
    Brush.verticalGradient(
      colors = listOf(
        colors.cardSurface,
        Color(0xFFEDF7E3),
      ),
    )
  }
  Surface(
    modifier = modifier,
    shape = shape,
    color = Color.Transparent,
    border = BorderStroke(1.dp, colors.cardBorder),
    shadowElevation = if (colors.isDark) 0.dp else 2.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(brush)
        .padding(18.dp),
      content = content,
    )
  }
}

@Composable
fun BotanicalInnerTile(
  modifier: Modifier = Modifier,
  containerColor: Color = LocalTelemetryColors.current.innerTileSurface,
  cornerRadius: Dp = 16.dp,
  contentPadding: Dp = 12.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Surface(
    modifier = modifier
      .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
    shape = shape,
    color = containerColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(contentPadding),
      content = content,
    )
  }
}

enum class TactileButtonTone {
  PRIMARY,
  SECONDARY,
  DANGER,
  LIME,
  SUBTLE,
}

@Composable
fun TactilePillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  tone: TactileButtonTone = TactileButtonTone.PRIMARY,
  enabled: Boolean = true,
  compact: Boolean = false,
) {
  val colors = LocalTelemetryColors.current
  val scheme = MaterialTheme.colorScheme
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val (bgColor, lipColor, fgColor) = when (tone) {
    TactileButtonTone.PRIMARY -> Triple(scheme.primary, colors.primaryShadowLip, scheme.onPrimary)
    TactileButtonTone.SECONDARY -> Triple(scheme.secondary, colors.secondaryShadowLip, scheme.onSecondary)
    TactileButtonTone.DANGER -> Triple(scheme.error, colors.errorShadowLip, scheme.onError)
    TactileButtonTone.LIME -> Triple(colors.primaryFixed, colors.oliveBright, colors.onPrimaryFixed)
    TactileButtonTone.SUBTLE -> Triple(colors.innerTileSurface, colors.cardBorder, scheme.onSurface)
  }

  val lipDepth = if (tone == TactileButtonTone.SUBTLE) 2.dp else 4.dp
  val pressOffset by animateDpAsState(
    targetValue = if (isPressed) lipDepth else 0.dp,
    label = "tactilePress",
  )

  val minHeight = if (compact) 44.dp else 48.dp

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .padding(bottom = lipDepth),
  ) {
    // 3D bottom lip layer
    Box(
      modifier = Modifier
        .matchParentSize()
        .offset(y = lipDepth)
        .clip(CircleShape)
        .background(if (enabled) lipColor else lipColor.copy(alpha = 0.4f)),
    )
    // Top tactile pill surface
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = minHeight)
        .offset(y = pressOffset)
        .clip(CircleShape)
        .background(if (enabled) bgColor else bgColor.copy(alpha = 0.5f))
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        )
        .padding(horizontal = if (compact) 14.dp else 20.dp, vertical = if (compact) 10.dp else 12.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = fgColor,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = fgColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun StatusPillBadge(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  showDot: Boolean = true,
  dotColor: Color = contentColor,
) {
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = containerColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (showDot) {
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(dotColor),
        )
        Spacer(modifier = Modifier.width(6.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ScreenHeroHeader(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  dotColor: Color = MaterialTheme.colorScheme.primary,
  trailingContent: @Composable (() -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(3.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(dotColor),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    if (trailingContent != null) {
      Spacer(modifier = Modifier.width(12.dp))
      trailingContent()
    }
  }
}

@Composable
fun KpiSparklineTile(
  label: String,
  valueText: String,
  unitText: String,
  icon: ImageVector,
  accentColor: Color,
  iconContainerColor: Color,
  sparklinePoints: List<Float>,
  deltaLabel: String,
  statusLabel: String,
  progressFraction: Float,
  footerText: String,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val colors = LocalTelemetryColors.current
  val safeProgress = if (progressFraction.isFinite()) progressFraction.coerceIn(0f, 1f) else 0f

  BotanicalCard(
    modifier = modifier,
    cornerRadius = 24.dp,
    contentPadding = 14.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(iconContainerColor),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(16.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(verticalAlignment = Alignment.Bottom) {
      Text(
        text = valueText,
        style = DisplayStatMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
      if (unitText.isNotEmpty()) {
        Spacer(modifier = Modifier.width(3.dp))
        Text(
          text = unitText,
          style = MaterialTheme.typography.labelLarge,
          color = accentColor,
          modifier = Modifier.padding(bottom = 4.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    MiniSparkline(
      points = sparklinePoints,
      lineColor = accentColor,
      modifier = Modifier
        .fillMaxWidth()
        .height(26.dp),
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = deltaLabel,
        style = MaterialTheme.typography.labelSmall,
        color = accentColor,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = statusLabel,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(CircleShape)
        .background(colors.trackBackground),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(safeProgress.coerceAtLeast(0.04f))
          .height(6.dp)
          .clip(CircleShape)
          .background(accentColor),
      )
    }

    Spacer(modifier = Modifier.height(5.dp))

    Text(
      text = footerText,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
