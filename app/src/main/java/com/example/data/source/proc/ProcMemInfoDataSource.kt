package com.example.data.source.proc

import com.example.domain.model.MemoryBreakdown
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProcMemInfoDataSource @Inject constructor() {

  fun readMemoryBreakdown(): MemoryBreakdown? {
    return try {
      val memFile = File("/proc/meminfo")
      if (!memFile.exists() || !memFile.canRead()) return null
      val lines = memFile.readLines()
      parseMemInfoLines(lines)
    } catch (_: Throwable) {
      null
    }
  }

  internal fun parseMemInfoLines(lines: List<String>): MemoryBreakdown? {
    val map = HashMap<String, Long>(16)
    for (line in lines) {
      val colonIndex = line.indexOf(':')
      if (colonIndex <= 0) continue
      val key = line.substring(0, colonIndex).trim()
      val valuePart = line.substring(colonIndex + 1).trim().split(Regex("\\s+")).firstOrNull()
      val kb = valuePart?.toLongOrNull() ?: continue
      map[key] = kb * 1024L
    }

    val memTotal = map["MemTotal"] ?: return null
    val memFree = map["MemFree"] ?: 0L
    val buffers = map["Buffers"] ?: 0L
    val cached = map["Cached"] ?: 0L
    val memAvailable = map["MemAvailable"] ?: (memFree + buffers + cached).coerceAtMost(memTotal)
    val swapTotal = map["SwapTotal"] ?: 0L
    val swapFree = map["SwapFree"] ?: 0L

    return MemoryBreakdown(
      totalBytes = memTotal,
      availableBytes = memAvailable,
      cachedBytes = cached + buffers,
      swapTotalBytes = swapTotal,
      swapFreeBytes = swapFree,
      sourceLabel = "/proc/meminfo",
    )
  }
}
