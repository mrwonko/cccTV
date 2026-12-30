package de.stefanmedack.ccctv.repository

import com.squareup.moshi.JsonDataException
import de.stefanmedack.ccctv.model.Resource
import de.stefanmedack.ccctv.model.UpdateState
import de.stefanmedack.ccctv.persistence.daos.ConferenceDao
import de.stefanmedack.ccctv.persistence.daos.ConferenceUpdateDao
import de.stefanmedack.ccctv.persistence.daos.EventDao
import de.stefanmedack.ccctv.persistence.entities.ConferenceUpdate
import de.stefanmedack.ccctv.persistence.entities.ConferenceWithEvents
import de.stefanmedack.ccctv.persistence.toEntity
import de.stefanmedack.ccctv.util.MAX_PARALLEL_REQUESTS
import de.stefanmedack.ccctv.util.applySchedulers
import info.metadude.kotlin.library.c3media.RxC3MediaService
import io.reactivex.Completable
import io.reactivex.Flowable
import io.reactivex.Single
import io.reactivex.processors.BehaviorProcessor
import io.reactivex.rxkotlin.subscribeBy
import io.reactivex.schedulers.Schedulers
import org.threeten.bp.LocalDate
import retrofit2.HttpException
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import de.stefanmedack.ccctv.persistence.entities.Conference as ConferenceEntity
import info.metadude.kotlin.library.c3media.models.Conference as ConferenceRemote

