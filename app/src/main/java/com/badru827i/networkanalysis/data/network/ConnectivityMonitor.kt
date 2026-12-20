package com.badru827i.networkanalysis.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.TrafficStats
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.badru827i.networkanalysis.data.model.NetworkSnapshot
import com.badru827i.networkanalysis.data.model.TransportType
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ConnectivityMonitor(private val context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun observeNetwork(): Flow<NetworkSnapshot> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            trySend(NetworkSnapshot())
            awaitClose { }
            return@callbackFlow
        }

        val emitCurrent = {
            trySend(readCurrentSnapshot())
        }

        emitCurrent()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                emitCurrent()
            }

            override fun onLost(network: Network) {
                emitCurrent()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                emitCurrent()
            }

            override fun onLinkPropertiesChanged(
                network: Network,
                linkProperties: LinkProperties
            ) {
                emitCurrent()
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching {
            cm.registerNetworkCallback(request, callback)
        }

        awaitClose {
            runCatching {
                cm.unregisterNetworkCallback(callback)
            }
        }
    }

    fun readCurrentSnapshot(): NetworkSnapshot {
        val cm = connectivityManager ?: return NetworkSnapshot()
        val network = cm.activeNetwork ?: return NetworkSnapshot()
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkSnapshot()
        val linkProps = cm.getLinkProperties(network)

        val vpnActive = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> TransportType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> TransportType.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> TransportType.ETHERNET
            vpnActive -> TransportType.VPN
            else -> TransportType.OTHER
        }

        val wifiInfo = extractWifiInfo(caps, transport)
        val signalDbm = when {
            wifiInfo != null && wifiInfo.rssi != -127 -> wifiInfo.rssi
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps.signalStrength != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED ->
                caps.signalStrength
            else -> null
        }

        val frequencyMhz = wifiInfo?.frequency?.takeIf { it > 0 }
        val networkName = resolveNetworkName(transport, wifiInfo, vpnActive)

        val localIps = linkProps?.linkAddresses
            ?.mapNotNull { it.address?.hostAddress }
            ?: emptyList()

        val gateway = linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute }
            ?.gateway
            ?.hostAddress

        val dnsServers = linkProps?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?: emptyList()

        val mtu = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            linkProps?.mtu?.takeIf { it > 0 }
        } else {
            null
        }

        val privateDnsActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            linkProps?.isPrivateDnsActive ?: false
        } else {
            false
        }

        val privateDnsServer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            linkProps?.privateDnsServerName
        } else {
            null
        }

        return NetworkSnapshot(
            connected = true,
            internetValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            vpnActive = vpnActive,
            transport = transport,
            networkName = networkName,
            localIps = localIps,
            gateway = gateway,
            dnsServers = dnsServers,
            interfaceName = linkProps?.interfaceName,
            mtu = mtu,
            linkDownKbps = caps.linkDownstreamBandwidthKbps.coerceAtLeast(0),
            linkUpKbps = caps.linkUpstreamBandwidthKbps.coerceAtLeast(0),
            signalDbm = signalDbm,
            frequencyMhz = frequencyMhz,
            privateDnsActive = privateDnsActive,
            privateDnsServer = privateDnsServer,
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
    }

    private fun extractWifiInfo(caps: NetworkCapabilities, transport: TransportType): WifiInfo? {
        if (transport != TransportType.WIFI) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                caps.transportInfo as? WifiInfo
            } else {
                @Suppress("DEPRECATION")
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                wm?.connectionInfo
            }
        } catch (_: SecurityException) {
            null
        }
    }

    private fun resolveNetworkName(
        transport: TransportType,
        wifiInfo: WifiInfo?,
        vpnActive: Boolean
    ): String {
        val rawSsid = wifiInfo?.ssid?.replace("\"", "")?.trim()
        return when {
            transport == TransportType.WIFI && !rawSsid.isNullOrEmpty() && !rawSsid.contains("unknown ssid", ignoreCase = true) ->
                rawSsid
            transport == TransportType.WIFI -> "Wi-Fi Network"
            transport == TransportType.CELLULAR -> "Mobile Data"
            transport == TransportType.ETHERNET -> "Ethernet Link"
            vpnActive -> "Encrypted VPN Tunnel"
            else -> "Active Connection"
        }
    }

    fun readTrafficCounters(): Pair<Long, Long> {
        val rx = TrafficStats.getTotalRxBytes().let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0L else it }
        val tx = TrafficStats.getTotalTxBytes().let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0L else it }
        return rx to tx
    }
}
