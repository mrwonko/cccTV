package de.stefanmedack.ccctv.repository

import android.arch.persistence.room.EmptyResultSetException
import android.database.sqlite.SQLiteException
import de.stefanmedack.ccctv.persistence.LastOpenedEvent
import de.stefanmedack.ccctv.persistence.daos.BookmarkDao
import de.stefanmedack.ccctv.persistence.daos.EventDao
import de.stefanmedack.ccctv.persistence.daos.PlayPositionDao
import de.stefanmedack.ccctv.persistence.entities.Bookmark
import de.stefanmedack.ccctv.persistence.entities.Event
import de.stefanmedack.ccctv.persistence.entities.PlayPosition
import de.stefanmedack.ccctv.persistence.toEntity
import de.stefanmedack.ccctv.util.EMPTY_STRING
import de.stefanmedack.ccctv.util.MAX_PARALLEL_REQUESTS
import de.stefanmedack.ccctv.util.applySchedulers
import info.metadude.kotlin.library.c3media.RxC3MediaService
import io.reactivex.Completable
import io.reactivex.Flowable
import io.reactivex.Single
import io.reactivex.rxkotlin.Flowables
import io.reactivex.rxkotlin.toFlowable
import io.reactivex.schedulers.Schedulers
import org.threeten.bp.OffsetDateTime
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import info.metadude.kotlin.library.c3media.models.Event as EventRemote

@Singleton
class EventRepository @Inject constructor(
        private val mediaService: RxC3MediaService,
        private val eventDao: EventDao,
        private val bookmarkDao: BookmarkDao,
        private val playPositionDao: PlayPositionDao,
        private val lastOpenedEvent: LastOpenedEvent,
        private val conferenceRepository: ConferenceRepository
) {
    fun getEvent(id: String): Flowable<Event> = eventDao.getEventById(id)
            .onErrorResumeNext(
                    mediaService.getEvent(id)
                            .applySchedulers()
                            .map { it.toEntity(EMPTY_STRING)!! }
            ).toFlowable()

    /** The slug is the last part of the link to an event on the website */
    fun getEventBySlug(slug: String): Single<Event> = mediaService.getEvent(slug)
            .subscribeOn(Schedulers.io())
            .map { it.toEntity()!! }
            .doOnSuccess {
                try {
                    eventDao.insert(it)
                } catch (e: SQLiteException) {
                    Timber.w(e, "Could not store an event yet, its conference is probably unknown")
                }
            }

    /** Also stores the event and its conference if necessary, because the watchlist can only contain known events */
    fun addToWatchlist(slug: String): Single<Event> = getEventBySlug(slug)
            .flatMap { conferenceRepository.fetchIfUnknown(it.conferenceAcronym).andThen(Single.just(it)) }
            .doOnSuccess {
                eventDao.insert(it)
                bookmarkDao.insert(Bookmark(it.id))
            }

    /** The event and its conference are stored if necessary, because it could not be shown or get a play position otherwise */
    fun markAsOpened(eventId: String): Completable = eventDao.getEventById(eventId)
            .onErrorResumeNext(mediaService.getEvent(eventId)
                    .map { it.toEntity()!! }
                    .flatMap { conferenceRepository.fetchIfUnknown(it.conferenceAcronym).andThen(Single.just(it)) }
                    .doOnSuccess { eventDao.insert(it) })
            .doOnSuccess { lastOpenedEvent.set(eventId) }
            .toCompletable()
            .subscribeOn(Schedulers.io())

    fun getEvents(ids: List<String>): Flowable<List<Event>> = ids.toFlowable()
            .flatMap({ getEvent(it) }, MAX_PARALLEL_REQUESTS)
            .toList()
            .toFlowable()

    fun getRecentEvents(): Flowable<List<Event>> = eventDao.getRecentEvents()

    fun getPopularEvents(): Flowable<List<Event>> = eventDao.getPopularEvents()

    fun getPromotedEvents(): Flowable<List<Event>> = eventDao.getPromotedEvents()

    fun getTrendingEvents(): Flowable<List<Event>> = eventDao.getPopularEventsYoungerThan(OffsetDateTime.now().minusDays(90))

    // TODO change to Resource<Single<EventRemote>>
    fun getEventWithRecordings(id: String): Single<EventRemote> = mediaService.getEvent(id)
            .applySchedulers()

    fun getBookmarkedEvents(): Flowable<List<Event>> = bookmarkDao.getBookmarkedEvents()

    fun isBookmarked(eventId: String): Flowable<Boolean> = bookmarkDao.isBookmarked(eventId)

    fun changeBookmarkState(eventId: String, shouldBeBookmarked: Boolean): Completable =
            Completable.fromAction {
                if (shouldBeBookmarked) {
                    bookmarkDao.insert(Bookmark(eventId))
                } else {
                    bookmarkDao.delete(Bookmark(eventId))
                }
            }.applySchedulers()

    /** The event which was opened last, followed by all other events with a play position */
    fun getPlayedEvents(): Flowable<List<Event>> = Flowables.combineLatest(
            lastOpenedEvent.id.switchMap { eventDao.getEvents(listOf(it)) },
            playPositionDao.getPlayedEvents(),
            { lastOpened, played -> (lastOpened + played).distinctBy { it.id } })

    fun getPlayedSeconds(eventId: String): Single<Int> = playPositionDao.getPlaybackSeconds(eventId)
            .applySchedulers()
            .onErrorReturn { if (it is EmptyResultSetException) 0 else throw it }

    fun savePlayedSeconds(eventId: String, seconds: Int): Completable =
            Completable.fromAction {
                if (seconds > 0) {
                    playPositionDao.insert(PlayPosition(eventId, seconds))
                } else {
                    playPositionDao.delete(PlayPosition(eventId))
                }
            }.applySchedulers()

    fun deletePlayedSeconds(eventId: String): Completable =
            Completable.fromAction {
                playPositionDao.delete(PlayPosition(eventId))
            }.applySchedulers()

}