package de.stefanmedack.ccctv.link

import org.amshove.kluent.shouldEqual
import org.junit.Test
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

@Suppress("IllegalIdentifier")
class NoLookupServerSocketTest {

    @Test
    fun `the name of a client is its address`() {
        val loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        NoLookupServerSocket().use { server ->
            server.bind(InetSocketAddress(loopback, 0))
            Socket(loopback, server.localPort).use {
                // a lookup would return "localhost"
                server.accept().use { it.inetAddress.hostName shouldEqual "127.0.0.1" }
            }
        }
    }

}
