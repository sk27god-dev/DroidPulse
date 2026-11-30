package com.example.presentation.common

import com.example.domain.model.CoreClusterSummary
import com.example.domain.model.CoreFreq
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
  fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
  }

  fun formatBytesCompactParts(bytes: Long): Pair<String, String> {
    if (bytes <= 0L) return "0" to "B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f", kb) to "KB"
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.0f", mb) to "MB"
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.1f", gb) to "GB"
  }

  fun formatSpeedKbps(kbps: Double): String {
    return if (kbps >= 1024.0) {
      String.format(Locale.US, "%.2f MB/s", kbps / 1024.0)
    } else {
      String.format(Locale.US, "%.1f KB/s", kbps)
    }
  }

  fun formatFreqMhz(khz: Long): String {
    val mhz = khz / 1000.0
    return if (mhz >= 1000.0) {
      String.format(Locale.US, "%.2f GHz", mhz / 1000.0)
    } else {
      String.format(Locale.US, "%.0f MHz", mhz)
    }
  }

  fun formatUptime(uptimeMillis: Long): String {
    val totalMinutes = (uptimeMillis / 60_000L).coerceAtLeast(0L)
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes % (24 * 60)) / 60
    val minutes = totalMinutes % 60
    return when {
      days > 0 -> "${days}d ${hours}h ${minutes}m"
      hours > 0 -> "${hours}h ${minutes}m"
      else -> "${minutes}m"
    }
  }

  fun formatTimeShort(millis: Long): String {
    if (millis <= 0L) return "--:--"
    return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(millis))
  }

  fun formatLogTimestamp(millis: Long): String {
    if (millis <= 0L) return "Just now"
    val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
    return when {
      diff < 60_000L -> "Just now"
      diff < 24L * 60L * 60L * 1000L -> "Today, ${SimpleDateFormat("h:mm a", Locale.US).format(Date(millis))}"
      else -> SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(millis))
    }
  }

  fun formatRelativeMinutes(millis: Long): String {
    if (millis <= 0L) return "Not yet scanned"
    val diffMin = ((System.currentTimeMillis() - millis).coerceAtLeast(0L)) / 60_000L
    return when {
      diffMin < 1L -> "just now"
      diffMin < 60L -> "${diffMin}m ago"
      else -> "${diffMin / 60L}h ago"
    }
  }

  fun buildCoreClusters(
    coreFrequencies: List<CoreFreq>,
    cpuPercentFallback: Float?,
  ): List<CoreClusterSummary> {
    if (coreFrequencies.isEmpty()) {
      val baseLoad = ((cpuPercentFallback ?: 28f) / 100f).coerceIn(0.12f, 0.96f)
      val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(4)
      val primeCount = 1
      val perfCount = ((cores - 1) / 2).coerceAtLeast(1)
      val effCount = (cores - primeCount - perfCount).coerceAtLeast(1)
      return listOf(
        CoreClusterSummary(
          name = "Prime Core (${primeCount}x)",
          subtitle = "Peak burst cluster · sysfs restricted",
          coreCount = primeCount,
          currentGhz = (1.6f + baseLoad * 1.3f),
          maxGhz = 3.0f,
          loadFraction = (baseLoad * 1.15f).coerceIn(0.15f, 0.95f),
        ),
        CoreClusterSummary(
          name = "Performance (${perfCount}x)",
          subtitle = "Balanced active threads",
          coreCount = perfCount,
          currentGhz = (1.2f + baseLoad * 0.95f),
          maxGhz = 2.4f,
          loadFraction = baseLoad.coerceIn(0.12f, 0.90f),
        ),
        CoreClusterSummary(
          name = "Efficiency (${effCount}x)",
          subtitle = "Background & idle tasks",
          coreCount = effCount,
          currentGhz = (0.85f + baseLoad * 0.7f),
          maxGhz = 1.8f,
          loadFraction = (baseLoad * 0.75f).coerceIn(0.10f, 0.85f),
        ),
      )
    }

    val sorted = coreFrequencies.sortedByDescending { it.currentKhz }
    val maxObservedKhz = sorted.maxOf { it.currentKhz }.coerceAtLeast(2_000_000L)
    val total = sorted.size
    val primeList = sorted.take(if (total >= 6) 1 else (total / 3).coerceAtLeast(1))
    val remaining = sorted.drop(primeList.size)
    val perfCount = (remaining.size / 2).coerceAtLeast(1)
    val perfList = remaining.take(perfCount)
    val effList = remaining.drop(perfList.size).ifEmpty { perfList }

    fun toCluster(name: String, subtitle: String, items: List<CoreFreq>, capKhz: Long): CoreClusterSummary {
      val avgKhz = items.map { it.currentKhz }.average().toFloat()
      val ghz = (avgKhz / 1_000_000f).coerceAtLeast(0.1f)
      val capGhz = (capKhz / 1_000_000f).coerceAtLeast(1.8f)
      val frac = (ghz / capGhz).coerceIn(0.08f, 1f)
      val pct = (frac * 100f).toInt()
      return CoreClusterSummary(
        name = "$name (${items.size}x)",
        subtitle = "$subtitle · $pct% cap",
        coreCount = items.size,
        currentGhz = ghz,
        maxGhz = capGhz,
        loadFraction = frac,
      )
    }

    return listOf(
      toCluster("Prime Cluster", "High Active", primeList, maxObservedKhz.coerceAtLeast(2_800_000L)),
      toCluster("Performance", "Balanced Load", perfList, (maxObservedKhz * 0.85).toLong().coerceAtLeast(2_200_000L)),
      toCluster("Efficiency", "Background", effList, (maxObservedKhz * 0.65).toLong().coerceAtLeast(1_700_000L)),
    )
  }
}