@Singleton
class ConferenceRepository @Inject constructor(
        private val mediaService: RxC3MediaService,
        private val conferenceDao: ConferenceDao,
        private val conferenceUpdateDao: ConferenceUpdateDao,
        private val eventDao: EventDao
) {
    private val isUpdating = AtomicBoolean(false)
    private val updateStateProcessor = BehaviorProcessor.createDefault<UpdateState>(UpdateState.Idle).toSerialized()

    val updateState: Flowable<UpdateState> = updateStateProcessor.onBackpressureLatest()

    val conferences: Flowable<Resource<List<ConferenceEntity>>>
        get() = conferenceResource()

    fun conferenceWithEvents(acronym: String): Flowable<Resource<ConferenceWithEvents>> =
            conferenceWithEventsResource(acronym)

    fun loadedConferences(conferenceGroup: String): Flowable<Resource<List<ConferenceEntity>>> = conferenceDao
            .getConferences(conferenceGroup)
            .map<Resource<List<ConferenceEntity>>> { Resource.Success(it) }
            .applySchedulers()

    /** Runs [updateContent] independently of the current screen, unless it is running already. Progress is reported by [updateState]. */
    fun startUpdate() {
        if (isUpdating.compareAndSet(false, true)) {
            updateContent()
                    .doFinally { isUpdating.set(false) }
                    .subscribeBy(onError = { Timber.w(it, "Could not update content") })
        }
    }

    /**
     * Fetches the list of all conferences, followed by the events of those conferences which have released something since the last time.
     *
     * Stops as soon as the server can not be reached or rejects a request. Everything fetched until then does not have to be fetched again.
     */
    fun updateContent(): Completable = mediaService.getConferences()
            .subscribeOn(Schedulers.io())
            .map { response -> response.conferences?.mapNotNull { it?.toEntity() } ?: listOf() }
            .doOnSuccess { conferenceDao.insertAll(it) }
            .map { findOutdated(it) }
            .flatMapCompletable { fetchAllEvents(it) }
            .doOnSubscribe { updateStateProcessor.onNext(UpdateState.Running()) }
            .doOnComplete { updateStateProcessor.onNext(UpdateState.Finished) }
            .doOnError { updateStateProcessor.onNext(UpdateState.Failed(it)) }

    /** Fetches a conference with all of its events, unless it is stored already */
    fun fetchIfUnknown(acronym: String): Completable = Completable.defer {
        if (conferenceDao.countConferences(acronym) > 0) {
            Completable.complete()
        } else {
            mediaService.getConference(acronym)
                    .doOnSuccess {
                        conferenceDao.insert(it.toEntity()!!)
                        saveEvents(acronym, it)
                    }
                    .toCompletable()
        }
    }.subscribeOn(Schedulers.io())

    private fun findOutdated(conferences: List<ConferenceEntity>): List<ConferenceEntity> {
        val fetchDates = conferenceUpdateDao.getAll().associate { it.acronym to it.fetchedOn }
        return conferences
                .filter { conference -> fetchDates[conference.acronym]?.let { conference.mightHaveChangedSince(it) } ?: true }
                .sortedByDescending { it.eventLastReleasedAt ?: LocalDate.MIN }
    }

    // There is only a date without time available, so more events could have been released later on the day of the last fetch.
    // The additional day accounts for time zones and events which are published with a delay.
    private fun ConferenceEntity.mightHaveChangedSince(fetchedOn: LocalDate): Boolean =
            eventLastReleasedAt?.let { it >= fetchedOn.minusDays(1) } ?: false

    private fun fetchAllEvents(conferences: List<ConferenceEntity>): Completable {
        val done = AtomicInteger()
        updateStateProcessor.onNext(UpdateState.Running(0, conferences.size))
        return Flowable.fromIterable(conferences)
                .flatMapCompletable({ conference ->
                    fetchEvents(conference.acronym)
                            .doOnComplete { updateStateProcessor.onNext(UpdateState.Running(done.incrementAndGet(), conferences.size)) }
                }, false, MAX_PARALLEL_REQUESTS)
    }

    private fun fetchEvents(acronym: String): Completable = mediaService.getConference(acronym)
            .subscribeOn(Schedulers.io())
            .doOnSuccess { saveEvents(acronym, it) }
            .toCompletable()
            .onErrorComplete { error ->
                // stop when the server or the connection has a problem, but do not let a single broken conference block all others
                val isBrokenConference = (error is HttpException && error.code() in listOf(404, 410)) || error is JsonDataException
                if (isBrokenConference) Timber.w(error, "Skipping conference $acronym")
                isBrokenConference
            }

    private fun saveEvents(acronym: String, conference: ConferenceRemote) {
        eventDao.insertAll(conference.events?.mapNotNull { it?.toEntity(acronym) } ?: listOf())
        conferenceUpdateDao.insert(ConferenceUpdate(acronym, LocalDate.now()))
    }

    private fun conferenceResource(): Flowable<Resource<List<ConferenceEntity>>> = object
        : NetworkBoundResource<List<ConferenceEntity>, List<ConferenceRemote>>() {

        override fun fetchLocal(): Flowable<List<ConferenceEntity>> = conferenceDao.getConferences()

        override fun saveLocal(data: List<ConferenceEntity>) {
            conferenceDao.insertAll(data)
        }

        override fun isStale(localResource: Resource<List<ConferenceEntity>>) = when (localResource) {
            is Resource.Success -> localResource.data.isEmpty()
            is Resource.Loading -> false
            is Resource.Error -> true
        }

        override fun fetchNetwork(): Single<List<ConferenceRemote>> = mediaService
                .getConferences()
                .map { it.conferences?.filterNotNull() }

        override fun mapNetworkToLocal(data: List<ConferenceRemote>) = data.mapNotNull { it.toEntity() }

    }.resource

    private fun conferenceWithEventsResource(acronym: String): Flowable<Resource<ConferenceWithEvents>> = object
        : NetworkBoundResource<ConferenceWithEvents, ConferenceRemote>() {

        override fun fetchLocal(): Flowable<ConferenceWithEvents> = conferenceDao.getConferenceWithEventsByAcronym(acronym)

        override fun saveLocal(data: ConferenceWithEvents) {
            eventDao.insertAll(data.events)
            conferenceUpdateDao.insert(ConferenceUpdate(acronym, LocalDate.now()))
        }

        override fun isStale(localResource: Resource<ConferenceWithEvents>) = when (localResource) {
            is Resource.Success -> localResource.data.events.isEmpty()
            is Resource.Loading -> false
            is Resource.Error -> true
        }

        override fun fetchNetwork(): Single<ConferenceRemote> = mediaService.getConference(acronym)
                .applySchedulers()

        override fun mapNetworkToLocal(data: ConferenceRemote): ConferenceWithEvents =
                data.toEntity()?.let { conference ->
                    ConferenceWithEvents(
                            conference = conference,
                            events = data.events?.mapNotNull { it?.toEntity(acronym) } ?: listOf()
                    )
                } ?: throw IllegalArgumentException("Could not parse ConferenceRemote to ConferenceEntity")

    }.resource
}
