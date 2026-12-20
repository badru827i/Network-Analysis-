package com.badru827i.networkanalysis.ui.state

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.badru827i.networkanalysis.data.auth.AuthResult
import com.badru827i.networkanalysis.data.auth.GoogleAuthManager
import com.badru827i.networkanalysis.data.local.SettingsDataStore
import com.badru827i.networkanalysis.data.model.AppSettings
import com.badru827i.networkanalysis.data.model.AuthUser
import com.badru827i.networkanalysis.data.model.DiagnosticHistoryEntry
import com.badru827i.networkanalysis.data.model.DnsResult
import com.badru827i.networkanalysis.data.model.HttpProbeResult
import com.badru827i.networkanalysis.data.model.NetworkSnapshot
import com.badru827i.networkanalysis.data.model.PingResult
import com.badru827i.networkanalysis.data.model.SecurityCheckItem
import com.badru827i.networkanalysis.data.model.SpeedTestResult
import com.badru827i.networkanalysis.data.model.ThemeMode
import com.badru827i.networkanalysis.data.model.computeHealthScore
import com.badru827i.networkanalysis.data.network.ConnectivityMonitor
import com.badru827i.networkanalysis.data.network.NetworkDiagnosticsClient
import com.badru827i.networkanalysis.data.network.NetworkSecurityInspector
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class NetworkViewModel(application: Application) : AndroidViewModel(application) {

    private val connectivityMonitor = ConnectivityMonitor(application)
    private val diagnosticsClient = NetworkDiagnosticsClient()
    private val settingsDataStore = SettingsDataStore(application)
    private val googleAuthManager = GoogleAuthManager(application)

    val isGoogleAuthConfigured: Boolean
        get() = googleAuthManager.isConfigured

    val snapshot: StateFlow<NetworkSnapshot> = connectivityMonitor.observeNetwork()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), connectivityMonitor.readCurrentSnapshot())

    val settings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val onboardingCompleted: StateFlow<Boolean> = settingsDataStore.onboardingCompletedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _authUser = MutableStateFlow<AuthUser?>(null)
    val authUser: StateFlow<AuthUser?> = _authUser.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authNotice = MutableStateFlow<String?>(null)
    val authNotice: StateFlow<String?> = _authNotice.asStateFlow()

    private val _pingResult = MutableStateFlow<PingResult?>(null)
    val pingResult: StateFlow<PingResult?> = _pingResult.asStateFlow()

    private val _pingRunning = MutableStateFlow(false)
    val pingRunning: StateFlow<Boolean> = _pingRunning.asStateFlow()

    private val _dnsResult = MutableStateFlow<DnsResult?>(null)
    val dnsResult: StateFlow<DnsResult?> = _dnsResult.asStateFlow()

    private val _dnsRunning = MutableStateFlow(false)
    val dnsRunning: StateFlow<Boolean> = _dnsRunning.asStateFlow()

    private val _httpResult = MutableStateFlow<HttpProbeResult?>(null)
    val httpResult: StateFlow<HttpProbeResult?> = _httpResult.asStateFlow()

    private val _httpRunning = MutableStateFlow(false)
    val httpRunning: StateFlow<Boolean> = _httpRunning.asStateFlow()

    private val _speedResult = MutableStateFlow<SpeedTestResult?>(null)
    val speedResult: StateFlow<SpeedTestResult?> = _speedResult.asStateFlow()

    private val _speedRunning = MutableStateFlow(false)
    val speedRunning: StateFlow<Boolean> = _speedRunning.asStateFlow()

    private val _history = MutableStateFlow<List<DiagnosticHistoryEntry>>(emptyList())
    val history: StateFlow<List<DiagnosticHistoryEntry>> = _history.asStateFlow()

    private val _rxRateKbps = MutableStateFlow(0)
    val rxRateKbps: StateFlow<Int> = _rxRateKbps.asStateFlow()

    private val _txRateKbps = MutableStateFlow(0)
    val txRateKbps: StateFlow<Int> = _txRateKbps.asStateFlow()

    private val _trafficSamples = MutableStateFlow<List<Double>>(emptyList())
    val trafficSamples: StateFlow<List<Double>> = _trafficSamples.asStateFlow()

    val healthScore: StateFlow<Int> = combine(snapshot, _pingResult) { snap, ping ->
        computeHealthScore(snap, ping)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val securityChecks: StateFlow<List<SecurityCheckItem>> = combine(snapshot, _httpResult) { snap, probe ->
        NetworkSecurityInspector.runAudit(getApplication(), snap, probe)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var pingJob: Job? = null
    private var speedJob: Job? = null

    init {
        startTrafficSampler()
    }

    private fun startTrafficSampler() {
        viewModelScope.launch {
            var (prevRx, prevTx) = connectivityMonitor.readTrafficCounters()
            var prevTime = System.currentTimeMillis()
            while (isActive) {
                delay(2000L)
                val (currRx, currTx) = connectivityMonitor.readTrafficCounters()
                val now = System.currentTimeMillis()
                val deltaSec = ((now - prevTime).coerceAtLeast(500L)) / 1000.0
                val rxKbps = (((currRx - prevRx).coerceAtLeast(0L) * 8.0) / deltaSec / 1000.0).toInt()
                val txKbps = (((currTx - prevTx).coerceAtLeast(0L) * 8.0) / deltaSec / 1000.0).toInt()
                _rxRateKbps.value = rxKbps
                _txRateKbps.value = txKbps
                _trafficSamples.value = (_trafficSamples.value + (rxKbps + txKbps).toDouble()).takeLast(14)
                prevRx = currRx
                prevTx = currTx
                prevTime = now
            }
        }
    }

    fun runPing(host: String = settings.value.defaultPingHost, port: Int = 443) {
        if (_pingRunning.value) {
            pingJob?.cancel()
            _pingRunning.value = false
            return
        }
        pingJob = viewModelScope.launch {
            _pingRunning.value = true
            try {
                val timeoutMs = settings.value.timeoutSeconds * 1000 / 2
                val result = diagnosticsClient.runTcpPing(
                    rawHost = host,
                    port = port,
                    count = 5,
                    timeoutMs = timeoutMs.coerceIn(2000, 6000)
                )
                _pingResult.value = result
                val ok = result.errorMessage == null && result.receivedCount > 0
                val summary = if (ok && result.avgMs != null) {
                    String.format(Locale.US, "Avg %.1f ms • Loss %.0f%%", result.avgMs, result.packetLossPercent)
                } else {
                    result.errorMessage ?: "Probe failed"
                }
                addHistory("PING", result.host, summary, ok)
            } finally {
                _pingRunning.value = false
            }
        }
    }

    fun runDnsLookup(host: String) {
        if (_dnsRunning.value) return
        viewModelScope.launch {
            _dnsRunning.value = true
            try {
                val result = diagnosticsClient.runDnsLookup(host)
                _dnsResult.value = result
                val ok = result.errorMessage == null
                val summary = if (ok) {
                    "${result.ipv4Addresses.size} IPv4 / ${result.ipv6Addresses.size} IPv6 (${result.durationMs} ms)"
                } else {
                    result.errorMessage ?: "Lookup failed"
                }
                addHistory("DNS", result.host, summary, ok)
            } finally {
                _dnsRunning.value = false
            }
        }
    }

    fun runHttpProbe(url: String = settings.value.defaultHttpsUrl) {
        if (_httpRunning.value) return
        viewModelScope.launch {
            _httpRunning.value = true
            try {
                val result = diagnosticsClient.runHttpProbe(url, settings.value.timeoutSeconds)
                _httpResult.value = result
                val ok = result.errorMessage == null && result.statusCode != null
                val summary = if (ok) {
                    "HTTP ${result.statusCode} • ${result.latencyMs} ms • ${result.tlsVersion ?: "No TLS"}"
                } else {
                    result.errorMessage ?: "HTTP probe failed"
                }
                addHistory("HTTP", result.url, summary, ok)
            } finally {
                _httpRunning.value = false
            }
        }
    }

    fun runSpeedTest() {
        if (_speedRunning.value) {
            speedJob?.cancel()
            _speedRunning.value = false
            return
        }
        speedJob = viewModelScope.launch {
            _speedRunning.value = true
            try {
                val result = diagnosticsClient.runDownloadSpeedTest(
                    timeoutSeconds = (settings.value.timeoutSeconds + 6).coerceIn(10, 20)
                )
                _speedResult.value = result
                val ok = result.errorMessage == null && result.mbps > 0.0
                val summary = if (ok) {
                    String.format(Locale.US, "Down %.2f Mbps (%d ms)", result.mbps, result.durationMs)
                } else {
                    result.errorMessage ?: "Speed test failed"
                }
                addHistory("SPEED", "Cloudflare Edge", summary, ok)
            } finally {
                _speedRunning.value = false
            }
        }
    }

    fun signInWithGoogle(activity: Activity, onSignedIn: () -> Unit) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authNotice.value = null
            when (val res = googleAuthManager.signInWithGoogle(activity)) {
                is AuthResult.Success -> {
                    _authUser.value = res.user
                    settingsDataStore.setOnboardingCompleted(true)
                    onSignedIn()
                }
                is AuthResult.NotConfigured -> _authNotice.value = res.message
                is AuthResult.Cancelled -> _authNotice.value = res.message
                is AuthResult.Error -> _authNotice.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun continueAsGuest(onContinue: () -> Unit) {
        viewModelScope.launch {
            _authUser.value = AuthUser(
                displayName = "Local Operator",
                email = null,
                photoUrl = null,
                isGuest = true
            )
            _authNotice.value = null
            settingsDataStore.setOnboardingCompleted(true)
            onContinue()
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            googleAuthManager.signOut()
            _authUser.value = null
            settingsDataStore.setOnboardingCompleted(false)
            onSignedOut()
        }
    }

    fun clearAuthNotice() {
        _authNotice.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.updateThemeMode(mode) }
    }

    fun setDefaultPingHost(host: String) {
        viewModelScope.launch { settingsDataStore.updateDefaultPingHost(host) }
    }

    fun setDefaultHttpsUrl(url: String) {
        viewModelScope.launch { settingsDataStore.updateDefaultHttpsUrl(url) }
    }

    fun setTimeoutSeconds(seconds: Int) {
        viewModelScope.launch { settingsDataStore.updateTimeoutSeconds(seconds) }
    }

    fun setSaveHistory(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.updateSaveHistory(enabled) }
    }

    fun clearHistory() {
        _history.value = emptyList()
    }

    private fun addHistory(type: String, target: String, summary: String, success: Boolean) {
        if (!settings.value.saveHistory) return
        val entry = DiagnosticHistoryEntry(
            id = UUID.randomUUID().toString(),
            type = type,
            target = target,
            summary = summary,
            success = success
        )
        _history.value = (listOf(entry) + _history.value).take(25)
    }
}
