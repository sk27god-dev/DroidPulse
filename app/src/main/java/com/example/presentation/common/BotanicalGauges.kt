package com.example.presentation.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DisplayStatLarge
import com.example.ui.theme.DisplayStatMedium
import com.example.ui.theme.LocalTelemetryColors
import java.util.Locale

@Composable
fun MiniSparkline(
  points: List<Float>,
  lineColor: Color,
  modifier: Modifier = Modifier,
) {
  val sanitized = points.filter { it.isFinite() }.let { list ->
    when {
      list.size >= 2 -> list
      list.size == 1 -> listOf(list[0], list[0])
      else -> listOf(0.45f, 0.48f, 0.52f, 0.50f, 0.55f)
    }
  }

  Canvas(modifier = modifier) {
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val minVal = sanitized.minOrNull() ?: 0f
    val maxVal = sanitized.maxOrNull() ?: 1f
    val range = (maxVal - minVal).takeIf { it > 0.001f } ?: 1f

    val stepX = w / (sanitized.size - 1).coerceAtLeast(1)
    val padY = h * 0.14f
    val usableH = (h - padY * 2f).coerceAtLeast(1f)

    val coords = sanitized.mapIndexed { idx, value ->
      val normalized = ((value - minVal) / range).coerceIn(0f, 1f)
      Offset(
        x = idx * stepX,
        y = h - padY - normalized * usableH,
      )
    }

    val linePath = Path().apply {
      moveTo(coords.first().x, coords.first().y)
      for (i in 0 until coords.lastIndex) {
        val p0 = coords[i]
        val p1 = coords[i + 1]
        val midX = (p0.x + p1.x) / 2f
        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
      }
    }

    val fillPath = Path().apply {
      addPath(linePath)
      lineTo(coords.last().x, h)
      lineTo(coords.first().x, h)
      close()
    }

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        colors = listOf(
          lineColor.copy(alpha = 0.22f),
          lineColor.copy(alpha = 0.01f),
        ),
      ),
    )

    drawPath(
      path = linePath,
      color = lineColor,
      style = Stroke(
        width = 2.2.dp.toPx(),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )
  }
}

