package com.example.data.source.proc

import com.example.domain.model.CpuRawTimes
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProcStatDataSource @Inject constructor() {

  fun readRawCpuTimes(): CpuRawTimes? {
    return try {
      val procFile = File("/proc/stat")
      if (!procFile.exists() || !procFile.canRead()) return null
      val firstLine = procFile.bufferedReader().use { it.readLine() } ?: return null
      parseCpuLine(firstLine)
    } catch (_: Throwable) {
      null
    }
  }

  internal fun parseCpuLine(line: String): CpuRawTimes? {
    val trimmed = line.trim()
    if (!trimmed.startsWith("cpu")) return null
    val tokens = trimmed.split(Regex("\\s+")).drop(1)
    if (tokens.size < 4) return null
    val values = tokens.mapNotNull { it.toLongOrNull() }
    if (values.size < 4) return null
    val idle = values[3] + (values.getOrNull(4) ?: 0L) // idle + iowait
    val total = values.sum()
    return CpuRawTimes(cpuIdle = idle, cpuTotal = total)
  }
}
