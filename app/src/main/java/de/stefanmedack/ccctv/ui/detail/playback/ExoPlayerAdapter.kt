package de.stefanmedack.ccctv.ui.detail.playback

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import com.google.android.exoplayer2.ExoPlaybackException
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.video.VideoListener
import de.stefanmedack.ccctv.ui.detail.uiModels.VideoPlaybackUiModel
import de.stefanmedack.ccctv.util.bestRecording
import de.stefanmedack.ccctv.util.switchAspectRatio
import info.metadude.kotlin.library.c3media.models.Event
import info.metadude.kotlin.library.c3media.models.Language
import info.metadude.kotlin.library.c3media.models.Recording
import io.reactivex.Single
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.rxkotlin.subscribeBy
import java.util.*


class ExoPlayerAdapter(context: Context) : BaseExoPlayerAdapter(context) {

    private var event: Event? = null
    private var shouldUseHighQuality = true
    private var bestRecording: Recording? = null
    private var currentRecordingWidth: Int? = null
    private var currentRecordingHeight: Int? = null

    private val disposables = CompositeDisposable()

    private var recordings: Single<VideoPlaybackUiModel>? = null

    private var startFromBeginning = false

    /** Called when the video could not be loaded or stopped because of an error, see [retry] */
    var playbackErrorListener: ((Throwable) -> Unit)? = null

    override fun onDetachedFromHost() {
        disposables.clear()
        super.onDetachedFromHost()
    }

    fun bindRecordings(recordings: Single<VideoPlaybackUiModel>) {
        this.recordings = recordings
        disposables.add(recordings.subscribeBy(
                onSuccess = {
                    event = it.event
                    extractBestRecording(it.event)
                    prepareMediaForPlaying()
                    if (it.retainedPlaybackSeconds > 0 && !startFromBeginning) {
                        player.seekTo(it.retainedPlaybackSeconds * 1000L)
                    }
                },
                onError = { playbackErrorListener?.invoke(it) }
        ))
    }

    /** Try again after an error, continuing where the playback has stopped */
    fun retry() {
        if (event == null) {
            recordings?.let { bindRecordings(it) }
        } else {
            prepareAtCurrentPosition()
        }
    }

    override fun onPlayerError(error: ExoPlaybackException) {
        super.onPlayerError(error)
        playbackErrorListener?.invoke(error)
    }

    fun changeQuality(isHigh: Boolean) {
        event?.let { event ->
            shouldUseHighQuality = isHigh
            extractBestRecording(event)
            prepareAtCurrentPosition()
        }
    }

    private fun prepareAtCurrentPosition() {
        mediaSourceUri?.let {
            val currPos = player.currentPosition
            player.prepare(onCreateMediaSource(it))
            player.seekTo(currPos)
        }
    }

    fun toggleAspectRatio() {
        if (currentRecordingWidth != null && currentRecordingHeight != null) {
            currentRecordingWidth = switchAspectRatio(currentRecordingWidth!!, currentRecordingHeight!!)
            callback.onVideoSizeChanged(this@ExoPlayerAdapter,
                    currentRecordingWidth!!,
                    currentRecordingHeight!!)
        }
    }

    private fun prepareMediaForPlaying() {
        reset()

        mediaSourceUri?.let {
            player.prepare(onCreateMediaSource(it))
        }

        player.addVideoListener(object : VideoListener {
            override fun onVideoSizeChanged(width: Int, height: Int, unappliedRotationDegrees: Int, pixelWidthHeightRatio: Float) {
                currentRecordingWidth = (width * pixelWidthHeightRatio).toInt()
                currentRecordingHeight = height
                callback.onVideoSizeChanged(
                        this@ExoPlayerAdapter,
                        currentRecordingWidth!!,
                        currentRecordingHeight!!
                )
            }

            override fun onRenderedFirstFrame() {}
        })
        notifyBufferingStartEnd()
        callback.onPlayStateChanged(this@ExoPlayerAdapter)
    }

    private fun extractBestRecording(ev: Event) {
        bestRecording = ev.bestRecording(
                if (ev.originalLanguage.isEmpty())
                    Language.toLanguage(Locale.getDefault().isO3Country)
                else
                    ev.originalLanguage.first(),
                shouldUseHighQuality
        )
        currentRecordingHeight = bestRecording?.height
        currentRecordingWidth = bestRecording?.width
        mediaSourceUri = Uri.parse(bestRecording?.recordingUrl)
    }

    // This is a workaround to simulate a Dpad enter key after seeking. As long as the SeekProvider with video thumbnails is not implemented
    // (see https://developer.android.com/reference/android/support/v17/leanback/media/PlaybackTransportControlGlue.html#setSeekProvider ),
    // the default behaviour for seeking implemented by PlaybackTransportControlGlue is quite confusing to the user.
    //
    // Any better solutions than this one are gladly accepted

    private var shouldTriggerDpadCenterKeyEvent = false

    /** Unlike [seekTo], this also works while the video is still loading */
    fun restart() {
        startFromBeginning = true
        player.seekTo(0)
        shouldTriggerDpadCenterKeyEvent = false
    }

    override fun seekTo(newPosition: Long) {
        super.seekTo(newPosition)
        if (initialized) {
            shouldTriggerDpadCenterKeyEvent = true
        }
    }

    override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {
        super.onPlayerStateChanged(playWhenReady, playbackState)

        if (shouldTriggerDpadCenterKeyEvent && playbackState == Player.STATE_READY) {
            shouldTriggerDpadCenterKeyEvent = false
            triggerDpadCenterKeyEvent()
        }
    }

    // Sent to our own window only, because injecting it into the system crashes whenever another window has the focus
    private fun triggerDpadCenterKeyEvent() {
        val activity = context as? Activity ?: return
        Handler(Looper.getMainLooper()).post {
            if (!activity.isFinishing) {
                listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { action ->
                    activity.dispatchKeyEvent(KeyEvent(action, KeyEvent.KEYCODE_DPAD_CENTER))
                }
            }
        }
    }

    // end workaround for seeking

}