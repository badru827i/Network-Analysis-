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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.badru827i.networkanalysis.data.model.CheckSeverity
import com.badru827i.networkanalysis.ui.components.GlassCard
import com.badru827i.networkanalysis.ui.components.GradientPrimaryButton
import com.badru827i.networkanalysis.ui.components.InfoRow
import com.badru827i.networkanalysis.ui.components.StatusPill
import com.badru827i.networkanalysis.ui.state.NetworkViewModel
import com.badru827i.networkanalysis.ui.theme.AmberWarning
import com.badru827i.networkanalysis.ui.theme.ElectricBlue
import com.badru827i.networkanalysis.ui.theme.EmeraldOnline
import com.badru827i.networkanalysis.ui.theme.LocalGlassPalette
import com.badru827i.networkanalysis.ui.theme.RoseDanger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecurityScreen(viewModel: NetworkViewModel) {
    val glass = LocalGlassPalette.current
    val checks by viewModel.securityChecks.collectAsStateWithLifecycle()
    val lastProbe by viewModel.httpResult.collectAsStateWithLifecycle()
    val httpRunning by viewModel.httpRunning.collectAsStateWithLifecycle()

    val passedCount = checks.count { it.passed }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Security Audit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = glass.textPrimary
                )
                Text(
                    text = "Runtime permission posture, cleartext policy, Private DNS, and TLS verification",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderHighlight = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ElectricBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "$passedCount / ${checks.size} Checks Active",
                                style = MaterialTheme.typography.titleLarge,
                                color = glass.textPrimary
                            )
                            Text(
                                text = "HTTPS enforcement active",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        }
                    }
                    StatusPill(
                        label = "Strict TLS",
                        color = EmeraldOnline
                    )
                }

                Spacer(Modifier.height(14.dp))

                GradientPrimaryButton(
                    text = if (httpRunning) "Inspecting TLS..." else "Run Live HTTPS / TLS Audit",
                    icon = Icons.Rounded.Refresh,
                    loading = httpRunning,
                    onClick = { viewModel.runHttpProbe() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(checks, key = { it.id }) { item ->
            val (tint, icon) = when (item.severity) {
                CheckSeverity.OK -> EmeraldOnline to Icons.Rounded.CheckCircle
                CheckSeverity.INFO -> ElectricBlue to Icons.Rounded.Info
                CheckSeverity.WARNING -> AmberWarning to Icons.Rounded.Warning
                CheckSeverity.CRITICAL -> RoseDanger to Icons.Rounded.ErrorOutline
            }
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(tint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            }
        }

        val probe = lastProbe
        if (probe != null && probe.tlsVersion != null) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = EmeraldOnline,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "X.509 Certificate Snapshot",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    InfoRow("Endpoint", probe.url)
                    HorizontalDivider(color = glass.divider)
                    InfoRow("TLS", probe.tlsVersion)
                    HorizontalDivider(color = glass.divider)
                    InfoRow("Cipher", probe.cipherSuite ?: "--")
                    HorizontalDivider(color = glass.divider)
                    InfoRow("Expires", probe.certExpiryEpochMs?.let {
                        SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(it))
                    } ?: "--")
                    probe.certSubject?.let {
                        HorizontalDivider(color = glass.divider)
                        Spacer(Modifier.height(6.dp))
                        Text("Subject", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                    }
                    probe.certIssuer?.let {
                        Spacer(Modifier.height(6.dp))
                        Text("Issuer", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                    }
                }
            }
        }
    }
}
