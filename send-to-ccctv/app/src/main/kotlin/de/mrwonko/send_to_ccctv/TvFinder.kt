package de.mrwonko.send_to_ccctv

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import java.net.Inet4Address
import java.net.InetAddress

data class Tv(val name: String, val host: String, val port: Int)

/** Searches the local network for TVs on which cccTV is open. Calls back on the main thread. */
class TvFinder(private val context: Context, private val onChange: (List<Tv>) -> Unit) {

    private val nsdManager = context.getSystemService(NsdManager::class.java)
    private val tvs = sortedMapOf<String, Tv>()
    private val resolvers = mutableMapOf<String, NsdManager.ServiceInfoCallback>()
    private var running = false

    private val discovery = object : NsdManager.DiscoveryListener {
        override fun onServiceFound(service: NsdServiceInfo) = onMain { resolve(service) }
        override fun onServiceLost(service: NsdServiceInfo) = onMain { forget(service.serviceName) }
        override fun onDiscoveryStarted(serviceType: String) {}
        override fun onDiscoveryStopped(serviceType: String) {}
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            Log.w(TAG, "Could not search for TVs, error $errorCode")
            onMain { running = false }
        }
    }

    fun start() {
        running = true
        nsdManager.discoverServices("_ccctv._tcp", NsdManager.PROTOCOL_DNS_SD, discovery)
    }

    fun stop() {
        if (!running) return
        running = false
        nsdManager.stopServiceDiscovery(discovery)
        resolvers.values.forEach(nsdManager::unregisterServiceInfoCallback)
        resolvers.clear()
    }

    private fun onMain(action: () -> Unit) = context.mainExecutor.execute { if (running) action() }

    private fun resolve(service: NsdServiceInfo) {
        val name = service.serviceName
        if (name in resolvers) return
        val callback = object : NsdManager.ServiceInfoCallback {
            override fun onServiceUpdated(info: NsdServiceInfo) {
                val host = bestAddress(info.hostAddresses) ?: return
                if (!running) return
                tvs[name] = Tv(name, host, info.port)
                onChange(tvs.values.toList())
            }

            override fun onServiceLost() {
                if (running) forget(name)
            }

            override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                Log.w(TAG, "Could not get the address of $name, error $errorCode")
                resolvers.remove(name)
            }

            override fun onServiceInfoCallbackUnregistered() {}
        }
        resolvers[name] = callback
        nsdManager.registerServiceInfoCallback(service, context.mainExecutor, callback)
    }

    // The callback stays registered, so that a TV which comes back is noticed
    private fun forget(name: String) {
        if (tvs.remove(name) != null) onChange(tvs.values.toList())
    }

    private companion object {
        const val TAG = "TvFinder"

        fun bestAddress(addresses: List<InetAddress>): String? =
            (addresses.firstOrNull { it is Inet4Address } ?: addresses.firstOrNull { !it.isLinkLocalAddress })?.hostAddress
    }
}
