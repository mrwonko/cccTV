package de.stefanmedack.ccctv.link

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import fi.iki.elonen.NanoHTTPD
import retrofit2.HttpException
import timber.log.Timber

/** Lets paired devices in the local network open talks or add them to the watchlist, see docs/link-api.md */
class LinkServer(port: Int, private val pairing: Pairing, private val listener: Listener) : NanoHTTPD(port) {

    /** Called on background threads */
    interface Listener {
        /** Opens the talk with the given slug and returns its title */
        fun openTalk(slug: String): String
        /** Adds the talk with the given slug to the watchlist and returns its title */
        fun addToWatchlist(slug: String): String
        fun showPairingCode(deviceName: String, code: String)
        fun hidePairingCode()
    }

    init {
        setServerSocketFactory { NoLookupServerSocket() }
    }

    override fun serve(session: IHTTPSession): Response = try {
        // Browsers always add an origin to these requests. No website should be able to control the TV.
        if (session.headers.containsKey("origin")) throw RequestException(Response.Status.FORBIDDEN, "Not available for websites")

        val handler: (IHTTPSession) -> JsonObject = when (session.uri) {
            "/v1/pair" -> ::startPairing
            "/v1/pair/confirm" -> ::confirmPairing
            "/v1/open" -> { request -> handleTalk(request, listener::openTalk) }
            "/v1/watch-later" -> { request -> handleTalk(request, listener::addToWatchlist) }
            else -> throw RequestException(Response.Status.NOT_FOUND, "Unknown path")
        }
        if (session.method != Method.POST) throw RequestException(Response.Status.METHOD_NOT_ALLOWED, "Use POST")
        respond(Response.Status.OK, handler(session))
    } catch (e: RequestException) {
        respond(e.status, json("error", e.message))
    } catch (e: Exception) {
        Timber.w(e, "Could not handle a request to ${session.uri}")
        respond(Response.Status.INTERNAL_ERROR, json("error", "Unexpected error: ${e.message}"))
    }

    private fun startPairing(session: IHTTPSession): JsonObject {
        val name = readString(session, "name").filterNot { it.isISOControl() }.trim().take(MAX_NAME_LENGTH)
        if (name.isEmpty()) throw RequestException(Response.Status.BAD_REQUEST, "The name is empty")
        val code = pairing.start(name) ?: throw RequestException(Response.Status.CONFLICT, "Another device is pairing right now")
        listener.showPairingCode(name, code)
        return JsonObject()
    }

    private fun confirmPairing(session: IHTTPSession): JsonObject {
        val token = pairing.confirm(readString(session, "code"))
        if (!pairing.isActive()) listener.hidePairingCode()
        return json("token", token ?: throw RequestException(Response.Status.FORBIDDEN, "The code is wrong or not valid anymore"))
    }

    /** @param action gets the slug of the talk and returns its title */
    private fun handleTalk(session: IHTTPSession, action: (String) -> String): JsonObject {
        val token = session.headers["authorization"]?.removePrefix("Bearer ")
        if (token == null || !pairing.isPaired(token)) throw RequestException(Response.Status.UNAUTHORIZED, "This device is not paired")

        val slug = talkSlugFromLink(readString(session, "url"))
                ?: throw RequestException(Response.Status.BAD_REQUEST, "Not a link to a talk on media.ccc.de")
        return try {
            json("title", action(slug))
        } catch (e: Exception) {
            Timber.w(e, "Could not handle the received link")
            if (e is HttpException && e.code() == 404) {
                throw RequestException(Response.Status.NOT_FOUND, "This talk does not exist on media.ccc.de")
            }
            throw RequestException(Response.Status.INTERNAL_ERROR, "The TV could not load this talk: ${e.message}")
        }
    }

    private fun readString(session: IHTTPSession, key: String): String {
        val length = session.headers["content-length"]?.toIntOrNull() ?: 0
        if (length !in 1..MAX_BODY_BYTES) throw RequestException(Response.Status.BAD_REQUEST, "Missing or too large body")

        val body = ByteArray(length)
        var read = 0
        while (read < length) {
            val count = session.inputStream.read(body, read, length - read)
            if (count < 0) throw RequestException(Response.Status.BAD_REQUEST, "Incomplete body")
            read += count
        }
        return try {
            JsonParser().parse(String(body)).asJsonObject.getAsJsonPrimitive(key).asString
        } catch (e: RuntimeException) { // Gson throws various ones, depending on what is wrong
            throw RequestException(Response.Status.BAD_REQUEST, "Expected a JSON object with the key $key")
        }
    }

    private fun json(key: String, value: String?) = JsonObject().apply { addProperty(key, value) }

    private fun respond(status: Response.Status, body: JsonObject): Response =
            newFixedLengthResponse(status, "application/json; charset=utf-8", body.toString()).apply {
                // a body which was not read would otherwise be mistaken for the next request
                if (status != Response.Status.OK) addHeader("Connection", "close")
            }

    private class RequestException(val status: Response.Status, message: String) : Exception(message)

    companion object {
        private const val MAX_BODY_BYTES = 4096
        private const val MAX_NAME_LENGTH = 40
    }

}
