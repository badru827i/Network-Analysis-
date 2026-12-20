package com.badru827i.networkanalysis.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.badru827i.networkanalysis.data.model.formatKbps
import com.badru827i.networkanalysis.ui.components.EmptyStateCard
import com.badru827i.networkanalysis.ui.components.GlassCard
import com.badru827i.networkanalysis.ui.components.GlassOutlinedButton
import com.badru827i.networkanalysis.ui.components.GradientPrimaryButton
import com.badru827i.networkanalysis.ui.components.HealthRadialGauge
import com.badru827i.networkanalysis.ui.components.InfoRow
import com.badru827i.networkanalysis.ui.components.LatencySparkline
import com.badru827i.networkanalysis.ui.components.MetricMiniTile
import com.badru827i.networkanalysis.ui.components.StatusPill
import com.badru827i.networkanalysis.ui.state.NetworkViewModel
import com.badru827i.networkanalysis.ui.theme.AmberWarning
import com.badru827i.networkanalysis.ui.theme.ElectricBlue
import com.badru827i.networkanalysis.ui.theme.EmeraldOnline
import com.badru827i.networkanalysis.ui.theme.Indigo400
import com.badru827i.networkanalysis.ui.theme.LocalGlassPalette
import com.badru827i.networkanalysis.ui.theme.PurpleNeon
import com.badru827i.networkanalysis.ui.theme.RoseDanger
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: NetworkViewModel,
    onOpenDiagnostics: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val healthScore by viewModel.healthScore.collectAsStateWithLifecycle()
    val pingResult by viewModel.pingResult.collectAsStateWithLifecycle()
    val pingRunning by viewModel.pingRunning.collectAsStateWithLifecycle()
    val rxRateKbps by viewModel.rxRateKbps.collectAsStateWithLifecycle()
    val txRateKbps by viewModel.txRateKbps.collectAsStateWithLifecycle()
    val trafficSamples by viewModel.trafficSamples.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    val statusColor = when {
        snapshot.connected && snapshot.internetValidated -> EmeraldOnline
        snapshot.connected -> AmberWarning
        else -> RoseDanger
    }
    val statusText = when {
        snapshot.connected && snapshot.internetValidated -> "Validated"
        snapshot.connected -> "Connected"
        else -> "Offline"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Network Analysis",
                        style = MaterialTheme.typography.headlineMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "${snapshot.transport.label} • ${snapshot.networkName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    label = statusText,
                    color = statusColor,
                    showPulse = snapshot.connected
                )
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderHighlight = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HealthRadialGauge(
                        score = healthScore,
                        label = "HEALTH"
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (snapshot.connected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = snapshot.transport.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                        }
                        Text(
                            text = if (snapshot.vpnActive) "VPN tunnel active" else if (snapshot.metered) "Metered link" else "Unmetered link",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                        Text(
                            text = pingResult?.avgMs?.let {
                                String.format(Locale.US, "Avg RTT: %.1f ms", it)
                            } ?: "Run quick ping to measure RTT",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientPrimaryButton(
                        text = if (pingRunning) "Pinging..." else "Quick Ping",
                        icon = Icons.Rounded.PlayArrow,
                        loading = pingRunning,
                        onClick = { viewModel.runPing() },
                        modifier = Modifier.weight(1f)
                    )
                    GlassOutlinedButton(
                        text = "Open Tools",
                        icon = Icons.Rounded.NetworkCheck,
                        onClick = onOpenDiagnostics,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricMiniTile(
                    title = "Link Down",
                    value = formatKbps(snapshot.linkDownKbps),
                    subtitle = "Est. capacity",
                    icon = Icons.Rounded.Download,
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniTile(
                    title = "Link Up",
                    value = formatKbps(snapshot.linkUpKbps),
                    subtitle = "Est. capacity",
                    icon = Icons.Rounded.Upload,
                    accent = PurpleNeon,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricMiniTile(
                    title = "Signal",
                    value = snapshot.signalDbm?.let { "$it dBm" } ?: "--",
                    subtitle = snapshot.frequencyMhz?.let { "$it MHz" } ?: "Radio metric",
                    icon = Icons.Rounded.SignalCellularAlt,
                    accent = EmeraldOnline,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniTile(
                    title = "Live Rate",
                    value = formatKbps(rxRateKbps + txRateKbps),
                    subtitle = "RX ${formatKbps(rxRateKbps)} / TX ${formatKbps(txRateKbps)}",
                    icon = Icons.Rounded.Speed,
                    accent = Indigo400,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Traffic Delta",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "2s interval",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary
                    )
                }
                Spacer(Modifier.height(8.dp))
                LatencySparkline(samples = trafficSamples, lineColor = ElectricBlue)
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Router,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Interface & Routing",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                }
                Spacer(Modifier.height(8.dp))
                InfoRow("Local IP", snapshot.localIps.firstOrNull() ?: "--")
                HorizontalDivider(color = glass.divider)
                InfoRow("Gateway", snapshot.gateway ?: "--")
                HorizontalDivider(color = glass.divider)
                InfoRow("DNS Servers", snapshot.dnsServers.take(2).joinToString(", ").ifBlank { "--" })
                HorizontalDivider(color = glass.divider)
                InfoRow("Interface", snapshot.interfaceName ?: "--")
                HorizontalDivider(color = glass.divider)
                InfoRow("MTU", snapshot.mtu?.toString() ?: "--")
                HorizontalDivider(color = glass.divider)
                InfoRow(
                    "Private DNS",
                    if (snapshot.privateDnsActive) snapshot.privateDnsServer ?: "Active" else "Off",
                    valueColor = if (snapshot.privateDnsActive) EmeraldOnline else glass.textSecondary
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Diagnostics",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
                Text(
                    text = "${history.size} logged",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary
                )
            }
        }

        if (history.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Probes Run Yet",
                    message = "Tap Quick Ping or open Tools to run TCP latency, DNS lookup, HTTPS/TLS checks, or throughput tests.",
                    icon = Icons.Rounded.History
                )
            }
        } else {
            items(history.take(5), key = { it.id }) { entry ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background((if (entry.success) EmeraldOnline else RoseDanger).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (entry.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (entry.success) EmeraldOnline else RoseDanger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.type} • ${entry.target}",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
