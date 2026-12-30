package de.stefanmedack.ccctv.repository

import com.nhaarman.mockito_kotlin.never
import com.nhaarman.mockito_kotlin.verify
import de.stefanmedack.ccctv.minimalConference
import de.stefanmedack.ccctv.minimalConferenceEntity
import de.stefanmedack.ccctv.minimalEvent
import de.stefanmedack.ccctv.model.Resource
import de.stefanmedack.ccctv.persistence.daos.ConferenceDao
import de.stefanmedack.ccctv.model.UpdateState
import de.stefanmedack.ccctv.persistence.daos.ConferenceUpdateDao
import de.stefanmedack.ccctv.persistence.daos.EventDao
import de.stefanmedack.ccctv.persistence.entities.ConferenceUpdate
import de.stefanmedack.ccctv.persistence.toEntity
import info.metadude.kotlin.library.c3media.RxC3MediaService
import info.metadude.kotlin.library.c3media.models.Conference
import info.metadude.kotlin.library.c3media.models.ConferencesResponse
import io.reactivex.Flowable
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import io.reactivex.subjects.SingleSubject
import okhttp3.ResponseBody
import org.amshove.kluent.When
import org.amshove.kluent.any
import org.amshove.kluent.calling
import org.amshove.kluent.itReturns
import org.amshove.kluent.shouldEqual
import org.junit.Before
import org.junit.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.threeten.bp.LocalDate
import retrofit2.HttpException
import retrofit2.Response

@Suppress("IllegalIdentifier")
class ConferenceRepositoryTest {

    @Mock
    private lateinit var mediaService: RxC3MediaService

    @Mock
    private lateinit var conferenceDao: ConferenceDao

    @Mock
    private lateinit var conferenceUpdateDao: ConferenceUpdateDao

    @Mock
    private lateinit var eventDao: EventDao

    @InjectMocks
    private lateinit var repositoy: ConferenceRepository

    @Before
    fun setup() {
        MockitoAnnotations.initMocks(this)
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { _ -> Schedulers.trampoline() }

        When calling conferenceDao.getConferences() itReturns Flowable.empty()
        When calling conferenceDao.getConferenceWithEventsByAcronym(any()) itReturns Flowable.empty()
    }

    @Test
    fun `fetch conferences from local`() {
        val confList = listOf(minimalConferenceEntity)
        When calling conferenceDao.getConferences() itReturns Flowable.just(confList)
        When calling mediaService.getConferences() itReturns Single.never()

        val result = repositoy.conferences.test().await().values()

        result[0] shouldEqual Resource.Loading()
        result[1] shouldEqual Resource.Success(confList)
        verify(conferenceDao).getConferences()
    }

    @Test
    fun `fetch conferences from network`() {
        val conferenceRemoteList = listOf(minimalConference)
        val conferenceEntityList = conferenceRemoteList.map { it.toEntity()!! }
        When calling mediaService.getConferences() itReturns Single.just(ConferencesResponse(conferenceRemoteList))

        val result = repositoy.conferences.test().await().values()

        result[0] shouldEqual Resource.Loading()
        result[1] shouldEqual Resource.Success(conferenceEntityList)
        verify(mediaService).getConferences()
        verify(conferenceDao).insertAll(conferenceEntityList)
    }

    // TODO implement conference with events tests

    @Test
    fun `update content should fetch remote data and save it locally`() {
        val conferenceRemote = minimalConference.copy(events = listOf(minimalEvent))
        val conferenceEntityList = listOf(conferenceRemote.toEntity()!!)
        val conferenceId = conferenceEntityList.first().acronym
        val eventEntityList = listOf(minimalEvent.toEntity(conferenceId)!!)
        When calling mediaService.getConferences() itReturns Single.just(ConferencesResponse(listOf(conferenceRemote)))
        When calling mediaService.getConference(conferenceId) itReturns Single.just(conferenceRemote)

        repositoy.updateContent().test().await()

        verify(mediaService).getConferences()
        verify(conferenceDao).insertAll(conferenceEntityList)
        verify(mediaService).getConference(conferenceId)
        verify(eventDao).insertAll(eventEntityList)
    }

