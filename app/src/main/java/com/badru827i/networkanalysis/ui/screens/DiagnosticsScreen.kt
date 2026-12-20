package com.badru827i.networkanalysis.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.badru827i.networkanalysis.data.model.formatBytes
import com.badru827i.networkanalysis.data.model.formatMbps
import com.badru827i.networkanalysis.ui.components.EmptyStateCard
import com.badru827i.networkanalysis.ui.components.ErrorBanner
import com.badru827i.networkanalysis.ui.components.GlassCard
import com.badru827i.networkanalysis.ui.components.GradientPrimaryButton
import com.badru827i.networkanalysis.ui.components.InfoRow
import com.badru827i.networkanalysis.ui.components.LatencySparkline
import com.badru827i.networkanalysis.ui.components.StatusPill
import com.badru827i.networkanalysis.ui.state.NetworkViewModel
import com.badru827i.networkanalysis.ui.theme.ElectricBlue
import com.badru827i.networkanalysis.ui.theme.EmeraldOnline
import com.badru827i.networkanalysis.ui.theme.Indigo500
import com.badru827i.networkanalysis.ui.theme.LocalGlassPalette
import com.badru827i.networkanalysis.ui.theme.PurpleNeon
import com.badru827i.networkanalysis.ui.theme.RoseDanger
import java.util.Locale

private enum class DiagTab(val label: String) {
    PING("TCP Ping"),
    DNS("DNS"),
    HTTPS("HTTPS"),
    SPEED("Speed")
}

