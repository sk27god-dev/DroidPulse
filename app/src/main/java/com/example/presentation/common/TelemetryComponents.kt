package com.example.presentation.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.HealthStatus
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun TelemetryCard(
  modifier: Modifier = Modifier,
  containerColor: Color = LocalTelemetryColors.current.cardSurface,
  borderColor: Color = LocalTelemetryColors.current.cardBorder,
  content: @Composable ColumnScope.() -> Unit,
) {
  BotanicalCard(
    modifier = modifier,
    containerColor = containerColor,
    borderColor = borderColor,
    content = content,
  )
}

@Composable
fun HealthStatusBadge(
  status: HealthStatus,
  modifier: Modifier = Modifier,
) {
  val telemetry = LocalTelemetryColors.current
  val (fg, bg) = when (status) {
    HealthStatus.OPTIMAL -> telemetry.onPrimaryFixed to telemetry.primaryFixed
    HealthStatus.WARM -> telemetry.onTertiaryFixed to telemetry.tertiaryFixed
    HealthStatus.ELEVATED -> telemetry.onTertiaryFixed to telemetry.tertiaryFixed
    HealthStatus.CRITICAL -> MaterialTheme.colorScheme.onErrorContainer to MaterialTheme.colorScheme.errorContainer
  }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(7.dp)
          .clip(CircleShape)
          .background(fg),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = status.label,
        style = MaterialTheme.typography.labelMedium,
        color = fg,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun CpuArcGauge(
  cpuPercent: Float?,
  subtitle: String,
  modifier: Modifier = Modifier,
  size: Dp = 144.dp,
) {
  val telemetry = LocalTelemetryColors.current
  val safeCpu = cpuPercent?.takeIf { it.isFinite() }?.coerceIn(0f, 100f)
  val targetSweep = ((safeCpu ?: 0f) / 100f) * 250f
  val animatedSweep by animateFloatAsState(
    targetValue = targetSweep,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "cpuSweep",
  )

  val activeColor = when {
    safeCpu == null -> MaterialTheme.colorScheme.onSurfaceVariant
    safeCpu >= 85f -> telemetry.crimson
    safeCpu >= 65f -> telemetry.amber
    else -> MaterialTheme.colorScheme.primary
  }

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeWidth = 12.dp.toPx()
      val inset = strokeWidth / 2f
      val arcSize = Size(
        (this.size.width - strokeWidth).coerceAtLeast(1f),
        (this.size.height - strokeWidth).coerceAtLeast(1f),
      )
      val topLeft = Offset(inset, inset)

      drawArc(
        color = telemetry.trackBackground,
        startAngle = 145f,
        sweepAngle = 250f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )

      if (safeCpu != null) {
        drawArc(
          brush = Brush.sweepGradient(
            colors = listOf(telemetry.emerald, telemetry.cobalt, activeColor),
          ),
          startAngle = 145f,
          sweepAngle = animatedSweep.coerceIn(0f, 250f),
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = safeCpu?.let { String.format(Locale.US, "%.0f%%", it) } ?: "N/A",
        style = MonoMetricLarge,
        color = activeColor,
      )
      Text(
        text = subtitle,
        style = MonoMetricSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun StorageRingChart(
  usedPercent: Float,
  centerLabel: String,
  modifier: Modifier = Modifier,
  size: Dp = 104.dp,
) {
  val telemetry = LocalTelemetryColors.current
  val safeUsed = if (usedPercent.isFinite()) usedPercent.coerceIn(0f, 100f) else 0f
  val sweep by animateFloatAsState(
    targetValue = (safeUsed / 100f) * 360f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "storageSweep",
  )
  val ringColor = when {
    safeUsed >= 90f -> telemetry.crimson
    safeUsed >= 75f -> telemetry.amber
    else -> telemetry.emerald
  }

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeWidth = 10.dp.toPx()
      val inset = strokeWidth / 2f
      val arcSize = Size(
        (this.size.width - strokeWidth).coerceAtLeast(1f),
        (this.size.height - strokeWidth).coerceAtLeast(1f),
      )
      val topLeft = Offset(inset, inset)

      drawArc(
        color = telemetry.trackBackground,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
      drawArc(
        color = ringColor,
        startAngle = -90f,
        sweepAngle = sweep.coerceIn(0f, 360f),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
    }

    Text(
      text = centerLabel,
      style = MonoMetricMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun SegmentedMemoryBar(
  usedBytes: Long,
  cachedBytes: Long,
  totalBytes: Long,
  modifier: Modifier = Modifier,
) {
  val telemetry = LocalTelemetryColors.current
  val safeTotal = totalBytes.coerceAtLeast(1L).toFloat()
  val safeUsedBytes = usedBytes.coerceAtLeast(0L)
  val safeCachedBytes = cachedBytes.coerceAtLeast(0L)
  val targetActive = ((safeUsedBytes - safeCachedBytes).coerceAtLeast(0L) / safeTotal).coerceIn(0f, 1f)
  val targetCached = (safeCachedBytes / safeTotal).coerceIn(0f, (1f - targetActive).coerceAtLeast(0f))

  val animatedActive by animateFloatAsState(
    targetValue = targetActive,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "ramActive",
  )
  val animatedCached by animateFloatAsState(
    targetValue = targetCached,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "ramCached",
  )
  val activeFraction = animatedActive.coerceIn(0f, 1f)
  val cachedFraction = animatedCached.coerceIn(0f, (1f - activeFraction).coerceAtLeast(0f))

  Column(modifier = modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(12.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(telemetry.trackBackground),
    ) {
      Row(modifier = Modifier.fillMaxSize()) {
        if (activeFraction > 0.005f) {
          Box(
            modifier = Modifier
              .weight(activeFraction)
              .height(12.dp)
              .background(telemetry.cobalt),
          )
        }
        if (cachedFraction > 0.005f) {
          Box(
            modifier = Modifier
              .weight(cachedFraction)
              .height(12.dp)
              .background(telemetry.emerald),
          )
        }
        val remaining = (1f - activeFraction - cachedFraction).coerceIn(0.001f, 1f)
        Spacer(modifier = Modifier.weight(remaining))
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      LegendDotLabel(
        color = telemetry.cobalt,
        label = "Active ${Formatters.formatBytes((safeUsedBytes - safeCachedBytes).coerceAtLeast(0L))}",
      )
      if (safeCachedBytes > 0L) {
        LegendDotLabel(color = telemetry.emerald, label = "Cached ${Formatters.formatBytes(safeCachedBytes)}")
      }
    }
  }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
