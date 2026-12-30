package de.stefanmedack.ccctv.ui.main.home

import android.arch.lifecycle.ViewModelProvider
import android.arch.lifecycle.ViewModelProviders
import android.os.Bundle
import android.support.v17.leanback.app.RowsSupportFragment
import android.support.v17.leanback.widget.*
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import dagger.android.support.AndroidSupportInjection
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.model.UpdateState
import de.stefanmedack.ccctv.persistence.entities.Event
import de.stefanmedack.ccctv.ui.base.LoadingStateView
import de.stefanmedack.ccctv.ui.cards.EventCardPresenter
import de.stefanmedack.ccctv.ui.detail.DetailActivity
import de.stefanmedack.ccctv.ui.main.home.uiModel.HomeUiModel
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.rxkotlin.Flowables
import io.reactivex.rxkotlin.subscribeBy
import timber.log.Timber
import javax.inject.Inject

class HomeFragment : RowsSupportFragment() {

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private val viewModel: HomeViewModel by lazy {
        ViewModelProviders.of(this, viewModelFactory).get(HomeViewModel::class.java)
    }

    private val disposables = CompositeDisposable()

    private lateinit var loadingState: LoadingStateView

    private val bookmarkHeaderString by lazy { getString(R.string.home_header_bookmarked) }
    private val playedHeaderString by lazy { getString(R.string.home_header_played) }
    private val promotedHeaderString by lazy { getString(R.string.home_header_promoted) }
    private val trendingHeaderString by lazy { getString(R.string.home_header_trending) }
    private val popularHeaderString by lazy { getString(R.string.home_header_popular) }
    private val recentHeaderString by lazy { getString(R.string.home_header_recent) }

    private val rowOrder by lazy {
        listOf(bookmarkHeaderString, playedHeaderString, trendingHeaderString, popularHeaderString, recentHeaderString)
    }

    // remember all EventListAdapter created by their title, so updating their content is easier
    private val eventAdapterMap = mutableMapOf<String, ArrayObjectAdapter>()

    private val eventDiffCallback: DiffCallback<Event> = object : DiffCallback<Event>() {
        override fun areItemsTheSame(oldItem: Event, newItem: Event) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Event, newItem: Event) = oldItem == newItem
    }

    // the root view of a RowsFragment is a list, which has to be wrapped to show the loading state on top of it
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
            FrameLayout(inflater.context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(super.onCreateView(inflater, this, savedInstanceState))
                loadingState = LoadingStateView.attachTo(this).apply { focusRetryOnError = false }
            }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        AndroidSupportInjection.inject(this)
        super.onViewCreated(view, savedInstanceState)

        setupUi()
        bindViewModel()
    }

    override fun onDestroy() {
        disposables.clear()
        super.onDestroy()
    }

    private fun setupUi() {
        adapter = ArrayObjectAdapter(ListRowPresenter())
        onItemViewClickedListener = OnItemViewClickedListener { itemViewHolder, item, _, _ ->
            if (item is Event) {
                activity?.let {
                    DetailActivity.start(it, item, (itemViewHolder.view as ImageCardView).mainImageView)
                }
            }
        }
    }

    private fun bindViewModel() {
        disposables.add(Flowables.combineLatest(viewModel.outputs.data, viewModel.outputs.updateState)
                .subscribeBy(
                        onNext = { (data, updateState) ->
                            render(data)
                            renderLoadingState(data, updateState)
                        },
                        onError = { Timber.w(it, "Could not load home screen") }
                )
        )
    }

    private fun render(data: HomeUiModel) {
        mainFragmentAdapter.fragmentHost.notifyDataReady(mainFragmentAdapter)
        (adapter as ArrayObjectAdapter).let { adapter ->
            adapter.updateEventsRow(bookmarkHeaderString, data.bookmarkedEvents)
            adapter.updateEventsRow(playedHeaderString, data.playedEvents)
            // TODO promoted and trending are pretty similar - decide on one
            // adapter.updateEventsRow(promotedHeaderString, data.promoted)
            adapter.updateEventsRow(trendingHeaderString, data.trendingEvents)
            adapter.updateEventsRow(popularHeaderString, data.popularEvents)
            adapter.updateEventsRow(recentHeaderString, data.recentEvents)
        }
    }

    // the state of an update only matters as long as there is nothing else to show
    private fun renderLoadingState(data: HomeUiModel, updateState: UpdateState) {
        // an empty list would otherwise take the focus away from the button
        verticalGridView.visibility = if (data.isEmpty) View.INVISIBLE else View.VISIBLE
        when {
            !data.isEmpty -> loadingState.hide()
            updateState is UpdateState.Running -> loadingState.showLoading(updateState)
            updateState is UpdateState.Failed -> loadingState.showError(updateState.cause, onRetry = viewModel.inputs::startUpdate)
            else -> loadingState.showAction(R.string.home_empty, R.string.action_load_videos, onClick = viewModel.inputs::startUpdate)
        }
    }

    private fun ArrayObjectAdapter.updateEventsRow(headerItemTitle: String, events: List<Event>) {
        if (events.isNotEmpty()) {
            // get or create (and remember) EventListAdapter for this headerItemTitle and update its events
            eventAdapterMap.getOrPut(
                    key = headerItemTitle,
                    defaultValue = { createAndAddHorizontalEventListAdapter(headerItemTitle) }
            ).setItems(events, eventDiffCallback)
        } else {
            // remove entire listRow and do not remember its EventListAdapter for this headerItemTitle
            getListRow(headerItemTitle)?.let { listRow -> remove(listRow) }
            eventAdapterMap.remove(headerItemTitle)
        }
    }

    private fun ArrayObjectAdapter.createAndAddHorizontalEventListAdapter(headerItemTitle: String): ArrayObjectAdapter {
        val eventListAdapter = ArrayObjectAdapter(EventCardPresenter())
        // a row can appear later than those below it, for example after watching something for the first time
        val position = rowOrder.takeWhile { it != headerItemTitle }.count { it in eventAdapterMap }
        add(position, ListRow(headerItemTitle.hashCode().toLong(), HeaderItem(headerItemTitle), eventListAdapter))
        return eventListAdapter
    }

    private fun ArrayObjectAdapter.getListRow(title: String): ListRow? {
        for (index in 0 until size()) {
            val listRow = get(index) as? ListRow
            if (listRow?.id == title.hashCode().toLong()) {
                return listRow
            }
        }
        return null
    }

}