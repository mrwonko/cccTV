package de.stefanmedack.ccctv.ui.main

import de.stefanmedack.ccctv.minimalConferenceEntity
import de.stefanmedack.ccctv.model.ConferenceGroup
import de.stefanmedack.ccctv.model.Resource
import de.stefanmedack.ccctv.persistence.entities.Conference
import de.stefanmedack.ccctv.repository.ConferenceRepository
import de.stefanmedack.ccctv.ui.main.library.LibraryViewModel
import de.stefanmedack.ccctv.ui.main.library.LibraryViewModel.LibraryGroup
import io.reactivex.Flowable
import org.amshove.kluent.When
import org.amshove.kluent.calling
import org.amshove.kluent.itReturns
import org.amshove.kluent.mock
import org.amshove.kluent.shouldEqual
import org.junit.Test
import org.threeten.bp.LocalDate

@Suppress("IllegalIdentifier")
class LibraryViewModelTest {

    private fun conference(acronym: String, group: ConferenceGroup, year: Int, logoUrl: String?) = minimalConferenceEntity.copy(
            acronym = acronym, group = group, eventLastReleasedAt = LocalDate.of(year, 1, 1), logoUrl = logoUrl)

    @Test
    fun `groups are sorted and use the newest logo which can be displayed`() {
        val repository = mock(ConferenceRepository::class)
        When calling repository.conferences itReturns Flowable.just<Resource<List<Conference>>>(Resource.Success(listOf(
                conference("gpn1", ConferenceGroup.GPN, 2020, null),
                conference("1c3", ConferenceGroup.CONGRESS, 2024, "old.png"),
                conference("3c3", ConferenceGroup.CONGRESS, 2026, "new.svg"),
                conference("2c3", ConferenceGroup.CONGRESS, 2025, "newer.png")
        )))

        LibraryViewModel(repository).groups.blockingFirst() shouldEqual listOf(
                LibraryGroup(ConferenceGroup.CONGRESS, "newer.png"),
                LibraryGroup(ConferenceGroup.GPN, null))
    }

}
