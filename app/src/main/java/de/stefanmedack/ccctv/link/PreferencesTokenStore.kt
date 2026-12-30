package de.stefanmedack.ccctv.link

import android.content.Context
import de.stefanmedack.ccctv.di.Scopes.ApplicationContext
import io.reactivex.Flowable
import io.reactivex.processors.BehaviorProcessor
import javax.inject.Inject
import javax.inject.Singleton

/** @param name null for devices which were paired before names were stored */
data class PairedDevice(val tokenHash: String, val name: String?)

@Singleton
class PreferencesTokenStore @Inject constructor(@ApplicationContext context: Context) : Pairing.TokenStore {

    private val preferences = context.getSharedPreferences("paired_devices", Context.MODE_PRIVATE)

    private val devicesProcessor = BehaviorProcessor.createDefault(load())

    val devices: Flowable<List<PairedDevice>> = devicesProcessor.onBackpressureLatest()

    override fun getHashes(): Set<String> = preferences.getStringSet(KEY_HASHES, setOf())!!

    @Synchronized
    override fun add(hash: String, deviceName: String) {
        preferences.edit()
                .putStringSet(KEY_HASHES, getHashes() + hash)
                .putString(nameKey(hash), deviceName)
                .apply()
        devicesProcessor.onNext(load())
    }

    @Synchronized
    fun remove(device: PairedDevice) {
        preferences.edit()
                .putStringSet(KEY_HASHES, getHashes() - device.tokenHash)
                .remove(nameKey(device.tokenHash))
                .apply()
        devicesProcessor.onNext(load())
    }

    private fun load() = getHashes()
            .map { PairedDevice(it, preferences.getString(nameKey(it), null)) }
            .sortedWith(compareBy({ it.name }, { it.tokenHash }))

    private fun nameKey(hash: String) = "name:$hash"

    companion object {
        private const val KEY_HASHES = "token_hashes"
    }

}