@Composable
fun ConcentricCoreRingsGauge(
  outerFraction: Float,
  middleFraction: Float,
  innerFraction: Float,
  centerValue: String,
  centerUnit: String,
  centerCaption: String,
  badgeLabel: String? = null,
  modifier: Modifier = Modifier,
  size: Dp = 216.dp,
) {
  val colors = LocalTelemetryColors.current
  val animOuter by animateFloatAsState(
    targetValue = if (outerFraction.isFinite()) outerFraction.coerceIn(0.05f, 1f) else 0.2f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "outerRing",
  )
  val animMiddle by animateFloatAsState(
    targetValue = if (middleFraction.isFinite()) middleFraction.coerceIn(0.05f, 1f) else 0.2f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "middleRing",
  )
  val animInner by animateFloatAsState(
    targetValue = if (innerFraction.isFinite()) innerFraction.coerceIn(0.05f, 1f) else 0.2f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "innerRing",
  )

  val ringColors = listOf(
    MaterialTheme.colorScheme.primary,
    colors.cobalt,
    colors.ochre,
  )
  val ringFractions = listOf(animOuter, animMiddle, animInner)

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeW = 11.dp.toPx()
      val gap = 6.dp.toPx()
      ringFractions.forEachIndexed { index, frac ->
        val inset = strokeW / 2f + index * (strokeW + gap)
        val diameter = (this.size.minDimension - inset * 2f).coerceAtLeast(1f)
        val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        drawArc(
          color = colors.trackBackground,
          startAngle = -90f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
        drawArc(
          color = ringColors[index],
          startAngle = -90f,
          sweepAngle = (frac * 320f).coerceIn(14f, 345f),
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      if (badgeLabel != null) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(colors.primaryFixed)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
          Text(
            text = badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onPrimaryFixed,
          )
        }
        Spacer(modifier = Modifier.height(3.dp))
      }
      Row(verticalAlignment = Alignment.Bottom) {
        Text(
          text = centerValue,
          style = DisplayStatMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (centerUnit.isNotEmpty()) {
          Spacer(modifier = Modifier.width(2.dp))
          Text(
            text = centerUnit,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp),
          )
        }
      }
      Text(
        text = centerCaption,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun RamAllocationDonut(
  systemFraction: Float,
  userFraction: Float,
  cachedFraction: Float,
  activeGbText: String,
  subtitleText: String,
  modifier: Modifier = Modifier,
  size: Dp = 208.dp,
) {
  val colors = LocalTelemetryColors.current
  val safeSys = if (systemFraction.isFinite()) systemFraction.coerceIn(0f, 1f) else 0.4f
  val safeUser = if (userFraction.isFinite()) userFraction.coerceIn(0f, (1f - safeSys).coerceAtLeast(0f)) else 0.3f
  val safeCached = if (cachedFraction.isFinite()) cachedFraction.coerceIn(0f, (1f - safeSys - safeUser).coerceAtLeast(0f)) else 0.15f

  val animSys by animateFloatAsState(targetValue = safeSys, animationSpec = spring(stiffness = Spring.StiffnessLow), label = "sysArc")
  val animUser by animateFloatAsState(targetValue = safeUser, animationSpec = spring(stiffness = Spring.StiffnessLow), label = "userArc")
  val animCached by animateFloatAsState(targetValue = safeCached, animationSpec = spring(stiffness = Spring.StiffnessLow), label = "cachedArc")

  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = colors.cobalt
  val tertiaryColor = colors.ochre

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeW = 18.dp.toPx()
      val inset = strokeW / 2f
      val diameter = (this.size.minDimension - strokeW).coerceAtLeast(1f)
      val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
      val arcSize = Size(diameter, diameter)

      drawArc(
        color = colors.trackBackground,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeW, cap = StrokeCap.Round),
      )

      var startAngle = -90f
      val totalUsed = (animSys + animUser + animCached).coerceIn(0.01f, 1f)
      val scale = if (totalUsed > 1f) 1f / totalUsed else 1f
      val segments = listOf(
        Triple(animSys * scale, primaryColor, 4f),
        Triple(animUser * scale, secondaryColor, 4f),
        Triple(animCached * scale, tertiaryColor, 4f),
      )
      segments.forEach { (frac, color, gapDeg) ->
        val sweep = (frac * 360f - gapDeg).coerceAtLeast(0f)
        if (sweep > 1f) {
          drawArc(
            color = color,
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
          )
        }
        startAngle += frac * 360f
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "IN ACTIVE USE",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(verticalAlignment = Alignment.Bottom) {
        val parts = activeGbText.split(" ")
        Text(
          text = parts.firstOrNull().orEmpty(),
          style = DisplayStatLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (parts.size > 1) {
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = parts[1],
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 5.dp),
          )
        }
      }
      Text(
        text = subtitleText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun SignalStrengthBars(
  activeBars: Int,
  modifier: Modifier = Modifier,
  activeColor: Color = MaterialTheme.colorScheme.primary,
) {
  val trackColor = LocalTelemetryColors.current.trackBackground
  val clamped = activeBars.coerceIn(0, 4)

  Row(
    modifier = modifier.height(32.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    val heights = listOf(0.38f, 0.56f, 0.76f, 1.0f)
    heights.forEachIndexed { index, frac ->
      val filled = index < clamped
      Box(
        modifier = Modifier
          .weight(1f)
          .height((30 * frac).dp)
          .clip(RoundedCornerShape(5.dp))
          .background(if (filled) activeColor else trackColor),
      )
    }
  }
}

@Composable
fun SegmentedHorizontalBar(
  segments: List<Pair<Float, Color>>,
  modifier: Modifier = Modifier,
  height: Dp = 10.dp,
) {
  val trackColor = LocalTelemetryColors.current.trackBackground
  val total = segments.sumOf { it.first.coerceAtLeast(0f).toDouble() }.toFloat().coerceAtLeast(0.01f)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .clip(CircleShape)
      .background(trackColor),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    segments.forEach { (value, color) ->
      val weight = (value / total).coerceIn(0f, 1f)
      if (weight > 0.01f) {
        Box(
          modifier = Modifier
            .weight(weight)
            .height(height)
            .clip(CircleShape)
            .background(color),
        )
      }
    }
  }
}

@Composable
fun GuardianShieldMascot(
  isClean: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 74.dp,
) {
  val colors = LocalTelemetryColors.current
  val primary = if (isClean) MaterialTheme.colorScheme.primary else colors.ochre
  val halo = if (isClean) colors.primaryFixed.copy(alpha = 0.45f) else colors.tertiaryFixed.copy(alpha = 0.55f)
  val fill = colors.cardSurface

  Canvas(modifier = modifier.size(size)) {
    val cx = this.size.width / 2f
    val cy = this.size.height / 2f
    val radius = this.size.minDimension / 2f

    drawCircle(color = halo, radius = radius, center = Offset(cx, cy))

    val shieldW = radius * 1.06f
    val shieldH = radius * 1.24f
    val top = cy - shieldH * 0.5f
    val shieldPath = Path().apply {
      moveTo(cx, top)
      cubicTo(cx + shieldW * 0.52f, top, cx + shieldW * 0.56f, top + shieldH * 0.14f, cx + shieldW * 0.56f, top + shieldH * 0.34f)
      cubicTo(cx + shieldW * 0.56f, top + shieldH * 0.72f, cx + shieldW * 0.25f, top + shieldH * 0.90f, cx, top + shieldH)
      cubicTo(cx - shieldW * 0.25f, top + shieldH * 0.90f, cx - shieldW * 0.56f, top + shieldH * 0.72f, cx - shieldW * 0.56f, top + shieldH * 0.34f)
      cubicTo(cx - shieldW * 0.56f, top + shieldH * 0.14f, cx - shieldW * 0.52f, top, cx, top)
      close()
    }

    drawPath(path = shieldPath, color = fill)
    drawPath(
      path = shieldPath,
      color = primary,
      style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Friendly guardian eyes
    val eyeY = cy - radius * 0.08f
    val eyeOffset = radius * 0.18f
    drawCircle(color = primary, radius = 2.6.dp.toPx(), center = Offset(cx - eyeOffset, eyeY))
    drawCircle(color = primary, radius = 2.6.dp.toPx(), center = Offset(cx + eyeOffset, eyeY))

    // Calm smile arc (or neutral alert line if warnings exist)
    val smilePath = Path().apply {
      if (isClean) {
        moveTo(cx - eyeOffset * 0.85f, cy + radius * 0.10f)
        quadraticTo(cx, cy + radius * 0.26f, cx + eyeOffset * 0.85f, cy + radius * 0.10f)
      } else {
        moveTo(cx - eyeOffset * 0.7f, cy + radius * 0.15f)
        lineTo(cx + eyeOffset * 0.7f, cy + radius * 0.15f)
      }
    }
    drawPath(
      path = smilePath,
      color = primary,
      style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

@Composable
fun ProgressMetricBar(
  fraction: Float,
  fillColor: Color,
  modifier: Modifier = Modifier,
  height: Dp = 7.dp,
) {
  val safe = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .clip(CircleShape)
      .background(LocalTelemetryColors.current.trackBackground),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth(safe.coerceAtLeast(0.03f))
        .height(height)
        .clip(CircleShape)
        .background(fillColor),
    )
  }
}

fun formatMhzLabel(ghz: Float): String = String.format(Locale.US, "%.2f", ghz)
