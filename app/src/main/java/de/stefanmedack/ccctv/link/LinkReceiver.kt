package de.stefanmedack.ccctv.link

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import de.stefanmedack.ccctv.repository.EventRepository
import de.stefanmedack.ccctv.ui.detail.DetailActivity
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Runs a [LinkServer] and announces it in the local network, but only as long as the app is visible */
@Singleton
class LinkReceiver @Inject constructor(
        private val eventRepository: EventRepository,
        tokenStore: PreferencesTokenStore
) : Application.ActivityLifecycleCallbacks, LinkServer.Listener {

    private val pairing = Pairing(tokenStore, SystemClock::elapsedRealtime)
    private var pairingDialog: PairingDialog? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    private val visibleActivities = mutableListOf<Activity>()
    private var server: LinkServer? = null
    private var announcement: NsdManager.RegistrationListener? = null

    override fun onActivityStarted(activity: Activity) {
        visibleActivities.add(activity)
        if (server == null) start(activity.applicationContext)
    }

    override fun onActivityStopped(activity: Activity) {
        visibleActivities.remove(activity)
        if (pairingDialog?.activity === activity) pairingDialog?.dismiss()
        if (visibleActivities.isEmpty()) stop(activity.applicationContext)
    }

    private fun start(context: Context) {
        server = startServer(PREFERRED_PORT) ?: startServer(ANY_PORT)
        server?.let { announce(context, it.listeningPort) }
    }

    private fun startServer(port: Int): LinkServer? = try {
        LinkServer(port, pairing, this).apply { start() }
    } catch (e: IOException) {
        Timber.w(e, "Could not listen for links on port $port")
        null
    }

    private fun stop(context: Context) {
        announcement?.let { nsdManager(context).unregisterService(it) }
        announcement = null
        server?.stop()
        server = null
    }

    override fun openTalk(slug: String): String {
        val event = eventRepository.getEventBySlug(slug).blockingGet()
        mainHandler.post {
            visibleActivities.lastOrNull()?.let { DetailActivity.start(it, event) }
        }
        return event.title
    }

    override fun addToWatchlist(slug: String): String = eventRepository.addToWatchlist(slug).blockingGet().title

    override fun showPairingCode(deviceName: String, code: String) {
        mainHandler.post {
            val activity = visibleActivities.lastOrNull()
            if (activity == null) {
                pairing.cancel()
            } else {
                pairingDialog?.dismiss()
                pairingDialog = PairingDialog(activity, deviceName, code, onDismiss = {
                    pairing.cancel()
                    pairingDialog = null
                })
            }
        }
    }

    override fun hidePairingCode() {
        mainHandler.post { pairingDialog?.dismiss() }
    }

    private fun announce(context: Context, port: Int) {
        val service = NsdServiceInfo().apply {
            serviceName = deviceName(context)
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        announcement = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) = Timber.d("Listening for links as ${info.serviceName}")
            override fun onServiceUnregistered(info: NsdServiceInfo) {}
            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                Timber.w("Could not announce the link receiver, error $errorCode")
                val failed = this
                mainHandler.post { if (announcement === failed) announcement = null }
            }
        }.also { nsdManager(context).registerService(service, NsdManager.PROTOCOL_DNS_SD, it) }
    }

    private fun nsdManager(context: Context) = context.getSystemService(Context.NSD_SERVICE) as NsdManager

    private fun deviceName(context: Context): String =
            Settings.Global.getString(context.contentResolver, "device_name")?.takeIf { it.isNotBlank() } ?: Build.MODEL

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle?) {}
    override fun onActivityDestroyed(activity: Activity) {}

    companion object {
        const val SERVICE_TYPE = "_ccctv._tcp"
        private const val PREFERRED_PORT = 22342
        private const val ANY_PORT = 0
    }

}
