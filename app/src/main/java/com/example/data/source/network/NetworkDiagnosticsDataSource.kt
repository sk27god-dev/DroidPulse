package com.example.data.source.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.example.domain.model.DataCategoryUsage
import com.example.domain.model.NetworkDiagnostics
import com.example.domain.model.NetworkTransportType
import com.example.domain.model.SpeedTestResult
import com.example.domain.model.SpeedTestState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

@Singleton
class NetworkDiagnosticsDataSource @Inject constructor(
  @ApplicationContext private val context: Context,
) {

  private var prevSample: Triple<Long, Long, Long>? = null

  fun readDiagnostics(): NetworkDiagnostics {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val activeNetwork = cm?.activeNetwork
    val caps = activeNetwork?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
    val linkProps = activeNetwork?.let { runCatching { cm.getLinkProperties(it) }.getOrNull() }

    val isConnected = caps != null &&
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)

    val transportType = when {
      caps == null -> NetworkTransportType.OFFLINE
      caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransportType.WIFI
      caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransportType.CELLULAR
      caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransportType.ETHERNET
      caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkTransportType.VPN
      else -> if (isConnected) NetworkTransportType.WIFI else NetworkTransportType.OFFLINE
    }

    val wifiInfo = extractWifiInfo(caps)
    val freqMhz = wifiInfo?.frequency?.takeIf { it > 0 }
    val linkSpeedMbps = wifiInfo?.linkSpeed?.takeIf { it > 0 }
      ?: caps?.linkDownstreamBandwidthKbps?.takeIf { it > 0 }?.div(1000)

    val bandLabel = when {
      transportType == NetworkTransportType.WIFI && freqMhz != null -> when {
        freqMhz >= 5925 -> "6GHz Wi-Fi"
        freqMhz >= 4900 -> "5GHz Wi-Fi"
        else -> "2.4GHz Wi-Fi"
      }
      transportType == NetworkTransportType.WIFI -> "Wi-Fi"
      transportType == NetworkTransportType.CELLULAR -> "Mobile Data"
      transportType == NetworkTransportType.ETHERNET -> "Ethernet"
      transportType == NetworkTransportType.VPN -> "VPN Tunnel"
      else -> "Offline"
    }

    val signalPercent = computeSignalPercent(transportType, caps, wifiInfo)
    val signalBars = when {
      !isConnected -> 0
      signalPercent >= 80 -> 4
      signalPercent >= 55 -> 3
      signalPercent >= 30 -> 2
      else -> 1
    }

    val rawSsid = wifiInfo?.ssid?.trim('"')
      ?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
    val ssidOrCarrier = when (transportType) {
      NetworkTransportType.WIFI -> rawSsid ?: "Active Wi-Fi Network"
      NetworkTransportType.CELLULAR -> "Cellular Carrier Network"
      NetworkTransportType.ETHERNET -> "Wired Ethernet Interface"
      NetworkTransportType.VPN -> "Encrypted VPN Interface"
      NetworkTransportType.OFFLINE -> "No Active Network"
    }

    val ipAddress = linkProps?.linkAddresses
      ?.map { it.address }
      ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
      ?.hostAddress
      ?: linkProps?.linkAddresses?.firstOrNull()?.address?.hostAddress
      ?: "--"

    val gatewayAddress = linkProps?.routes
      ?.firstOrNull { it.isDefaultRoute && it.gateway != null }
      ?.gateway
      ?.hostAddress
      ?: "--"

    val isMetered = cm?.isActiveNetworkMetered ?: false
    val securityLabel = resolveSecurityLabel(transportType, wifiInfo, caps)

    val now = System.currentTimeMillis()
    val rxTotal = TrafficStats.getTotalRxBytes().let { if (it < 0) 0L else it }
    val txTotal = TrafficStats.getTotalTxBytes().let { if (it < 0) 0L else it }
    val mobileRx = TrafficStats.getMobileRxBytes().let { if (it < 0) 0L else it }
    val mobileTx = TrafficStats.getMobileTxBytes().let { if (it < 0) 0L else it }
    val mobileTotal = (mobileRx + mobileTx).coerceAtLeast(0L)
    val grandTotal = (rxTotal + txTotal).coerceAtLeast(0L)
    val wifiTotal = (grandTotal - mobileTotal).coerceAtLeast(0L)

    val (rxKbps, txKbps) = computeSpeed(now, rxTotal, txTotal)

    val breakdown = buildTrafficBreakdown(
      rxTotal = rxTotal,
      txTotal = txTotal,
      wifiTotal = wifiTotal,
      mobileTotal = mobileTotal,
    )

    return NetworkDiagnostics(
      isConnected = isConnected,
      transportType = transportType,
      transportLabel = transportType.label,
      bandLabel = bandLabel,
      signalStrengthPercent = signalPercent,
      signalBars = signalBars,
      ssidOrCarrier = ssidOrCarrier,
      ipAddress = ipAddress,
      gatewayAddress = gatewayAddress,
      linkSpeedMbps = linkSpeedMbps,
      frequencyMhz = freqMhz,
      securityLabel = securityLabel,
      isMetered = isMetered,
      totalBytesTransferred = grandTotal,
      rxBytes = rxTotal,
      txBytes = txTotal,
      rxKbps = rxKbps,
      txKbps = txKbps,
      categoryBreakdown = breakdown,
    )
  }

  fun runSpeedTestFlow(): Flow<SpeedTestState> = flow {
    emit(SpeedTestState.Running(stage = "Measuring HTTPS latency…", progress = 0.25f))
    val latencyResult = measureLatencyMs()
    if (latencyResult == null) {
      emit(SpeedTestState.Failed("Unable to reach probe server. Check internet connectivity."))
      return@flow
    }

    emit(SpeedTestState.Running(stage = "Testing download throughput…", progress = 0.65f))
    val (mbps, serverLabel) = measureDownloadMbps()
    if (mbps == null) {
      emit(
        SpeedTestState.Completed(
          SpeedTestResult(
            latencyMs = latencyResult,
            downloadMbps = 0.0,
            serverLabel = "Latency probe only (download blocked)",
            completedAtMillis = System.currentTimeMillis(),
          ),
        ),
      )
      return@flow
    }

    emit(
      SpeedTestState.Completed(
        SpeedTestResult(
          latencyMs = latencyResult,
          downloadMbps = mbps,
          serverLabel = serverLabel,
          completedAtMillis = System.currentTimeMillis(),
        ),
      ),
    )
  }.flowOn(Dispatchers.IO)

  private fun measureLatencyMs(): Int? {
    val urls = listOf(
      "https://connectivitycheck.gstatic.com/generate_204",
      "https://www.google.com/generate_204",
    )
    for (target in urls) {
      var conn: HttpURLConnection? = null
      try {
        val start = System.nanoTime()
        conn = (URL(target).openConnection() as HttpURLConnection).apply {
          requestMethod = "HEAD"
          connectTimeout = 4000
          readTimeout = 4000
          useCaches = false
        }
        val code = conn.responseCode
        val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
        if (code in 200..399) return elapsedMs
      } catch (_: Throwable) {
        // Try fallback probe
      } finally {
        runCatching { conn?.disconnect() }
      }
    }
    return null
  }

  private fun measureDownloadMbps(): Pair<Double?, String> {
    val probes = listOf(
      "https://speed.cloudflare.com/__down?bytes=250000" to "Cloudflare Edge (250 KB)",
      "https://www.google.com/images/branding/googlelogo/2x/googlelogo_color_272x92dp.png" to "Google CDN Probe",
    )
    for ((urlStr, label) in probes) {
      var conn: HttpURLConnection? = null
      try {
        val start = System.nanoTime()
        conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 5000
          readTimeout = 6000
          useCaches = false
        }
        val code = conn.responseCode
        if (code !in 200..299) continue
        var totalBytes = 0L
        val buffer = ByteArray(8192)
        conn.inputStream.use { stream ->
          while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            totalBytes += read
          }
        }
        val elapsedSec = ((System.nanoTime() - start) / 1_000_000_000.0).coerceAtLeast(0.01)
        if (totalBytes > 0L) {
          val mbps = (totalBytes * 8.0) / (elapsedSec * 1_000_000.0)
          return mbps to label
        }
      } catch (_: Throwable) {
        // Try next probe
      } finally {
        runCatching { conn?.disconnect() }
      }
    }
    return null to ""
  }

  private fun extractWifiInfo(caps: NetworkCapabilities?): WifiInfo? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val info = caps?.transportInfo as? WifiInfo
      if (info != null) return info
    }
    return runCatching {
      val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
      @Suppress("DEPRECATION")
      wm?.connectionInfo
    }.getOrNull()
  }

  private fun computeSignalPercent(
    transport: NetworkTransportType,
    caps: NetworkCapabilities?,
    wifiInfo: WifiInfo?,
  ): Int {
    if (transport == NetworkTransportType.OFFLINE) return 0
    val rssi = wifiInfo?.rssi?.takeIf { it in -120..-1 }
      ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        caps?.signalStrength?.takeIf { it != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED && it in -120..-1 }
      } else {
        null
      }
    if (rssi != null) {
      return (((rssi + 100f) / 50f) * 100f).toInt().coerceIn(5, 100)
    }
    return if (transport == NetworkTransportType.ETHERNET) 100 else 78
  }

  private fun resolveSecurityLabel(
    transport: NetworkTransportType,
    wifiInfo: WifiInfo?,
    caps: NetworkCapabilities?,
  ): String {
    if (transport == NetworkTransportType.OFFLINE) return "Disconnected"
    if (transport == NetworkTransportType.VPN) return "VPN Encrypted Tunnel"
    if (transport == NetworkTransportType.WIFI && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val type = runCatching { wifiInfo?.currentSecurityType }.getOrNull()
      return when (type) {
        WifiInfo.SECURITY_TYPE_SAE -> "WPA3-Personal · Encrypted"
        WifiInfo.SECURITY_TYPE_PSK -> "WPA2-Personal · Encrypted"
        WifiInfo.SECURITY_TYPE_EAP, WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE -> "WPA Enterprise · Encrypted"
        WifiInfo.SECURITY_TYPE_OWE -> "Enhanced Open (OWE)"
        WifiInfo.SECURITY_TYPE_OPEN -> "Open Wi-Fi (Unencrypted)"
        else -> "Protected Wi-Fi Link"
      }
    }
    val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    return if (validated) "Validated Internet Link" else "Local Link Connected"
  }

  private fun computeSpeed(nowMillis: Long, rxBytes: Long, txBytes: Long): Pair<Double, Double> {
    val prev = prevSample
    prevSample = Triple(nowMillis, rxBytes, txBytes)
    if (prev == null) return 0.0 to 0.0
    val elapsedSec = ((nowMillis - prev.first).coerceAtLeast(1L)) / 1000.0
    val rxKbps = ((rxBytes - prev.second).coerceAtLeast(0L) / 1024.0) / elapsedSec
    val txKbps = ((txBytes - prev.third).coerceAtLeast(0L) / 1024.0) / elapsedSec
    return rxKbps to txKbps
  }

  private fun buildTrafficBreakdown(
    rxTotal: Long,
    txTotal: Long,
    wifiTotal: Long,
    mobileTotal: Long,
  ): List<DataCategoryUsage> {
    val grand = (rxTotal + txTotal).coerceAtLeast(1L)
    val rxPct = ((rxTotal.toDouble() / grand) * 100.0).toInt().coerceIn(0, 100)
    val txPct = (100 - rxPct).coerceIn(0, 100)
    val wifiPct = ((wifiTotal.toDouble() / grand) * 100.0).toInt().coerceIn(0, 100)
    val mobilePct = (100 - wifiPct).coerceIn(0, 100)

    return listOf(
      DataCategoryUsage(
        name = "Wi-Fi Interface",
        subtitle = "Unmetered / local wireless traffic",
        bytes = wifiTotal,
        sharePercent = wifiPct,
        accentIndex = 0,
      ),
      DataCategoryUsage(
        name = "Downloaded (Rx)",
        subtitle = "Inbound packets since boot",
        bytes = rxTotal,
        sharePercent = rxPct,
        accentIndex = 1,
      ),
      DataCategoryUsage(
        name = "Mobile & Uploaded (Tx)",
        subtitle = "Cellular (${mobilePct}%) & outbound traffic",
        bytes = if (mobileTotal > 0L) mobileTotal else txTotal,
        sharePercent = if (mobileTotal > 0L) mobilePct else txPct,
        accentIndex = 2,
      ),
    )
  }
}
