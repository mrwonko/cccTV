package de.stefanmedack.ccctv.util

import de.stefanmedack.ccctv.R
import okhttp3.ResponseBody
import org.amshove.kluent.shouldEqual
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@Suppress("IllegalIdentifier")
class ErrorMessagesTest {

    private fun httpError(code: Int, body: String = "") = HttpException(Response.error<Any>(code, ResponseBody.create(null, body)))

    @Test
    fun `http errors are explained by their status code`() {
        errorMessageRes(httpError(503)) shouldEqual R.string.error_server_busy
        errorMessageRes(httpError(404)) shouldEqual R.string.error_not_found
        errorMessageRes(httpError(400)) shouldEqual R.string.error_generic
    }

    @Test
    fun `wrapped network errors are recognized`() {
        errorMessageRes(RuntimeException(SocketTimeoutException())) shouldEqual R.string.error_timeout
        errorMessageRes(RuntimeException(UnknownHostException())) shouldEqual R.string.error_no_connection
    }

    @Test
    fun `unknown and missing errors use the generic message`() {
        errorMessageRes(IllegalStateException()) shouldEqual R.string.error_generic
        errorMessageRes(null) shouldEqual R.string.error_generic
    }

    @Test
    fun `details contain status code and readable body, even when read twice`() {
        val error = httpError(503, "<html>\r\n<head><title>503</title></head>\r\n<body><h1>503 Unavailable</h1><hr>nginx</body></html>")

        errorDetails(error) shouldEqual "HTTP 503\n503 Unavailable nginx"
        errorDetails(RuntimeException(error)) shouldEqual "HTTP 503\n503 Unavailable nginx"
        errorDetails(httpError(400, "{\"error\": \"nope\"}")) shouldEqual "HTTP 400\n{\"error\": \"nope\"}"
    }

    @Test
    fun `there are no details without an http response`() {
        errorDetails(SocketTimeoutException()) shouldEqual null
    }
}