    @Test
    fun `update content should iterate multiple conferences and their events`() {
        val remoteEvent1 = minimalEvent.copy(conferenceUrl = "url/33c3")
        val remoteEvent2 = minimalEvent.copy(conferenceUrl = "url/34c3")
        val remoteConf1 = minimalConference.copy(acronym = "33c3", events = listOf(remoteEvent1))
        val remoteConf2 = minimalConference.copy(acronym = "34c3", events = listOf(remoteEvent2))
        val eventEntityList1 = listOf(remoteEvent1.toEntity("33c3")!!)
        val eventEntityList2 = listOf(remoteEvent2.toEntity("34c3")!!)
        When calling mediaService.getConferences() itReturns Single.just(ConferencesResponse(listOf(remoteConf1, remoteConf2)))
        When calling mediaService.getConference("33c3") itReturns Single.just(remoteConf1)
        When calling mediaService.getConference("34c3") itReturns Single.just(remoteConf2)

        repositoy.updateContent().test().await()

        verify(mediaService).getConferences()
        verify(conferenceDao).insertAll(listOf(remoteConf1.toEntity()!!, remoteConf2.toEntity()!!))
        verify(mediaService).getConference("33c3")
        verify(mediaService).getConference("34c3")

        verify(eventDao).insertAll(eventEntityList1)
        verify(eventDao).insertAll(eventEntityList2)
    }

    @Test
    fun `unknown conferences are fetched with their events`() {
        val conference = minimalConference.copy(acronym = "40c3", events = listOf(minimalEvent))
        When calling conferenceDao.countConferences("40c3") itReturns 0
        When calling mediaService.getConference("40c3") itReturns Single.just(conference)

        repositoy.fetchIfUnknown("40c3").blockingAwait()

        verify(conferenceDao).insert(conference.toEntity()!!)
        verify(eventDao).insertAll(listOf(minimalEvent.toEntity("40c3")!!))
    }

    @Test
    fun `known conferences are not fetched again`() {
        When calling conferenceDao.countConferences("40c3") itReturns 1

        repositoy.fetchIfUnknown("40c3").blockingAwait()

        verify(mediaService, never()).getConference("40c3")
    }

    private fun conferencesReleasedOn(vararg releases: Pair<String, LocalDate>) {
        val conferences = releases.map { (acronym, date) -> minimalConference.copy(acronym = acronym, eventLastReleasedAt = date) }
        When calling mediaService.getConferences() itReturns Single.just(ConferencesResponse(conferences))
        conferences.forEach { When calling mediaService.getConference(it.acronym) itReturns Single.just(it) }
    }

    private fun httpError(code: Int) = Single.error<Conference>(HttpException(Response.error<Any>(code, ResponseBody.create(null, ""))))

    @Test
    fun `update content should only fetch conferences which might have changed`() {
        val today = LocalDate.now()
        conferencesReleasedOn("unchanged" to today.minusYears(1), "new" to today.minusYears(1), "changed" to today, "sameDay" to today.minusDays(5))
        When calling conferenceUpdateDao.getAll() itReturns listOf(
                ConferenceUpdate("unchanged", today.minusDays(30)),
                ConferenceUpdate("changed", today.minusDays(30)),
                ConferenceUpdate("sameDay", today.minusDays(5)))

        repositoy.updateContent().test().await().assertComplete()

        verify(mediaService, never()).getConference("unchanged")
        verify(mediaService).getConference("new")
        verify(mediaService).getConference("changed")
        verify(mediaService).getConference("sameDay")
        verify(conferenceUpdateDao).insert(ConferenceUpdate("new", today))
    }

    @Test
    fun `update content should skip missing conferences`() {
        val today = LocalDate.now()
        conferencesReleasedOn("missing" to today, "existing" to today.minusDays(1))
        When calling mediaService.getConference("missing") itReturns httpError(404)

        repositoy.updateContent().test().await().assertComplete()

        verify(conferenceUpdateDao).insert(ConferenceUpdate("existing", today))
    }

    @Test
    fun `update content should send few requests at once and stop when the server is busy`() {
        val today = LocalDate.now()
        val acronyms = (1..20).map { "conf$it" }
        val requests = acronyms.associate { it to SingleSubject.create<Conference>() }
        val requested = mutableListOf<String>()
        conferencesReleasedOn(*acronyms.mapIndexed { index, it -> it to today.minusDays(index.toLong()) }.toTypedArray())
        requests.forEach { (acronym, request) ->
            When calling mediaService.getConference(acronym) itReturns request.doOnSubscribe { requested.add(acronym) }
        }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
        try {
            val update = repositoy.updateContent().test()
            requested shouldEqual listOf("conf1", "conf2")

            requests["conf1"]!!.onSuccess(minimalConference)
            requested shouldEqual listOf("conf1", "conf2", "conf3")
            repositoy.updateState.blockingFirst() shouldEqual UpdateState.Running(1, 20)

            val busy = HttpException(Response.error<Any>(503, ResponseBody.create(null, "")))
            requests["conf2"]!!.onError(busy)
            update.assertError(busy)
            requested.size shouldEqual 3
            repositoy.updateState.blockingFirst() shouldEqual UpdateState.Failed(busy)
            verify(conferenceUpdateDao).insert(ConferenceUpdate("conf1", today))
        } finally {
            RxJavaPlugins.reset()
        }
    }

}
