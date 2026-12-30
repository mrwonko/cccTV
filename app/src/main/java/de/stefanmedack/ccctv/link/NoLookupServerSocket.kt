package de.stefanmedack.ccctv.link

import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * NanoHTTPD asks for the host name of every client before it handles a request. If the router does not know the client,
 * that takes 30 seconds, so this uses the IP address as name instead of looking it up.
 */
class NoLookupServerSocket : ServerSocket() {

    override fun accept(): Socket = NoLookupSocket().also { implAccept(it) }

    private class NoLookupSocket : Socket() {
        override fun getInetAddress(): InetAddress? = super.getInetAddress()?.let {
            InetAddress.getByAddress(it.hostAddress, it.address)
        }
    }

}
