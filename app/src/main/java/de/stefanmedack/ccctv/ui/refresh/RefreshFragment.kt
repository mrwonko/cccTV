package de.stefanmedack.ccctv.ui.refresh

import android.os.Bundle
import android.support.annotation.StringRes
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

class RefreshFragment : Fragment() {

    @Inject
    lateinit var repository: ConferenceRepository

    private val disposables = CompositeDisposable()

    private lateinit var loadingState: LoadingStateView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
            FrameLayout(inflater.context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                loadingState = LoadingStateView.attachTo(this)
            }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        AndroidSupportInjection.inject(this)
        super.onViewCreated(view, savedInstanceState)

        if (savedInstanceState == null) {
            repository.startUpdate()
        }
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
            is UpdateState.Idle -> showButton(R.string.refresh_description, R.string.action_refresh, onClick = repository::startUpdate)
            is UpdateState.Running -> loadingState.showLoading(state)
            is UpdateState.Finished -> showButton(R.string.refresh_finished, R.string.action_close, onClick = { activity?.finish() })
            is UpdateState.Failed -> loadingState.showError(state.cause, onRetry = repository::startUpdate)
        }
    }

    private fun showButton(@StringRes messageRes: Int, @StringRes actionRes: Int, onClick: () -> Unit) {
        loadingState.showAction(messageRes, actionRes, onClick)
        loadingState.requestFocus()
    }

}
