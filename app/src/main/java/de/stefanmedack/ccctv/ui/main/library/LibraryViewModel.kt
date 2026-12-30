package de.stefanmedack.ccctv.ui.main.library

import android.arch.lifecycle.ViewModel
import de.stefanmedack.ccctv.model.ConferenceGroup
import de.stefanmedack.ccctv.model.Resource
import de.stefanmedack.ccctv.persistence.entities.Conference
import de.stefanmedack.ccctv.repository.ConferenceRepository
import de.stefanmedack.ccctv.util.groupConferences
import io.reactivex.Flowable
import org.threeten.bp.LocalDate
import javax.inject.Inject

class LibraryViewModel @Inject constructor(private val repository: ConferenceRepository) : ViewModel() {

    data class LibraryGroup(val group: ConferenceGroup, val logoUrl: String?)

    val groups: Flowable<List<LibraryGroup>>
        get() = repository.conferences
                .filter { it is Resource.Success }
                .map { toGroups((it as Resource.Success).data) }
                .distinctUntilChanged()

    private fun toGroups(conferences: List<Conference>) = conferences
            .groupConferences()
            .toSortedMap()
            .map { (group, conferencesOfGroup) -> LibraryGroup(group, newestLogo(conferencesOfGroup)) }

    // SVGs can not be displayed
    private fun newestLogo(conferences: List<Conference>): String? = conferences
            .filter { it.logoUrl?.endsWith(".svg", ignoreCase = true) == false }
            .maxBy { it.eventLastReleasedAt ?: LocalDate.MIN }
            ?.logoUrl

}
