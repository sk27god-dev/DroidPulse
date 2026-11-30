package com.example

import com.example.data.source.proc.ProcMemInfoDataSource
import com.example.data.source.proc.ProcStatDataSource
import com.example.domain.model.FlaggedApp
import com.example.domain.model.ThreatSeverity
import com.example.domain.usecase.AuditPermissionsUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TelemetryParsersTest {

  @Test
  fun procStatParser_parsesValidCpuLine() {
    val ds = ProcStatDataSource()
    val raw = ds.parseCpuLine("cpu  100 20 30 400 50 10 5 0 0 0")
    assertNotNull(raw)
    assertEquals(450L, raw!!.cpuIdle)
    assertEquals(615L, raw.cpuTotal)
  }

  @Test
  fun procStatParser_returnsNullOnMalformedLine() {
    val ds = ProcStatDataSource()
    assertNull(ds.parseCpuLine("invalid header"))
  }

  @Test
  fun procMemInfoParser_parsesMemoryAndSwap() {
    val ds = ProcMemInfoDataSource()
    val breakdown = ds.parseMemInfoLines(
      listOf(
        "MemTotal:        8000000 kB",
        "MemFree:         1000000 kB",
        "MemAvailable:    3500000 kB",
        "Buffers:          200000 kB",
        "Cached:          1800000 kB",
        "SwapTotal:       2000000 kB",
        "SwapFree:        1500000 kB",
      ),
    )
    assertNotNull(breakdown)
    assertEquals(8000000L * 1024L, breakdown!!.totalBytes)
    assertEquals(3500000L * 1024L, breakdown.availableBytes)
    assertEquals(2000000L * 1024L, breakdown.cachedBytes)
    assertEquals(500000L * 1024L, breakdown.swapUsedBytes)
  }

  @Test
  fun auditPermissionsUseCase_groupsAppsByRiskCluster() {
    val useCase = AuditPermissionsUseCase()
    val apps = listOf(
      FlaggedApp(
        packageName = "com.test.sms",
        appName = "SMS Probe",
        versionName = "1.0",
        certSha256 = "abc",
        installerPackage = null,
        isSideloaded = true,
        dangerousPermissions = listOf("android.permission.READ_SMS", "android.permission.CAMERA"),
        riskScore = 60,
        severity = ThreatSeverity.WARNING,
        reason = "Test",
      ),
    )
    val groups = useCase(apps)
    assertEquals(2, groups.size)
    assertEquals("SMS & Telephony", groups.first().groupName)
  }
}
