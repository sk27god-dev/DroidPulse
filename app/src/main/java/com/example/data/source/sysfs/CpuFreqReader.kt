package com.example.data.source.sysfs

import com.example.domain.model.CoreFreq
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CpuFreqReader @Inject constructor() {

  fun readCoreFrequencies(): List<CoreFreq>? {
    return try {
      val cpuRoot = File("/sys/devices/system/cpu")
      if (!cpuRoot.exists() || !cpuRoot.isDirectory) return null
      val cpuDirs = cpuRoot.listFiles { file ->
        file.isDirectory && CPU_DIR_REGEX.matches(file.name)
      } ?: return null

      val results = cpuDirs.mapNotNull { dir ->
        val index = dir.name.removePrefix("cpu").toIntOrNull() ?: return@mapNotNull null
        val freqFile = File(dir, "cpufreq/scaling_cur_freq")
        if (!freqFile.exists() || !freqFile.canRead()) return@mapNotNull null
        val khz = freqFile.readText().trim().toLongOrNull() ?: return@mapNotNull null
        CoreFreq(coreIndex = index, currentKhz = khz)
      }.sortedBy { it.coreIndex }

      results.ifEmpty { null }
    } catch (_: Throwable) {
      null
    }
  }

  private companion object {
    val CPU_DIR_REGEX = Regex("^cpu\\d+$")
  }
}
