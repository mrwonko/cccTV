package de.stefanmedack.ccctv.ui.main

import android.arch.lifecycle.ViewModel
import de.stefanmedack.ccctv.model.Resource
import de.stefanmedack.ccctv.repository.StreamingRepository
import info.metadude.java.library.brockman.models.Offer
import io.reactivex.Flowable
import javax.inject.Inject

class MainViewModel @Inject constructor(
        private val streamingRepository: StreamingRepository
) : ViewModel() {

    /** Conferences which are streaming right now. Emits nothing if they can not be loaded. */
    val liveConferences: Flowable<List<Offer>>
        get() = streamingRepository.streams
                .filter { it is Resource.Success }
                .map { (it as Resource.Success).data }

}
