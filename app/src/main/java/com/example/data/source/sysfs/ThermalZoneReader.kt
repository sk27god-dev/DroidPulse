package com.example.data.source.sysfs

import com.example.domain.model.ThermalZone
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThermalZoneReader @Inject constructor() {

  fun readThermalZones(): List<ThermalZone>? {
    return try {
      val thermalRoot = File("/sys/class/thermal")
      if (!thermalRoot.exists() || !thermalRoot.isDirectory) return null
      val zoneDirs = thermalRoot.listFiles { file ->
        file.isDirectory && file.name.startsWith("thermal_zone")
      } ?: return null

      val zones = zoneDirs.mapNotNull { dir ->
        val tempFile = File(dir, "temp")
        if (!tempFile.exists() || !tempFile.canRead()) return@mapNotNull null
        val rawTemp = tempFile.readText().trim().toFloatOrNull() ?: return@mapNotNull null
        val celsius = if (rawTemp > 200f) rawTemp / 1000f else rawTemp
        if (celsius < -30f || celsius > 150f) return@mapNotNull null
        val typeFile = File(dir, "type")
        val type = if (typeFile.exists() && typeFile.canRead()) {
          typeFile.readText().trim().ifEmpty { dir.name }
        } else {
          dir.name
        }
        ThermalZone(
          zoneName = dir.name,
          type = type,
          tempCelsius = celsius,
        )
      }.sortedBy { it.zoneName }

      zones.ifEmpty { null }
    } catch (_: Throwable) {
      null
    }
  }
}
