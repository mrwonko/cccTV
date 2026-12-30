package de.stefanmedack.ccctv.util

import android.support.annotation.StringRes
import com.google.android.exoplayer2.upstream.HttpDataSource
import de.stefanmedack.ccctv.R
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Finds the text which explains an error to the user. */
@StringRes
fun errorMessageRes(error: Throwable?): Int = generateSequence(error) { it.cause }
        .mapNotNull {
            when (it) {
                is HttpException -> httpErrorMessageRes(it.code())
                is HttpDataSource.InvalidResponseCodeException -> httpErrorMessageRes(it.responseCode)
                is SocketTimeoutException -> R.string.error_timeout
                is UnknownHostException, is ConnectException, is NoRouteToHostException -> R.string.error_no_connection
                else -> null
            }
        }
        .firstOrNull() ?: R.string.error_generic

@StringRes
private fun httpErrorMessageRes(code: Int): Int = when {
    code == 404 || code == 410 -> R.string.error_not_found
    code == 429 || code >= 500 -> R.string.error_server_busy
    else -> R.string.error_generic
}

/** HTTP status code and response body of an error, or null if it was not caused by an HTTP response. */
fun errorDetails(error: Throwable?): String? = generateSequence(error) { it.cause }
        .mapNotNull {
            when (it) {
                is HttpException -> "HTTP ${it.code()}\n${it.readBody()}".trim()
                // ExoPlayer does not provide the response body
                is HttpDataSource.InvalidResponseCodeException -> "HTTP ${it.responseCode}"
                else -> null
            }
        }
        .firstOrNull()

// reads a copy, because the same error might be shown more than once
private fun HttpException.readBody(): String = try {
    response().errorBody()?.source()?.let {
        it.request(MAX_BODY_BYTES)
        it.buffer().clone().readUtf8().htmlToText().take(MAX_BODY_CHARS)
    } ?: EMPTY_STRING
} catch (e: IOException) {
    EMPTY_STRING
}

private fun String.htmlToText(): String = this
        .replace(Regex("(?is)<(head|style|script)\\b.*?</\\1>"), " ")
        .replace(Regex("(?s)<[^>]+>"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private const val MAX_BODY_BYTES = 16 * 1024L
private const val MAX_BODY_CHARS = 400
