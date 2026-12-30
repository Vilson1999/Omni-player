package com.example

import androidx.media3.common.Player
import com.example.playback.BackgroundPlaybackPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPlaybackPolicyTest {

    @Test
    fun `keeps service alive while playing or buffering with playWhenReady`() {
        assertTrue(
            BackgroundPlaybackPolicy.shouldKeepAliveOnTaskRemoved(
                isPlaying = true,
                playWhenReady = true,
                mediaItemCount = 3,
                playbackState = Player.STATE_READY,
            ),
        )
        assertTrue(
            BackgroundPlaybackPolicy.shouldKeepAliveOnTaskRemoved(
                isPlaying = false,
                playWhenReady = true,
                mediaItemCount = 1,
                playbackState = Player.STATE_BUFFERING,
            ),
        )
    }

    @Test
    fun `allows stop when paused empty idle or ended`() {
        assertFalse(
            BackgroundPlaybackPolicy.shouldKeepAliveOnTaskRemoved(
                isPlaying = false,
                playWhenReady = false,
                mediaItemCount = 2,
                playbackState = Player.STATE_READY,
            ),
        )
        assertFalse(
            BackgroundPlaybackPolicy.shouldKeepAliveOnTaskRemoved(
                isPlaying = true,
                playWhenReady = true,
                mediaItemCount = 0,
                playbackState = Player.STATE_READY,
            ),
        )
        assertFalse(
            BackgroundPlaybackPolicy.shouldKeepAliveOnTaskRemoved(
                isPlaying = false,
                playWhenReady = true,
                mediaItemCount = 2,
                playbackState = Player.STATE_ENDED,
            ),
        )
        assertFalse(
            BackgroundPlaybackPolicy.shouldKeepAliveOnTaskRemoved(
                isPlaying = false,
                playWhenReady = true,
                mediaItemCount = 2,
                playbackState = Player.STATE_IDLE,
            ),
        )
    }
}
