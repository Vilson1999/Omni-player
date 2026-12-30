package com.example.playback

import androidx.media3.common.PlaybackException
import com.example.data.DecoderMode

/**
 * Deterministic decoder fallback chain shared by both NextLib and Jellyfin editions:
 * Always attempts HW first, then HW+SW, then SW before reporting a decoder error.
 */
object DecoderFallbackChain {

    val orderedModes: List<DecoderMode> = listOf(
        DecoderMode.HW,
        DecoderMode.HW_SW,
        DecoderMode.SW,
    )

    fun initialMode(): DecoderMode = DecoderMode.HW

    fun nextFallback(current: DecoderMode): DecoderMode? = when (current) {
        DecoderMode.HW -> DecoderMode.HW_SW
        DecoderMode.HW_SW -> DecoderMode.SW
        DecoderMode.SW -> null
    }

    fun isRecoverableDecoderError(errorCode: Int): Boolean = when (errorCode) {
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED,
        -> true
        else -> false
    }
}
