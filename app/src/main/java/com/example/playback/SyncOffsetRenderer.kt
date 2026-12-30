package com.example.playback

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.Renderer

/**
 * Thread-safe offset container read on the ExoPlayer playback thread for zero-copy
 * live Audio/Video sync and Subtitle timing sync.
 */
class PlaybackSyncOffsets {
    @Volatile var audioDelayMs: Long = 0L
    @Volatile var subtitleDelayMs: Long = 0L
}

/**
 * Wraps a Media3 [Renderer] and shifts the presentation position passed to [render].
 *
 * - For Video renderers with `+audioDelayMs`, shifting `positionUs + audioDelayUs` displays
 *   video earlier relative to the audio clock (equivalent to delaying audio). Passing
 *   `-audioDelayMs` holds video later to pull lagging Bluetooth audio back into sync.
 * - For Text (subtitle) renderers with `+subtitleDelayMs`, shifting `positionUs - subtitleDelayUs`
 *   makes subtitles appear later; negative values make subtitles appear earlier.
 */
@OptIn(UnstableApi::class)
class SyncOffsetRenderer(
    private val delegate: Renderer,
    private val positionOffsetUsProvider: () -> Long,
) : Renderer by delegate {

    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        val offsetUs = positionOffsetUsProvider()
        val adjustedPos = if (offsetUs == 0L) {
            positionUs
        } else {
            (positionUs + offsetUs).coerceAtLeast(0L)
        }
        delegate.render(adjustedPos, elapsedRealtimeUs)
    }
}