@Composable
fun DiagnosticsScreen(viewModel: NetworkViewModel) {
    val glass = LocalGlassPalette.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pingResult by viewModel.pingResult.collectAsStateWithLifecycle()
    val pingRunning by viewModel.pingRunning.collectAsStateWithLifecycle()
    val dnsResult by viewModel.dnsResult.collectAsStateWithLifecycle()
    val dnsRunning by viewModel.dnsRunning.collectAsStateWithLifecycle()
    val httpResult by viewModel.httpResult.collectAsStateWithLifecycle()
    val httpRunning by viewModel.httpRunning.collectAsStateWithLifecycle()
    val speedResult by viewModel.speedResult.collectAsStateWithLifecycle()
    val speedRunning by viewModel.speedRunning.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(DiagTab.PING) }
    var pingHost by remember(settings.defaultPingHost) { mutableStateOf(settings.defaultPingHost) }
    var pingPortText by remember { mutableStateOf("443") }
    var dnsHost by remember { mutableStateOf("cloudflare.com") }
    var httpUrl by remember(settings.defaultHttpsUrl) { mutableStateOf(settings.defaultHttpsUrl) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricBlue,
        unfocusedBorderColor = glass.glassBorderStart,
        focusedTextColor = glass.textPrimary,
        unfocusedTextColor = glass.textPrimary,
        focusedLabelColor = ElectricBlue,
        unfocusedLabelColor = glass.textSecondary,
        cursorColor = ElectricBlue
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Diagnostics Suite",
                    style = MaterialTheme.typography.headlineMedium,
                    color = glass.textPrimary
                )
                Text(
                    text = "Live TCP socket RTT, DNS lookup, HTTPS/TLS probe, and throughput test",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(glass.navBarFill)
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(glass.glassBorderStart, glass.glassBorderEnd)),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DiagTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(listOf(Indigo500, PurpleNeon))
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable { selectedTab = tab }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) Color.White else glass.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            DiagTab.PING -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderHighlight = true) {
                        Text(
                            text = "TCP Socket Latency Probe",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Works reliably on unrooted Android devices without requiring raw ICMP access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = pingHost,
                                onValueChange = { pingHost = it },
                                label = { Text("Host or IP") },
                                singleLine = true,
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.weight(2f)
                            )
                            OutlinedTextField(
                                value = pingPortText,
                                onValueChange = { input -> pingPortText = input.filter { it.isDigit() }.take(5) },
                                label = { Text("Port") },
                                singleLine = true,
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        GradientPrimaryButton(
                            text = if (pingRunning) "Stop Probe" else "Run 5-Packet TCP Ping",
                            icon = if (pingRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            onClick = {
                                val port = pingPortText.toIntOrNull()?.coerceIn(1, 65535) ?: 443
                                viewModel.runPing(pingHost, port)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    val result = pingResult
                    if (result == null) {
                        EmptyStateCard(
                            title = "Ready to Measure RTT",
                            message = "Enter a hostname or IP (for example 1.1.1.1 or 8.8.8.8) and tap Run.",
                            icon = Icons.Rounded.NetworkCheck
                        )
                    } else {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${result.host}:${result.port}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                StatusPill(
                                    label = if (result.errorMessage == null) "Online" else "Failed",
                                    color = if (result.errorMessage == null) EmeraldOnline else RoseDanger
                                )
                            }
                            if (result.errorMessage != null) {
                                Spacer(Modifier.height(10.dp))
                                ErrorBanner(message = result.errorMessage, onDismiss = {})
                            } else {
                                Spacer(Modifier.height(10.dp))
                                LatencySparkline(samples = result.samplesMs, lineColor = ElectricBlue)
                                HorizontalDivider(color = glass.divider)
                                InfoRow("Min / Avg / Max", String.format(Locale.US, "%.1f / %.1f / %.1f ms", result.minMs ?: 0.0, result.avgMs ?: 0.0, result.maxMs ?: 0.0))
                                InfoRow("Jitter", String.format(Locale.US, "%.2f ms", result.jitterMs ?: 0.0))
                                InfoRow("Packet Loss", String.format(Locale.US, "%.0f%% (%d/%d ok)", result.packetLossPercent, result.receivedCount, result.sentCount))
                            }
                        }
                    }
                }
            }

            DiagTab.DNS -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderHighlight = true) {
                        Text(
                            text = "DNS Resolver Lookup",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = dnsHost,
                            onValueChange = { dnsHost = it },
                            label = { Text("Domain Name") },
                            singleLine = true,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(14.dp))
                        GradientPrimaryButton(
                            text = if (dnsRunning) "Resolving..." else "Resolve DNS Records",
                            icon = Icons.Rounded.Search,
                            loading = dnsRunning,
                            onClick = { viewModel.runDnsLookup(dnsHost) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    val result = dnsResult
                    if (result == null) {
                        EmptyStateCard(
                            title = "No DNS Lookup Yet",
                            message = "Inspect resolved IPv4/IPv6 addresses and DNS query duration.",
                            icon = Icons.Rounded.Dns
                        )
                    } else {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = result.host,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                StatusPill(
                                    label = "${result.durationMs} ms",
                                    color = if (result.errorMessage == null) ElectricBlue else RoseDanger
                                )
                            }
                            if (result.errorMessage != null) {
                                Spacer(Modifier.height(10.dp))
                                ErrorBanner(message = result.errorMessage, onDismiss = {})
                            } else {
                                Spacer(Modifier.height(8.dp))
                                Text("IPv4 Records", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                                Text(
                                    text = result.ipv4Addresses.joinToString("\n").ifBlank { "None returned" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textPrimary
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("IPv6 Records", style = MaterialTheme.typography.labelMedium, color = PurpleNeon)
                                Text(
                                    text = result.ipv6Addresses.joinToString("\n").ifBlank { "None returned" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            DiagTab.HTTPS -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderHighlight = true) {
                        Text(
                            text = "HTTPS Endpoint & TLS Probe",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Cleartext HTTP is restricted by Network Security Config. Use HTTPS endpoints.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = httpUrl,
                            onValueChange = { httpUrl = it },
                            label = { Text("HTTPS URL") },
                            singleLine = true,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(14.dp))
                        GradientPrimaryButton(
                            text = if (httpRunning) "Probing..." else "Inspect Endpoint & TLS",
                            icon = Icons.Rounded.Public,
                            loading = httpRunning,
                            onClick = { viewModel.runHttpProbe(httpUrl) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    val result = httpResult
                    if (result == null) {
                        EmptyStateCard(
                            title = "Ready to Inspect HTTPS",
                            message = "Verify HTTP status codes, protocol version, response latency, TLS cipher, and X.509 certificate details.",
                            icon = Icons.Rounded.Public
                        )
                    } else {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = result.statusCode?.let { "HTTP $it ${result.statusMessage.orEmpty()}" } ?: (result.errorType ?: "Error"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                StatusPill(
                                    label = "${result.latencyMs} ms",
                                    color = if (result.errorMessage == null && (result.statusCode ?: 500) < 400) EmeraldOnline else RoseDanger
                                )
                            }
                            if (result.errorMessage != null) {
                                Spacer(Modifier.height(10.dp))
                                ErrorBanner(message = result.errorMessage, onDismiss = {})
                            } else {
                                Spacer(Modifier.height(8.dp))
                                InfoRow("Protocol", result.protocol ?: "--")
                                HorizontalDivider(color = glass.divider)
                                InfoRow("TLS Version", result.tlsVersion ?: "None", valueColor = if (result.tlsVersion == "TLSv1.3") EmeraldOnline else glass.textPrimary)
                                HorizontalDivider(color = glass.divider)
                                InfoRow("Cipher Suite", result.cipherSuite ?: "--")
                                HorizontalDivider(color = glass.divider)
                                InfoRow("Server", result.serverHeader ?: "--")
                                HorizontalDivider(color = glass.divider)
                                InfoRow("Payload Size", result.contentLengthBytes?.let { formatBytes(it) } ?: "--")
                            }
                        }
                    }
                }
            }

            DiagTab.SPEED -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderHighlight = true) {
                        Text(
                            text = "Bounded Download Throughput",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Downloads a capped 2 MB HTTPS sample from Cloudflare Edge to estimate real-world throughput safely.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                        Spacer(Modifier.height(16.dp))
                        GradientPrimaryButton(
                            text = if (speedRunning) "Stop Test" else "Start 2 MB Speed Test",
                            icon = if (speedRunning) Icons.Rounded.Stop else Icons.Rounded.Speed,
                            onClick = { viewModel.runSpeedTest() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    val result = speedResult
                    if (result == null) {
                        EmptyStateCard(
                            title = "Throughput Not Tested Yet",
                            message = "Run the capped 2 MB probe to estimate download speed without burning mobile data.",
                            icon = Icons.Rounded.Speed
                        )
                    } else {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            if (result.errorMessage != null) {
                                ErrorBanner(message = result.errorMessage, onDismiss = {})
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = formatMbps(result.mbps),
                                        style = MaterialTheme.typography.displayLarge,
                                        color = ElectricBlue
                                    )
                                    Text(
                                        text = "Estimated Download Speed",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider(color = glass.divider)
                                InfoRow("Transferred", formatBytes(result.bytesDownloaded))
                                InfoRow("Duration", "${result.durationMs} ms")
                            }
                        }
                    }
                }
            }
        }
    }
}
