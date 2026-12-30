package de.mrwonko.send_to_ccctv

import android.content.Context

/** Remembers the tokens of all paired TVs and which of them was used last */
class PairedTvs(context: Context) {

    private val preferences = context.getSharedPreferences("paired_tvs", Context.MODE_PRIVATE)

    var lastUsed: String?
        get() = preferences.getString("last_used", null)
        set(name) = preferences.edit().putString("last_used", name).apply()

    fun token(name: String): String? = preferences.getString("token:$name", null)

    fun setToken(name: String, token: String?) = preferences.edit().putString("token:$name", token).apply()
}
