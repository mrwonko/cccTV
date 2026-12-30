package de.stefanmedack.ccctv.link

import org.amshove.kluent.shouldEqual
import org.amshove.kluent.shouldNotEqual
import org.junit.Test

class MemoryTokenStore : Pairing.TokenStore {
    val stored = mutableSetOf<String>()
    override fun getHashes() = stored
    override fun addHash(hash: String) {
        stored.add(hash)
    }
}

@Suppress("IllegalIdentifier")
class PairingTest {

    private var time = 0L
    private val store = MemoryTokenStore()
    private val pairing = Pairing(store) { time }

    private fun wrong(code: String) = if (code == "000000") "000001" else "000000"

    @Test
    fun `the right code returns a token once`() {
        val code = pairing.start()!!
        Regex("[0-9]{6}").matches(code) shouldEqual true

        val token = pairing.confirm(code)!!
        pairing.isPaired(token) shouldEqual true
        pairing.isPaired("") shouldEqual false
        pairing.isPaired(store.stored.single()) shouldEqual false

        pairing.confirm(code) shouldEqual null
    }

    @Test
    fun `tokens stay valid when pairing another device`() {
        val first = pairing.confirm(pairing.start()!!)!!
        val second = pairing.confirm(pairing.start()!!)!!
        first shouldNotEqual second
        pairing.isPaired(first) shouldEqual true
        pairing.isPaired(second) shouldEqual true
    }

    @Test
    fun `a code is invalid after too many wrong attempts`() {
        val code = pairing.start()!!
        repeat(Pairing.MAX_ATTEMPTS - 1) { pairing.confirm(wrong(code)) shouldEqual null }
        pairing.isActive() shouldEqual true
        pairing.confirm(wrong(code)) shouldEqual null
        pairing.confirm(code) shouldEqual null
    }

    @Test
    fun `a code expires`() {
        val code = pairing.start()!!
        time += Pairing.CODE_LIFETIME_MS
        pairing.confirm(code) shouldEqual null
    }

    @Test
    fun `there is only one code at a time`() {
        pairing.start()!!
        pairing.start() shouldEqual null
        pairing.cancel()
        pairing.start() shouldNotEqual null
    }

    @Test
    fun `nothing can be confirmed without a code`() {
        pairing.confirm("") shouldEqual null
        pairing.confirm("000000") shouldEqual null
    }

}
