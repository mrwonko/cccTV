package de.stefanmedack.ccctv.ui.main.refresh

import android.os.Bundle
import android.support.v17.leanback.app.BrowseSupportFragment
import android.support.v4.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import dagger.android.support.AndroidSupportInjection
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.model.UpdateState
import de.stefanmedack.ccctv.repository.ConferenceRepository
import de.stefanmedack.ccctv.ui.base.LoadingStateView
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.rxkotlin.subscribeBy
import timber.log.Timber
import javax.inject.Inject

class RefreshFragment : Fragment(), BrowseSupportFragment.MainFragmentAdapterProvider {

    @Inject
    lateinit var repository: ConferenceRepository

    private val disposables = CompositeDisposable()

    private lateinit var loadingState: LoadingStateView

    private val mainFragmentAdapter = BrowseSupportFragment.MainFragmentAdapter(this)

    override fun getMainFragmentAdapter(): BrowseSupportFragment.MainFragmentAdapter<*> = mainFragmentAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
            FrameLayout(inflater.context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                loadingState = LoadingStateView.attachTo(this).apply { focusRetryOnError = false }
            }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        AndroidSupportInjection.inject(this)
        super.onViewCreated(view, savedInstanceState)

        mainFragmentAdapter.fragmentHost.notifyDataReady(mainFragmentAdapter)
        disposables.add(repository.updateState
                .observeOn(AndroidSchedulers.mainThread())
                .subscribeBy(
                        onNext = ::render,
                        onError = { Timber.w(it, "Could not observe the update state") }
                )
        )
    }

    override fun onDestroyView() {
        disposables.clear()
        super.onDestroyView()
    }

    private fun render(state: UpdateState) {
        when (state) {
            is UpdateState.Idle -> showRefreshButton(R.string.refresh_description)
            is UpdateState.Running -> loadingState.showLoading(state)
            is UpdateState.Finished -> showRefreshButton(R.string.refresh_finished)
            is UpdateState.Failed -> loadingState.showError(state.cause, onRetry = repository::startUpdate)
        }
    }

    private fun showRefreshButton(messageRes: Int) =
            loadingState.showAction(messageRes, R.string.action_refresh, onClick = repository::startUpdate)

}
