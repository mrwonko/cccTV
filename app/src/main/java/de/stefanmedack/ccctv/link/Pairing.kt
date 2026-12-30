package de.stefanmedack.ccctv.link

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

/**
 * Exchanges a short code, which is only visible on the TV, for a permanent token.
 *
 * There is only one code at a time. It is invalid after its first use, too many wrong attempts or [CODE_LIFETIME_MS].
 */
class Pairing(private val tokenStore: TokenStore, private val currentTimeMs: () -> Long) {

    interface TokenStore {
        fun getHashes(): Set<String>
        fun add(hash: String, deviceName: String)
    }

    private class ActiveCode(val deviceName: String, val code: String, val expiresAtMs: Long, var attemptsLeft: Int = MAX_ATTEMPTS)

    private val random = SecureRandom()
    private var activeCode: ActiveCode? = null
        get() = field?.takeIf { currentTimeMs() < it.expiresAtMs }

    /** Returns the code to show on the TV, or null if another device is pairing right now */
    @Synchronized
    fun start(deviceName: String): String? {
        if (activeCode != null) return null
        val code = "%06d".format(Locale.ROOT, random.nextInt(1000000))
        activeCode = ActiveCode(deviceName, code, currentTimeMs() + CODE_LIFETIME_MS)
        return code
    }

    @Synchronized
    fun cancel() {
        activeCode = null
    }

    @Synchronized
    fun isActive() = activeCode != null

    /** Returns the token for the device, or null if the code is wrong or not valid anymore */
    @Synchronized
    fun confirm(code: String): String? {
        val active = activeCode ?: return null
        if (!isEqual(active.code, code)) {
            if (--active.attemptsLeft == 0) cancel()
            return null
        }
        cancel()
        val token = ByteArray(32).also { random.nextBytes(it) }.toHex()
        tokenStore.add(hash(token), active.deviceName)
        return token
    }

    fun isPaired(token: String): Boolean = hash(token).let { hash -> tokenStore.getHashes().any { isEqual(it, hash) } }

    private fun hash(token: String) = MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).toHex()

    private fun isEqual(a: String, b: String) = MessageDigest.isEqual(a.toByteArray(), b.toByteArray())

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(Locale.ROOT, it) }

    companion object {
        const val CODE_LIFETIME_MS = 2 * 60 * 1000L
        const val MAX_ATTEMPTS = 5
    }

}
