package de.stefanmedack.ccctv.di.modules

import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import org.amshove.kluent.shouldEqual
import org.junit.Test
import org.threeten.bp.LocalDate

class C3MediaServiceTest {

    private fun serviceReturning(json: String) = createC3MediaService("https://example.org", OkHttpClient.Builder()
            .addInterceptor {
                Response.Builder()
                        .request(it.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(ResponseBody.create(MediaType.parse("application/json"), json))
                        .build()
            }
            .build())

    private fun parseLastRelease(value: String) =
            serviceReturning("""{"conferences":[{"acronym":"40c3","event_last_released_at":$value}]}""")
                    .getConferences().blockingGet().conferences!!.single()!!.eventLastReleasedAt

    @Test
    fun `release dates of conferences should be read with and without time`() {
        parseLastRelease("\"2026-12-30T00:00:00.000+01:00\"") shouldEqual LocalDate.of(2026, 12, 30)
        parseLastRelease("\"2026-12-30\"") shouldEqual LocalDate.of(2026, 12, 30)
    }

    @Test
    fun `missing and unknown release dates of conferences should be ignored`() {
        parseLastRelease("null") shouldEqual null
        parseLastRelease("\"yesterday\"") shouldEqual null
    }

    @Test
    fun `release dates of events should be read`() {
        serviceReturning("""{"guid":"1","release_date":"2026-12-27T00:00:00.000+01:00"}""")
                .getEvent("1").blockingGet().releaseDate shouldEqual LocalDate.of(2026, 12, 27)
    }

}
