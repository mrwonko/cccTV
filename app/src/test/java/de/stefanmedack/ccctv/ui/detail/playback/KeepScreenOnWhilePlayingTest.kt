package de.stefanmedack.ccctv.ui.detail.playback

import android.view.Window
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import com.google.android.exoplayer2.Player
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions

class KeepScreenOnWhilePlayingTest {

    private val window = mock(Window::class.java)
    private val listener = KeepScreenOnWhilePlaying(window)

    @Test
    fun `should keep the screen on while playing`() = assertKeptOn(true, Player.STATE_READY)

    @Test
    fun `should keep the screen on while buffering during playback`() = assertKeptOn(true, Player.STATE_BUFFERING)

    @Test
    fun `should allow the screensaver before the start and while paused`() = assertReleased(false, Player.STATE_READY)

    @Test
    fun `should allow the screensaver at the end of the video`() = assertReleased(true, Player.STATE_ENDED)

    @Test
    fun `should allow the screensaver after an error`() = assertReleased(true, Player.STATE_IDLE)

    private fun assertKeptOn(playWhenReady: Boolean, state: Int) {
        listener.onPlayerStateChanged(playWhenReady, state)
        verify(window).addFlags(FLAG_KEEP_SCREEN_ON)
        verifyNoMoreInteractions(window)
    }

    private fun assertReleased(playWhenReady: Boolean, state: Int) {
        listener.onPlayerStateChanged(playWhenReady, state)
        verify(window).clearFlags(FLAG_KEEP_SCREEN_ON)
        verifyNoMoreInteractions(window)
    }
}
