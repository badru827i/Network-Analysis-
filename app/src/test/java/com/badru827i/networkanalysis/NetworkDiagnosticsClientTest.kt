package com.badru827i.networkanalysis

import com.badru827i.networkanalysis.data.network.NetworkDiagnosticsClient
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class NetworkDiagnosticsClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: NetworkDiagnosticsClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = NetworkDiagnosticsClient()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun sanitizeHost_stripsSchemePortAndPath() {
        assertEquals("example.com", client.sanitizeHost("https://example.com:8443/api/v1?x=1"))
        assertEquals("1.1.1.1", client.sanitizeHost("  1.1.1.1  "))
    }

    @Test
    fun runHttpProbe_successResponse_capturesStatusAndHeaders() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Server", "MockNet/3.0")
                .setBody("ok")
        )

        val result = client.runHttpProbe(server.url("/health").toString(), timeoutSeconds = 5)
        assertNull(result.errorMessage)
        assertEquals(200, result.statusCode)
        assertEquals("MockNet/3.0", result.serverHeader)
        assertTrue(result.latencyMs >= 0L)
    }

    @Test
    fun runHttpProbe_serverError_stillReportsStatusCode() = runTest {
        server.enqueue(MockResponse().setResponseCode(503).setBody("down"))
        val result = client.runHttpProbe(server.url("/status").toString(), timeoutSeconds = 5)
        assertNull(result.errorMessage)
        assertEquals(503, result.statusCode)
    }

    @Test
    fun runHttpProbe_timeout_classifiesError() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBodyDelay(5, TimeUnit.SECONDS)
                .setBody("slow")
        )
        val result = client.runHttpProbe(server.url("/slow").toString(), timeoutSeconds = 1)
        assertNotNull(result.errorMessage)
        assertEquals("TIMEOUT", result.errorType)
    }

    @Test
    fun runHttpProbe_invalidUrl_returnsInvalidUrlError() = runTest {
        val result = client.runHttpProbe("not a valid url :::://", timeoutSeconds = 3)
        assertEquals("INVALID_URL", result.errorType)
        assertNotNull(result.errorMessage)
    }
}
