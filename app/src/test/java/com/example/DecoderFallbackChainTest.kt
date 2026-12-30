package com.example

import androidx.media3.common.PlaybackException
import com.example.data.AppSettings
import com.example.data.DecoderMode
import com.example.playback.DecoderFallbackChain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DecoderFallbackChainTest {

    @Test
    fun orderedModes_areAlwaysHwThenHwSwThenSw() {
        assertEquals(
            listOf(DecoderMode.HW, DecoderMode.HW_SW, DecoderMode.SW),
            DecoderFallbackChain.orderedModes,
        )
        assertEquals(
            listOf(DecoderMode.HW, DecoderMode.HW_SW, DecoderMode.SW),
            DecoderMode.entries.toList(),
        )
    }

    @Test
    fun initialAndDefaultMode_isHw() {
        assertEquals(DecoderMode.HW, DecoderFallbackChain.initialMode())
        assertEquals(DecoderMode.HW, AppSettings().decoderMode)
    }

    @Test
    fun nextFallback_stepsDownChainAndStopsAtSw() {
        assertEquals(DecoderMode.HW_SW, DecoderFallbackChain.nextFallback(DecoderMode.HW))
        assertEquals(DecoderMode.SW, DecoderFallbackChain.nextFallback(DecoderMode.HW_SW))
        assertNull(DecoderFallbackChain.nextFallback(DecoderMode.SW))
    }

    @Test
    fun isRecoverableDecoderError_matchesCodecFailuresOnly() {
        assertTrue(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_DECODER_INIT_FAILED))
        assertTrue(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_DECODING_FAILED))
        assertTrue(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED))
        assertTrue(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES))
        assertTrue(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED))
        assertTrue(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED))
        assertTrue(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED))

        assertFalse(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND))
        assertFalse(DecoderFallbackChain.isRecoverableDecoderError(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED))
    }
}
