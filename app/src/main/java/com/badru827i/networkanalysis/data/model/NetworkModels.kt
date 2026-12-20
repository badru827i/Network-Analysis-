package com.badru827i.networkanalysis.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class TransportType(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Cellular"),
    ETHERNET("Ethernet"),
    VPN("VPN"),
    OTHER("Network"),
    NONE("Offline")
}

data class NetworkSnapshot(
    val connected: Boolean = false,
    val internetValidated: Boolean = false,
    val metered: Boolean = false,
    val vpnActive: Boolean = false,
    val transport: TransportType = TransportType.NONE,
    val networkName: String = "Unavailable",
    val localIps: List<String> = emptyList(),
    val gateway: String? = null,
    val dnsServers: List<String> = emptyList(),
    val interfaceName: String? = null,
    val mtu: Int? = null,
    val linkDownKbps: Int = 0,
    val linkUpKbps: Int = 0,
    val signalDbm: Int? = null,
    val frequencyMhz: Int? = null,
    val privateDnsActive: Boolean = false,
    val privateDnsServer: String? = null,
    val lastUpdatedEpochMs: Long = System.currentTimeMillis()
)

data class PingResult(
    val host: String,
    val port: Int = 443,
    val samplesMs: List<Double> = emptyList(),
    val sentCount: Int = 0,
    val receivedCount: Int = 0,
    val minMs: Double? = null,
    val avgMs: Double? = null,
    val maxMs: Double? = null,
    val jitterMs: Double? = null,
    val packetLossPercent: Double = 100.0,
    val errorMessage: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class DnsResult(
    val host: String,
    val ipv4Addresses: List<String> = emptyList(),
    val ipv6Addresses: List<String> = emptyList(),
    val durationMs: Long = 0L,
    val errorMessage: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class HttpProbeResult(
    val url: String,
    val statusCode: Int? = null,
    val statusMessage: String? = null,
    val protocol: String? = null,
    val latencyMs: Long = 0L,
    val contentLengthBytes: Long? = null,
    val contentType: String? = null,
    val serverHeader: String? = null,
    val tlsVersion: String? = null,
    val cipherSuite: String? = null,
    val certSubject: String? = null,
    val certIssuer: String? = null,
    val certExpiryEpochMs: Long? = null,
    val errorType: String? = null,
    val errorMessage: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class SpeedTestResult(
    val endpoint: String,
    val bytesDownloaded: Long = 0L,
    val durationMs: Long = 0L,
    val mbps: Double = 0.0,
    val errorMessage: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class CheckSeverity { OK, INFO, WARNING, CRITICAL }

data class SecurityCheckItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val passed: Boolean,
    val severity: CheckSeverity
)

data class DiagnosticHistoryEntry(
    val id: String,
    val type: String,
    val target: String,
    val summary: String,
    val success: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AuthUser(
    val displayName: String,
    val email: String?,
    val photoUrl: String?,
    val isGuest: Boolean,
    val signedInAtMs: Long = System.currentTimeMillis()
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultPingHost: String = "1.1.1.1",
    val defaultHttpsUrl: String = "https://www.google.com/generate_204",
    val timeoutSeconds: Int = 8,
    val saveHistory: Boolean = true
)

data class ComputedPingStats(
    val minMs: Double?,
    val avgMs: Double?,
    val maxMs: Double?,
    val jitterMs: Double?,
    val packetLossPercent: Double
)

fun computePingStats(samples: List<Double>, sentCount: Int): ComputedPingStats {
    if (sentCount <= 0) {
        return ComputedPingStats(null, null, null, null, 0.0)
    }
    if (samples.isEmpty()) {
        return ComputedPingStats(null, null, null, null, 100.0)
    }
    val min = samples.minOrNull()
    val max = samples.maxOrNull()
    val avg = samples.average()
    val jitter = if (samples.size > 1) {
        samples.zipWithNext { a, b -> abs(b - a) }.average()
    } else {
        0.0
    }
    val loss = ((sentCount - samples.size).coerceAtLeast(0).toDouble() / sentCount.toDouble()) * 100.0
    return ComputedPingStats(
        minMs = min,
        avgMs = avg,
        maxMs = max,
        jitterMs = jitter,
        packetLossPercent = loss
    )
}

fun computeHealthScore(snapshot: NetworkSnapshot, lastPing: PingResult?): Int {
    if (!snapshot.connected) return 0
    var score = 40
    if (snapshot.internetValidated) score += 25
    if (snapshot.dnsServers.isNotEmpty()) score += 10
    if (snapshot.privateDnsActive || snapshot.vpnActive) score += 5

    if (lastPing != null && lastPing.errorMessage == null && lastPing.avgMs != null) {
        val avg = lastPing.avgMs
        score += when {
            avg < 40.0 -> 20
            avg < 90.0 -> 15
            avg < 160.0 -> 10
            avg < 300.0 -> 5
            else -> 0
        }
        val lossPenalty = (lastPing.packetLossPercent * 0.4).roundToInt()
        score -= lossPenalty
    } else {
        score += 10
    }
    return score.coerceIn(0, 100)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIdx = 0
    while (value >= 1024.0 && unitIdx < units.lastIndex) {
        value /= 1024.0
        unitIdx++
    }
    return if (unitIdx == 0) {
        "${bytes} B"
    } else {
        String.format(Locale.US, "%.2f %s", value, units[unitIdx])
    }
}

fun formatKbps(kbps: Int): String {
    if (kbps <= 0) return "--"
    return if (kbps >= 1000) {
        String.format(Locale.US, "%.1f Mbps", kbps / 1000.0)
    } else {
        "$kbps Kbps"
    }
}

fun formatMbps(mbps: Double): String {
    if (mbps <= 0.0) return "0.0 Mbps"
    return String.format(Locale.US, "%.2f Mbps", mbps)
}
