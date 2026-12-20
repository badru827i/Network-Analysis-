package com.badru827i.networkanalysis.data.network

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.badru827i.networkanalysis.data.model.CheckSeverity
import com.badru827i.networkanalysis.data.model.HttpProbeResult
import com.badru827i.networkanalysis.data.model.NetworkSnapshot
import com.badru827i.networkanalysis.data.model.SecurityCheckItem
import java.util.concurrent.TimeUnit

object NetworkSecurityInspector {

    fun runAudit(
        context: Context,
        snapshot: NetworkSnapshot,
        lastProbe: HttpProbeResult?
    ): List<SecurityCheckItem> {
        val pm = context.packageManager
        val pkg = context.packageName

        val hasInternet = pm.checkPermission(Manifest.permission.INTERNET, pkg) == PackageManager.PERMISSION_GRANTED
        val hasNetState = pm.checkPermission(Manifest.permission.ACCESS_NETWORK_STATE, pkg) == PackageManager.PERMISSION_GRANTED
        val usesCleartext = (context.applicationInfo.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0

        val items = mutableListOf<SecurityCheckItem>()

        items.add(
            SecurityCheckItem(
                id = "perm_internet",
                title = "INTERNET Permission",
                subtitle = if (hasInternet) "Granted for active HTTPS diagnostics" else "Missing INTERNET permission",
                passed = hasInternet,
                severity = if (hasInternet) CheckSeverity.OK else CheckSeverity.CRITICAL
            )
        )

        items.add(
            SecurityCheckItem(
                id = "perm_net_state",
                title = "ACCESS_NETWORK_STATE Permission",
                subtitle = if (hasNetState) "Granted for real-time connectivity checks" else "Missing network state permission",
                passed = hasNetState,
                severity = if (hasNetState) CheckSeverity.OK else CheckSeverity.WARNING
            )
        )

        items.add(
            SecurityCheckItem(
                id = "cleartext_blocked",
                title = "Cleartext HTTP Restriction",
                subtitle = if (!usesCleartext) {
                    "Enforced (cleartextTrafficPermitted=false)"
                } else {
                    "Cleartext HTTP is permitted"
                },
                passed = !usesCleartext,
                severity = if (!usesCleartext) CheckSeverity.OK else CheckSeverity.CRITICAL
            )
        )

        items.add(
            SecurityCheckItem(
                id = "private_dns",
                title = "Private DNS (DoT)",
                subtitle = if (snapshot.privateDnsActive) {
                    "Active${snapshot.privateDnsServer?.let { " ($it)" }.orEmpty()}"
                } else {
                    "Not enforced by device settings"
                },
                passed = snapshot.privateDnsActive,
                severity = if (snapshot.privateDnsActive) CheckSeverity.OK else CheckSeverity.INFO
            )
        )

        items.add(
            SecurityCheckItem(
                id = "vpn_status",
                title = "VPN Tunnel Protection",
                subtitle = if (snapshot.vpnActive) "Encrypted VPN tunnel detected" else "Direct ISP routing active",
                passed = snapshot.vpnActive,
                severity = if (snapshot.vpnActive) CheckSeverity.OK else CheckSeverity.INFO
            )
        )

        items.add(
            SecurityCheckItem(
                id = "internet_validated",
                title = "Internet Validation",
                subtitle = when {
                    !snapshot.connected -> "Device is currently offline"
                    snapshot.internetValidated -> "Connectivity verified with upstream network"
                    else -> "Connected, pending captive portal or upstream check"
                },
                passed = snapshot.connected && snapshot.internetValidated,
                severity = when {
                    !snapshot.connected -> CheckSeverity.WARNING
                    snapshot.internetValidated -> CheckSeverity.OK
                    else -> CheckSeverity.WARNING
                }
            )
        )

        if (lastProbe != null) {
            val tls = lastProbe.tlsVersion
            val tlsStrong = tls == "TLSv1.3" || tls == "TLSv1.2"
            items.add(
                SecurityCheckItem(
                    id = "last_probe_tls",
                    title = "Last Probe TLS Protocol",
                    subtitle = when {
                        lastProbe.errorType == "TLS_ERROR" -> lastProbe.errorMessage ?: "TLS verification error"
                        tls != null -> "$tls • ${lastProbe.cipherSuite ?: "Standard cipher"}"
                        else -> "No TLS handshake captured (non-HTTPS or failed probe)"
                    },
                    passed = tlsStrong,
                    severity = if (tlsStrong) CheckSeverity.OK else CheckSeverity.WARNING
                )
            )

            val expiry = lastProbe.certExpiryEpochMs
            if (expiry != null) {
                val daysLeft = TimeUnit.MILLISECONDS.toDays(expiry - System.currentTimeMillis())
                items.add(
                    SecurityCheckItem(
                        id = "cert_expiry",
                        title = "Certificate Validity Window",
                        subtitle = when {
                            daysLeft < 0 -> "Expired ${-daysLeft} days ago"
                            daysLeft < 14 -> "Expires soon ($daysLeft days left)"
                            else -> "Valid for $daysLeft days"
                        },
                        passed = daysLeft >= 14,
                        severity = when {
                            daysLeft < 0 -> CheckSeverity.CRITICAL
                            daysLeft < 14 -> CheckSeverity.WARNING
                            else -> CheckSeverity.OK
                        }
                    )
                )
            }
        }

        return items
    }
}
