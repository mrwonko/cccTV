package de.stefanmedack.ccctv.util

import com.squareup.moshi.FromJson
import com.squareup.moshi.ToJson
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeParseException
import timber.log.Timber

/**
 * Reads the date of values with and without a time, like "2026-12-30" and "2026-12-30T00:00:00.000+01:00".
 *
 * The API used to send the former and now sends the latter, which the adapter of the c3media library silently turns into null.
 */
class ReleaseDateAdapter {

    @FromJson
    fun fromJson(text: String?): LocalDate? = try {
        text?.let { LocalDate.parse(it.substringBefore('T')) }
    } catch (e: DateTimeParseException) {
        Timber.w(e, "Unknown date format")
        null
    }

    @ToJson
    fun toJson(date: LocalDate?): String? = date?.toString()

}
