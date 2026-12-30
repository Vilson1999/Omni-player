package com.example.playback

import android.content.Context
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import android.os.Handler
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.metadata.MetadataOutput
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.video.VideoRendererEventListener
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.amr.AmrExtractor
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.extractor.ts.AdtsExtractor
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import com.example.data.AppSettings
import com.example.data.DecoderMode

@OptIn(UnstableApi::class)
object PlayerFactory {

    private fun isSoftwareDecoder(info: MediaCodecInfo): Boolean {
        val name = info.name.lowercase()
        if (name.startsWith("c2.android.") || name.startsWith("omx.google.") ||
            name.contains("ffmpeg") || name.contains("dav1d") || name.contains("libvpx")
        ) {
            return true
        }
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && info.softwareOnly
    }

    private fun isHardwareDecoder(info: MediaCodecInfo): Boolean {
        return !isSoftwareDecoder(info)
    }

    private fun buildCodecSelector(mode: DecoderMode): MediaCodecSelector {
        return when (mode) {
            DecoderMode.HW -> MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                // Strict HW stage: only hardware decoders so unsupported video/audio triggers auto-cascade to HW+SW
                all.filter { isHardwareDecoder(it) }
            }

            DecoderMode.SW -> MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                // Software decoders prioritized strictly first, keeping HW fallback at the end for unsupported formats
                all.sortedBy { info -> if (isSoftwareDecoder(info)) 0 else 1 }
            }

            DecoderMode.HW_SW -> MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                // Hybrid: prefer hardware-accelerated decoders first, followed by software decoders for seamless fallback
                all.sortedBy { info -> if (isHardwareDecoder(info)) 0 else 1 }
            }
        }
    }

    fun buildExoPlayer(
        context: Context,
        settings: AppSettings,
        syncOffsets: PlaybackSyncOffsets = PlaybackSyncOffsets(),
        modeOverride: DecoderMode = DecoderFallbackChain.initialMode(),
    ): ExoPlayer {
        val isLite = settings.isLiteMode
        val mode = modeOverride

        val extensionMode = when (mode) {
            DecoderMode.HW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            DecoderMode.HW_SW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            DecoderMode.SW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
        }

        val allowFallback = when (mode) {
            DecoderMode.HW -> false
            DecoderMode.HW_SW, DecoderMode.SW -> true
        }

        val renderersFactory = CodecEngineAdapter.buildRenderersFactory(context, syncOffsets).apply {
            setExtensionRendererMode(extensionMode)
            setEnableDecoderFallback(allowFallback)
            setMediaCodecSelector(buildCodecSelector(mode))
            // Keep async MediaCodec queueing active in Normal HW / HW+SW modes; disable in Lite/SW to reduce RAM & latency
            if (settings.asyncCodecQueueing && !isLite && mode != DecoderMode.SW) {
                forceEnableMediaCodecAsynchronousQueueing()
            }
        }

        val extractorsFactory = DefaultExtractorsFactory().apply {
            setConstantBitrateSeekingEnabled(true)
            setConstantBitrateSeekingAlwaysEnabled(true)
            setMp3ExtractorFlags(
                Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING or
                    Mp3Extractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING
            )
            setAdtsExtractorFlags(AdtsExtractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
            setAmrExtractorFlags(AmrExtractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
            setMp4ExtractorFlags(Mp4Extractor.FLAG_WORKAROUND_IGNORE_EDIT_LISTS)
            setTsExtractorFlags(DefaultTsPayloadReaderFactory.FLAG_ENABLE_HDMV_DTS_AUDIO_STREAMS)
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(
            LocalOnlyDataSource.Factory(context),
            extractorsFactory,
        )

        val trackSelector = DefaultTrackSelector(context).apply {
            val offloadMode = if ((settings.audioOffload || isLite) && mode != DecoderMode.SW) {
                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
            } else {
                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
            }
            setParameters(
                buildUponParameters()
                    .setExceedVideoConstraintsIfNecessary(true)
                    .setExceedRendererCapabilitiesIfNecessary(mode == DecoderMode.HW_SW)
                    .setAudioOffloadPreferences(
                        TrackSelectionParameters.AudioOffloadPreferences.Builder()
                            .setAudioOffloadMode(offloadMode)
                            .setIsGaplessSupportRequired(false)
                            .build()
                    )
                    .setTunnelingEnabled(false)
            )
        }

        val loadControl = if (isLite) {
            // Lite mode: tight memory footprint tuned for 2–3 GB RAM devices with instant local seek resume
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 5_000,
                    /* maxBufferMs = */ 15_000,
                    /* bufferForPlaybackMs = */ 250,
                    /* bufferForPlaybackAfterRebufferMs = */ 500,
                )
                .setTargetBufferBytes(12 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .setBackBuffer(5_000, true)
                .build()
        } else {
            // Normal mode: smooth 4K playback with low seek latency and 15s back buffer for instant -10s skips
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 15_000,
                    /* maxBufferMs = */ 45_000,
                    /* bufferForPlaybackMs = */ 250,
                    /* bufferForPlaybackAfterRebufferMs = */ 500,
                )
                .setTargetBufferBytes(48 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .setBackBuffer(15_000, true)
                .build()
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val seekParams = if (settings.fastKeyframeSeek) {
            SeekParameters.CLOSEST_SYNC
        } else {
            SeekParameters.EXACT
        }

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekParameters(seekParams)
            .build()
            .apply {
                skipSilenceEnabled = settings.skipSilence
                setPlaybackSpeed(settings.defaultSpeed.coerceIn(0.25f, 4.0f))
            }
    }
}
