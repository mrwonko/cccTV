package de.stefanmedack.ccctv.ui.detail.playback

import android.view.Window
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import com.google.android.exoplayer2.Player

/** Allows the screensaver to start whenever no video is playing, to prevent burn-in */
class KeepScreenOnWhilePlaying(private val window: Window) : Player.DefaultEventListener() {

    override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {
        // after an error the state is idle, even though the player still wants to play
        val isPlaying = playWhenReady && (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING)
        if (isPlaying) {
            window.addFlags(FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(FLAG_KEEP_SCREEN_ON)
        }
    }
}
