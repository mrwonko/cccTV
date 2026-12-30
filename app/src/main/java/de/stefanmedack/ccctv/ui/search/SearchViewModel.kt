package de.stefanmedack.ccctv.ui.search

import android.arch.lifecycle.ViewModel
import de.stefanmedack.ccctv.persistence.toEntity
import de.stefanmedack.ccctv.ui.search.uiModels.SearchResultUiModel
import de.stefanmedack.ccctv.util.EMPTY_STRING
import de.stefanmedack.ccctv.util.applySchedulers
import info.metadude.kotlin.library.c3media.RxC3MediaService
import io.reactivex.Observable
import io.reactivex.subjects.PublishSubject
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class SearchViewModel @Inject constructor(
        private val c3MediaService: RxC3MediaService
) : ViewModel() {

    private val retries = PublishSubject.create<Unit>()

    fun retry() = retries.onNext(Unit)

    fun bindSearch(searchQueryChanges: Observable<String>): Observable<SearchResultUiModel> = searchQueryChanges
            .debounce(333, TimeUnit.MILLISECONDS)
            .switchMap { searchTerm ->
                if (searchTerm.length > 1)
                    retries.startWith(Unit).switchMap { loadSearchResult(searchTerm) }
                else
                    Observable.just(SearchResultUiModel(showResults = false))
            }

    private fun loadSearchResult(searchTerm: String): Observable<SearchResultUiModel> = c3MediaService
            .searchEvents(searchTerm)
            .applySchedulers()
            .map { SearchResultUiModel(searchTerm, it.events.mapNotNull { it.toEntity(EMPTY_STRING) }) }
            .toObservable()
            .onErrorReturn { SearchResultUiModel(searchTerm, showResults = false, error = it) }
            .startWith(SearchResultUiModel(searchTerm, showResults = false, isLoading = true))
}