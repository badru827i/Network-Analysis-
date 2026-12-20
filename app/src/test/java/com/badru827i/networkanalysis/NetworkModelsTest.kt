package com.badru827i.networkanalysis

import com.badru827i.networkanalysis.data.model.NetworkSnapshot
import com.badru827i.networkanalysis.data.model.PingResult
import com.badru827i.networkanalysis.data.model.TransportType
import com.badru827i.networkanalysis.data.model.computeHealthScore
import com.badru827i.networkanalysis.data.model.computePingStats
import com.badru827i.networkanalysis.data.model.formatBytes
import com.badru827i.networkanalysis.data.model.formatKbps
import com.badru827i.networkanalysis.data.model.formatMbps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkModelsTest {

    @Test
    fun computePingStats_emptySamples_returnsFullLoss() {
        val stats = computePingStats(emptyList(), sentCount = 5)
        assertNull(stats.minMs)
        assertNull(stats.avgMs)
        assertNull(stats.maxMs)
        assertEquals(100.0, stats.packetLossPercent, 0.001)
    }

    @Test
    fun computePingStats_validSamples_calculatesJitterAndLoss() {
        val stats = computePingStats(listOf(20.0, 30.0, 25.0), sentCount = 4)
        assertEquals(20.0, stats.minMs ?: 0.0, 0.001)
        assertEquals(25.0, stats.avgMs ?: 0.0, 0.001)
        assertEquals(30.0, stats.maxMs ?: 0.0, 0.001)
        assertEquals(7.5, stats.jitterMs ?: 0.0, 0.001)
        assertEquals(25.0, stats.packetLossPercent, 0.001)
    }

    @Test
    fun computeHealthScore_offlineReturnsZero() {
        val offline = NetworkSnapshot(connected = false, transport = TransportType.NONE)
        assertEquals(0, computeHealthScore(offline, null))
    }

    @Test
    fun computeHealthScore_validatedFastLinkScoresHigh() {
        val snap = NetworkSnapshot(
            connected = true,
            internetValidated = true,
            transport = TransportType.WIFI,
            dnsServers = listOf("1.1.1.1"),
            privateDnsActive = true
        )
        val ping = PingResult(
            host = "1.1.1.1",
            samplesMs = listOf(18.0, 20.0, 22.0),
            sentCount = 3,
            receivedCount = 3,
            avgMs = 20.0,
            packetLossPercent = 0.0
        )
        assertEquals(100, computeHealthScore(snap, ping))
    }

    @Test
    fun formatHelpers_returnExpectedStrings() {
        assertEquals("0 B", formatBytes(0L))
        assertEquals("2.00 KB", formatBytes(2048L))
        assertEquals("--", formatKbps(0))
        assertEquals("12.5 Mbps", formatKbps(12500))
        assertTrue(formatMbps(42.345).startsWith("42.35"))
    }
}
