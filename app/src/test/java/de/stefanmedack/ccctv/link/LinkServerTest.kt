package de.stefanmedack.ccctv.link

import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.ResponseBody
import org.amshove.kluent.shouldEqual
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@Suppress("IllegalIdentifier")
class LinkServerTest {

    private val openedSlugs = mutableListOf<String>()
    private val watchlistSlugs = mutableListOf<String>()
    private var shownCode: String? = null
    private var shownName: String? = null
    private var failure: Exception? = null

    private val pairing = Pairing(MemoryTokenStore()) { 0 }
    private val token = pairing.confirm(pairing.start("Phone")!!)!!

    private val server = LinkServer(0, pairing, object : LinkServer.Listener {
        override fun openTalk(slug: String): String {
            failure?.let { throw it }
            openedSlugs.add(slug)
            return "Title with \"quotes\" & ümlauts"
        }

        override fun addToWatchlist(slug: String): String {
            watchlistSlugs.add(slug)
            return "Title"
        }

        override fun showPairingCode(deviceName: String, code: String) {
            shownName = deviceName
            shownCode = code
        }

        override fun hidePairingCode() {
            shownCode = null
        }
    })

    private val client = OkHttpClient()

    @Before
    fun setup() = server.start()

    @After
    fun tearDown() = server.stop()

    private fun send(body: String?, path: String = "/v1/open", origin: String? = null, auth: String? = "Bearer $token"): Pair<Int, String> {
        val request = Request.Builder().url("http://127.0.0.1:${server.listeningPort}$path").apply {
            if (body != null) post(RequestBody.create(MediaType.parse("application/json"), body))
            if (auth != null) header("Authorization", auth)
            if (origin != null) header("Origin", origin)
        }.build()
        return client.newCall(request).execute().use { it.code() to it.body()!!.string() }
    }

    private val validBody = """{"url":"https://media.ccc.de/v/some-talk"}"""

    @Test
    fun `a link to a talk is opened`() {
        send(validBody) shouldEqual (200 to """{"title":"Title with \"quotes\" & ümlauts"}""")
        openedSlugs shouldEqual listOf("some-talk")
    }

    @Test
    fun `a talk is added to the watchlist without opening it`() {
        send(validBody, path = "/v1/watch-later", auth = null).first shouldEqual 401
        watchlistSlugs shouldEqual listOf<String>()

        send(validBody, path = "/v1/watch-later") shouldEqual (200 to """{"title":"Title"}""")
        watchlistSlugs shouldEqual listOf("some-talk")
        openedSlugs shouldEqual listOf<String>()
    }

    @Test
    fun `invalid requests are rejected`() {
        send("""{"url":"https://example.org/v/some-talk"}""").first shouldEqual 400
        send("""{"link":"https://media.ccc.de/v/some-talk"}""").first shouldEqual 400
        send("[]").first shouldEqual 400
        send("not json {").first shouldEqual 400
        send("").first shouldEqual 400
        send(""" {"url":"${"a".repeat(5000)}"}""").first shouldEqual 400
        send(body = null).first shouldEqual 405
        send(validBody, path = "/").first shouldEqual 404
        openedSlugs shouldEqual listOf<String>()
    }

    @Test
    fun `requests from websites are rejected`() {
        send(validBody, origin = "https://example.org").first shouldEqual 403
        openedSlugs shouldEqual listOf<String>()
    }

    @Test
    fun `problems with loading the talk are reported`() {
        failure = HttpException(Response.error<Any>(404, ResponseBody.create(null, "")))
        send(validBody).first shouldEqual 404
        failure = IOException("timeout")
        send(validBody) shouldEqual (500 to """{"error":"The TV could not load this talk: timeout"}""")
    }

    @Test
    fun `links from devices without a valid token are rejected`() {
        listOf(null, "", "Bearer ", "Bearer 123", token.dropLast(1)).forEach { send(validBody, auth = it).first shouldEqual 401 }
        openedSlugs shouldEqual listOf<String>()
    }

    @Test
    fun `a device can pair with the shown code and open links afterwards`() {
        send("""{"name":" My\nPhone "}""", path = "/v1/pair", auth = null) shouldEqual (200 to "{}")
        shownName shouldEqual "MyPhone"
        val code = shownCode!!

        send("""{"name":"Other"}""", path = "/v1/pair", auth = null).first shouldEqual 409
        send("""{"code":"x"}""", path = "/v1/pair/confirm", auth = null).first shouldEqual 403
        shownCode shouldEqual code

        val (status, body) = send("""{"code":"$code"}""", path = "/v1/pair/confirm", auth = null)
        status shouldEqual 200
        shownCode shouldEqual null
        val newToken = Regex(""""token":"([0-9a-f]{64})"""").find(body)!!.groupValues[1]
        send(validBody, auth = "Bearer $newToken").first shouldEqual 200
    }

    @Test
    fun `websites can not start pairing`() {
        send("""{"name":"Website"}""", path = "/v1/pair", origin = "https://example.org", auth = null).first shouldEqual 403
        shownCode shouldEqual null
    }

}
