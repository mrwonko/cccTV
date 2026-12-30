package de.mrwonko.send_to_ccctv

import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.net.InetAddress
import java.net.InetSocketAddress

class TvClientTest {

    private var response = 200 to "{}"
    private val requests = mutableListOf<String>()

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/") { exchange ->
            val body = exchange.requestBody.readBytes().decodeToString()
            requests += "${exchange.requestMethod} ${exchange.requestURI} ${exchange.requestHeaders.getFirst("Authorization")} $body"
            val bytes = response.second.toByteArray()
            exchange.sendResponseHeaders(response.first, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        start()
    }

    private val client = TvClient("127.0.0.1", server.address.port)

    @After
    fun tearDown() = server.stop(0)

    @Test
    fun `follows the protocol`() {
        client.startPairing("Phone")
        response = 200 to """{"token":"abc"}"""
        assertEquals("abc", client.confirmPairing("012345"))
        response = 200 to """{"title":"Vorträge"}"""
        assertEquals("Vorträge", client.open("https://x", "abc"))
        assertEquals("Vorträge", client.watchLater("https://x", "abc"))

        assertEquals("""POST /v1/pair null {"name":"Phone"}""", requests[0])
        assertEquals("""POST /v1/pair/confirm null {"code":"012345"}""", requests[1])
        assertEquals("POST /v1/open Bearer abc", requests[2].substringBefore(" {"))
        assertEquals("POST /v1/watch-later Bearer abc", requests[3].substringBefore(" {"))
    }

    @Test
    fun `reports errors of the TV`() {
        response = 401 to """{"error":"This device is not paired"}"""
        val error = assertThrows(TvException::class.java) { client.open("https://x", "abc") }
        assertEquals(401, error.status)
        assertEquals("This device is not paired", error.message)

        response = 502 to "<html>"
        assertEquals("HTTP 502: <html>", assertThrows(TvException::class.java) { client.startPairing("Phone") }.message)
    }
}
