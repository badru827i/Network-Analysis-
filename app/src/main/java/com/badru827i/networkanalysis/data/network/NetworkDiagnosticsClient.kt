package com.badru827i.networkanalysis.data.network

import com.badru827i.networkanalysis.data.model.DnsResult
import com.badru827i.networkanalysis.data.model.HttpProbeResult
import com.badru827i.networkanalysis.data.model.PingResult
import com.badru827i.networkanalysis.data.model.SpeedTestResult
import com.badru827i.networkanalysis.data.model.computePingStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.ConnectException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class NetworkDiagnosticsClient(
    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
) {

    fun sanitizeHost(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
        return withoutScheme
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringBefore(":")
            .trim()
    }

    suspend fun runDnsLookup(rawHost: String): DnsResult = withContext(Dispatchers.IO) {
        val host = sanitizeHost(rawHost)
        if (host.isEmpty()) {
            return@withContext DnsResult(
                host = rawHost,
                errorMessage = "Please enter a valid domain or IP address."
            )
        }
        val startNanos = System.nanoTime()
        try {
            val addresses = InetAddress.getAllByName(host)
            val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L
            val ipv4 = addresses.filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress }.distinct()
            val ipv6 = addresses.filterIsInstance<Inet6Address>().mapNotNull { it.hostAddress }.distinct()
            DnsResult(
                host = host,
                ipv4Addresses = ipv4,
                ipv6Addresses = ipv6,
                durationMs = elapsedMs
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: UnknownHostException) {
            val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L
            DnsResult(
                host = host,
                durationMs = elapsedMs,
                errorMessage = "DNS resolution failed: host not found."
            )
        } catch (e: Exception) {
            val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L
            DnsResult(
                host = host,
                durationMs = elapsedMs,
                errorMessage = e.message ?: "Unable to resolve host."
            )
        }
    }

    suspend fun runTcpPing(
        rawHost: String,
        port: Int = 443,
        count: Int = 4,
        timeoutMs: Int = 4000
    ): PingResult = withContext(Dispatchers.IO) {
        val host = sanitizeHost(rawHost)
        if (host.isEmpty()) {
            return@withContext PingResult(
                host = rawHost,
                port = port,
                errorMessage = "Please enter a valid host or IP."
            )
        }

        val resolvedIp = try {
            InetAddress.getByName(host)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            return@withContext PingResult(
                host = host,
                port = port,
                sentCount = count,
                errorMessage = "DNS lookup failed for $host (${e.message ?: "unreachable"})."
            )
        }

        val samples = mutableListOf<Double>()
        var lastError: String? = null

        repeat(count) {
            currentCoroutineContext().ensureActive()
            val startNanos = System.nanoTime()
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(resolvedIp, port), timeoutMs)
                }
                val rttMs = (System.nanoTime() - startNanos) / 1_000_000.0
                samples.add(rttMs)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: SocketTimeoutException) {
                lastError = "Connection timed out on port $port"
            } catch (e: ConnectException) {
                lastError = "Connection refused on port $port"
            } catch (e: IOException) {
                lastError = e.message ?: "TCP probe failed"
            }
        }

        val stats = computePingStats(samples, count)
        PingResult(
            host = host,
            port = port,
            samplesMs = samples,
            sentCount = count,
            receivedCount = samples.size,
            minMs = stats.minMs,
            avgMs = stats.avgMs,
            maxMs = stats.maxMs,
            jitterMs = stats.jitterMs,
            packetLossPercent = stats.packetLossPercent,
            errorMessage = if (samples.isEmpty()) (lastError ?: "Host unreachable") else null
        )
    }

    suspend fun runHttpProbe(
        rawUrl: String,
        timeoutSeconds: Int = 8
    ): HttpProbeResult = withContext(Dispatchers.IO) {
        val candidate = rawUrl.trim().let {
            if (it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)) {
                it
            } else {
                "https://$it"
            }
        }

        val parsedUrl = candidate.toHttpUrlOrNull()
            ?: return@withContext HttpProbeResult(
                url = rawUrl,
                errorType = "INVALID_URL",
                errorMessage = "Enter a valid HTTP/HTTPS URL (for example https://www.google.com)."
            )

        val client = baseClient.newBuilder()
            .connectTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
            .readTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
            .callTimeout((timeoutSeconds + 4).toLong(), TimeUnit.SECONDS)
            .build()

        val request = Request.Builder()
            .url(parsedUrl)
            .header("User-Agent", "NetworkAnalysis3/3.0.0 (Android)")
            .get()
            .build()

        val startNanos = System.nanoTime()
        try {
            client.newCall(request).execute().use { response ->
                val latencyMs = (System.nanoTime() - startNanos) / 1_000_000L
                val handshake = response.handshake
                val peerCert = handshake?.peerCertificates?.firstOrNull() as? X509Certificate
                val contentLength = response.header("Content-Length")?.toLongOrNull()
                    ?: response.body?.contentLength()?.takeIf { it >= 0L }

                HttpProbeResult(
                    url = parsedUrl.toString(),
                    statusCode = response.code,
                    statusMessage = response.message.ifBlank { if (response.isSuccessful) "OK" else "Response" },
                    protocol = response.protocol.toString().uppercase(),
                    latencyMs = latencyMs,
                    contentLengthBytes = contentLength,
                    contentType = response.header("Content-Type"),
                    serverHeader = response.header("Server"),
                    tlsVersion = handshake?.tlsVersion?.javaName,
                    cipherSuite = handshake?.cipherSuite?.javaName,
                    certSubject = peerCert?.subjectX500Principal?.name,
                    certIssuer = peerCert?.issuerX500Principal?.name,
                    certExpiryEpochMs = peerCert?.notAfter?.time
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: UnknownHostException) {
            HttpProbeResult(
                url = parsedUrl.toString(),
                latencyMs = (System.nanoTime() - startNanos) / 1_000_000L,
                errorType = "DNS_ERROR",
                errorMessage = "DNS failed: unable to resolve ${parsedUrl.host}."
            )
        } catch (e: SocketTimeoutException) {
            HttpProbeResult(
                url = parsedUrl.toString(),
                latencyMs = (System.nanoTime() - startNanos) / 1_000_000L,
                errorType = "TIMEOUT",
                errorMessage = "Request timed out after ${timeoutSeconds}s."
            )
        } catch (e: SSLException) {
            HttpProbeResult(
                url = parsedUrl.toString(),
                latencyMs = (System.nanoTime() - startNanos) / 1_000_000L,
                errorType = "TLS_ERROR",
                errorMessage = "TLS/SSL verification failed: ${e.message ?: "untrusted or invalid certificate"}."
            )
        } catch (e: IOException) {
            HttpProbeResult(
                url = parsedUrl.toString(),
                latencyMs = (System.nanoTime() - startNanos) / 1_000_000L,
                errorType = "NETWORK_ERROR",
                errorMessage = e.message ?: "Network request failed."
            )
        }
    }

    suspend fun runDownloadSpeedTest(
        endpoint: String = "https://speed.cloudflare.com/__down?bytes=2000000",
        maxBytes: Long = 2_000_000L,
        timeoutSeconds: Int = 12
    ): SpeedTestResult = withContext(Dispatchers.IO) {
        val parsed = endpoint.toHttpUrlOrNull()
            ?: return@withContext SpeedTestResult(
                endpoint = endpoint,
                errorMessage = "Invalid speed test URL."
            )

        val client = baseClient.newBuilder()
            .connectTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
            .readTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
            .callTimeout((timeoutSeconds + 6).toLong(), TimeUnit.SECONDS)
            .build()

        val request = Request.Builder()
            .url(parsed)
            .header("Cache-Control", "no-store")
            .get()
            .build()

        val startNanos = System.nanoTime()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext SpeedTestResult(
                        endpoint = parsed.toString(),
                        errorMessage = "HTTP ${response.code}: speed test server rejected request."
                    )
                }
                val stream = response.body?.byteStream()
                    ?: return@withContext SpeedTestResult(
                        endpoint = parsed.toString(),
                        errorMessage = "Empty response body from speed test server."
                    )

                val buffer = ByteArray(16 * 1024)
                var totalRead = 0L
                while (totalRead < maxBytes) {
                    currentCoroutineContext().ensureActive()
                    val read = stream.read(buffer)
                    if (read == -1) break
                    totalRead += read
                }

                val durationMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                val bits = totalRead.toDouble() * 8.0
                val seconds = durationMs.toDouble() / 1000.0
                val mbps = (bits / seconds) / 1_000_000.0

                SpeedTestResult(
                    endpoint = parsed.toString(),
                    bytesDownloaded = totalRead,
                    durationMs = durationMs,
                    mbps = mbps
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            SpeedTestResult(
                endpoint = parsed.toString(),
                errorMessage = e.message ?: "Speed test failed."
            )
        }
    }
}
