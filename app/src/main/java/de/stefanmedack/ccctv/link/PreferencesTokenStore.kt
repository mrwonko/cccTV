package de.stefanmedack.ccctv.link

import android.content.Context
import de.stefanmedack.ccctv.di.Scopes.ApplicationContext
import javax.inject.Inject

class PreferencesTokenStore @Inject constructor(@ApplicationContext context: Context) : Pairing.TokenStore {

    private val preferences = context.getSharedPreferences("paired_devices", Context.MODE_PRIVATE)

    override fun getHashes(): Set<String> = preferences.getStringSet(KEY_HASHES, setOf())!!

    override fun addHash(hash: String) = preferences.edit().putStringSet(KEY_HASHES, getHashes() + hash).apply()

    companion object {
        private const val KEY_HASHES = "token_hashes"
    }

}
