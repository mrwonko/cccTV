package de.mrwonko.send_to_ccctv

import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

/** The TV has answered with an error. The message comes from the TV. */
class TvException(val status: Int, message: String) : IOException(message)

/** Client for docs/link-api.md of cccTV. All functions block. */
class TvClient(private val host: String, private val port: Int) {

    /** Makes the TV show a code */
    fun startPairing(deviceName: String) {
        post("/v1/pair", JSONObject().put("name", deviceName))
    }

    /** Returns the token for [open] and [watchLater] */
    fun confirmPairing(code: String): String =
        post("/v1/pair/confirm", JSONObject().put("code", code)).getString("token")

    /** Returns the title of the talk */
    fun open(link: String, token: String): String =
        post("/v1/open", JSONObject().put("url", link), token).getString("title")

    /** Adds the talk to the watchlist and returns its title */
    fun watchLater(link: String, token: String): String =
        post("/v1/watch-later", JSONObject().put("url", link), token).getString("title")

    private fun post(path: String, body: JSONObject, token: String? = null): JSONObject {
        val connection = URI("http", null, host, port, path, null, null).toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 30_000 // the TV has to ask media.ccc.de
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            val status = connection.responseCode
            val stream = if (status == 200) connection.inputStream else connection.errorStream
            val text = stream?.use { it.readBytes().decodeToString() }.orEmpty()
            val json = try {
                JSONObject(text)
            } catch (_: JSONException) {
                throw TvException(status, "HTTP $status: ${text.take(200)}")
            }
            if (status != 200) throw TvException(status, json.optString("error", "HTTP $status"))
            return json
        } finally {
            connection.disconnect()
        }
    }
}
