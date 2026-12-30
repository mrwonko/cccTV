package de.stefanmedack.ccctv.ui.detail.playback

import android.app.Activity
import android.support.v17.leanback.media.PlaybackTransportControlGlue
import android.support.v17.leanback.media.PlayerAdapter
import android.support.v17.leanback.widget.Action
import android.support.v17.leanback.widget.ArrayObjectAdapter
import android.support.v17.leanback.widget.PlaybackControlsRow
import android.support.v17.leanback.widget.PlaybackControlsRow.HighQualityAction.INDEX_OFF
import android.support.v17.leanback.widget.PlaybackControlsRow.HighQualityAction.INDEX_ON
import android.view.KeyEvent
import android.view.View
import de.stefanmedack.ccctv.ui.detail.playback.actions.AspectRatioAction

class VideoMediaPlayerGlue<T : PlayerAdapter>(activity: Activity, playerAdapter: T)
    : PlaybackTransportControlGlue<T>(activity, playerAdapter) {

    // The details screen starts the video as soon as it is loaded, and again after returning from another app or the screensaver.
    // But it should wait for the user, and stay paused if they paused it.
    private var startedByUser = false

    private val pipAction = PlaybackControlsRow.PictureInPictureAction(activity)
    private val highQualityAction = PlaybackControlsRow.HighQualityAction(activity).apply { index = INDEX_ON }
    private val aspectRatioAction = AspectRatioAction(activity)

    override fun onCreatePrimaryActions(adapter: ArrayObjectAdapter?) {
        super.onCreatePrimaryActions(adapter)
        // TODO add back PIP
        //        if (android.os.Build.VERSION.SDK_INT > 23) {
        //            adapter?.add(pipAction)
        //        }
        adapter?.add(highQualityAction)
        adapter?.add(aspectRatioAction)
    }

    fun startByUser() {
        startedByUser = true
        play()
    }

    override fun play() {
        if (startedByUser) super.play()
    }

    override fun onKey(v: View?, keyCode: Int, event: KeyEvent?): Boolean =
            handleUserInput { super.onKey(v, keyCode, event) }

    override fun onActionClicked(action: Action) {
        if (shouldDispatchAction(action)) {
            dispatchAction(action)
            return
        }
        handleUserInput { super.onActionClicked(action) }
    }

    private fun <R> handleUserInput(handle: () -> R): R {
        val wasPlaying = isPlaying
        val wasStartedByUser = startedByUser
        startedByUser = true
        return handle().also {
            startedByUser = isPlaying || (!wasPlaying && wasStartedByUser)
        }
    }

    private fun shouldDispatchAction(action: Action): Boolean =
            action == pipAction
                    || action == highQualityAction
                    || action == aspectRatioAction

    private fun dispatchAction(action: Action) {
        when (action) {
            pipAction -> if (android.os.Build.VERSION.SDK_INT > 23) (context as Activity).enterPictureInPictureMode()
            highQualityAction -> {
                if (highQualityAction.index == INDEX_ON) {
                    highQualityAction.index = INDEX_OFF
                    (playerAdapter as ExoPlayerAdapter).changeQuality(false)
                } else {
                    highQualityAction.index = INDEX_ON
                    (playerAdapter as ExoPlayerAdapter).changeQuality(true)
                }
                notifyActionChanged(highQualityAction, controlsRow.primaryActionsAdapter as ArrayObjectAdapter)
            }
            aspectRatioAction -> (playerAdapter as ExoPlayerAdapter).toggleAspectRatio()
        }
    }

    private fun notifyActionChanged(action: PlaybackControlsRow.MultiAction, adapter: ArrayObjectAdapter?) {
        if (adapter != null) {
            val index = adapter.indexOf(action)
            if (index >= 0) {
                adapter.notifyArrayItemRangeChanged(index, 1)
            }
        }
    }

}