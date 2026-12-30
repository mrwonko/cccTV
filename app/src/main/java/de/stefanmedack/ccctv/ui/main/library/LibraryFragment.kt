package de.stefanmedack.ccctv.ui.main.library

import android.arch.lifecycle.ViewModelProvider
import android.arch.lifecycle.ViewModelProviders
import android.os.Bundle
import android.support.v17.leanback.app.BrowseSupportFragment
import android.support.v17.leanback.app.VerticalGridSupportFragment
import android.support.v17.leanback.widget.ArrayObjectAdapter
import android.support.v17.leanback.widget.BrowseFrameLayout
import android.support.v17.leanback.widget.FocusHighlight
import android.support.v17.leanback.widget.OnItemViewClickedListener
import android.support.v17.leanback.widget.VerticalGridPresenter
import android.view.View
import dagger.android.support.AndroidSupportInjection
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.ui.cards.ConferenceCardPresenter
import de.stefanmedack.ccctv.ui.conferences.ConferencesActivity
import de.stefanmedack.ccctv.ui.main.library.LibraryViewModel.LibraryGroup
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.rxkotlin.subscribeBy
import timber.log.Timber
import javax.inject.Inject

/** Shows all groups of conferences */
class LibraryFragment : VerticalGridSupportFragment(), BrowseSupportFragment.MainFragmentAdapterProvider {

    private val COLUMNS = 4

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private val viewModel: LibraryViewModel by lazy {
        ViewModelProviders.of(this, viewModelFactory).get(LibraryViewModel::class.java)
    }

    private val disposables = CompositeDisposable()

    private val mainFragmentAdapter = BrowseSupportFragment.MainFragmentAdapter(this)

    override fun getMainFragmentAdapter(): BrowseSupportFragment.MainFragmentAdapter<*> = mainFragmentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        gridPresenter = VerticalGridPresenter(FocusHighlight.ZOOM_FACTOR_SMALL).apply { numberOfColumns = COLUMNS }
        adapter = ArrayObjectAdapter(ConferenceCardPresenter())
        onItemViewClickedListener = OnItemViewClickedListener { _, item, _, _ ->
            if (item is LibraryGroup) activity?.let { ConferencesActivity.start(it, item.group) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        AndroidSupportInjection.inject(this)
        super.onViewCreated(view, savedInstanceState)

        mainFragmentAdapter.fragmentHost.notifyDataReady(mainFragmentAdapter)
        disposables.add(viewModel.groups.subscribeBy(
                onNext = { (adapter as ArrayObjectAdapter).setItems(it, null) },
                onError = { Timber.w(it, "Could not load the library") }
        ))
    }

    override fun onStart() {
        super.onStart()
        // The title of this fragment is empty, but would keep the focus from moving up to the title of the MainFragment
        view?.findViewById<BrowseFrameLayout>(R.id.grid_frame)?.onFocusSearchListener = null
    }

    override fun onDestroyView() {
        disposables.clear()
        super.onDestroyView()
    }

}
