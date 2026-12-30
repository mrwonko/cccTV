package de.stefanmedack.ccctv.persistence

import android.content.Context
import de.stefanmedack.ccctv.di.Scopes.ApplicationContext
import io.reactivex.Flowable
import io.reactivex.processors.BehaviorProcessor
import javax.inject.Inject
import javax.inject.Singleton

/** Remembers which event was opened last, no matter how much of it was watched */
@Singleton
class LastOpenedEvent @Inject constructor(@ApplicationContext context: Context) {

    private val preferences = context.getSharedPreferences("last_opened", Context.MODE_PRIVATE)

    private val processor = BehaviorProcessor.createDefault(preferences.getString(KEY_EVENT_ID, "")!!)

    /** Empty if there is none */
    val id: Flowable<String> = processor.onBackpressureLatest()

    fun set(eventId: String) {
        preferences.edit().putString(KEY_EVENT_ID, eventId).apply()
        processor.onNext(eventId)
    }

    companion object {
        private const val KEY_EVENT_ID = "event_id"
    }

}
