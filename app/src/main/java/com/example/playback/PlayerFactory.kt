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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (info.softwareOnly) return true
        }
        val name = info.name.lowercase()
        return name.startsWith("c2.android.") ||
            name.startsWith("omx.google.") ||
            name.contains("ffmpeg") ||
            name.contains("dav1d") ||
            name.contains("libvpx") ||
            name.contains("sw.")
    }

    private fun isHardwareDecoder(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.hardwareAccelerated && !isSoftwareDecoder(info)
        }
        return !isSoftwareDecoder(info)
    }

    private fun buildCodecSelector(mode: DecoderMode, preferFfmpegAudio: Boolean): MediaCodecSelector {
        return when (mode) {
            DecoderMode.HW -> MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                val isAudio = mimeType.startsWith("audio/")
                if (isAudio && preferFfmpegAudio && CodecEngineAdapter.isFfmpegPreferredAudioMime(mimeType)) {
                    // For surround/lossless audio when FFmpeg is preferred, allow SW/FFmpeg fallback if HW lacks support
                    all.sortedBy { info -> if (isSoftwareDecoder(info)) 0 else 1 }
                } else {
                    // Strict HW stage: only hardware decoders so unsupported video triggers auto-cascade to HW+SW
                    all.filter { isHardwareDecoder(it) }
                }
            }

            DecoderMode.SW -> MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                // Software decoders prioritized strictly first, keeping HW fallback at the end for unsupported formats
                all.sortedBy { info -> if (isSoftwareDecoder(info)) 0 else 1 }
            }

            DecoderMode.HW_SW -> MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                val isAudio = mimeType.startsWith("audio/")
                if (isAudio && preferFfmpegAudio && CodecEngineAdapter.isFfmpegPreferredAudioMime(mimeType)) {
                    // Prefer FFmpeg / SW decoders for surround & lossless audio while keeping HW video
                    all.sortedBy { info -> if (isSoftwareDecoder(info)) 0 else 1 }
                } else {
                    // Hybrid: prefer hardware-accelerated decoders first, followed by software decoders
                    all.sortedBy { info -> if (isHardwareDecoder(info)) 0 else 1 }
                }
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

        val extensionMode = when {
            mode == DecoderMode.SW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            mode == DecoderMode.HW_SW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            settings.preferFfmpegAudio && !CodecEngineAdapter.hasSoftwareVideoDecoder -> {
                // On Jellyfin (audio-only extension), allow FFmpeg audio even in HW mode for AC-3/DTS/TrueHD
                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            }
            else -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
        }

        val allowFallback = when {
            !settings.decoderFallback && mode == DecoderMode.HW -> false
            mode == DecoderMode.HW -> false
            else -> true
        }

        val renderersFactory = CodecEngineAdapter.buildRenderersFactory(
            context = context,
            syncOffsets = syncOffsets,
            floatAudioOutput = settings.floatAudioOutput && !isLite,
        ).apply {
            setExtensionRendererMode(extensionMode)
            setEnableDecoderFallback(allowFallback)
            setMediaCodecSelector(buildCodecSelector(mode, settings.preferFfmpegAudio))
            // Avoid forceEnableMediaCodecAsynchronousQueueing(): on many devices it freezes video frames
            // after MediaCodec.flush() during seekTo while audio continues playing. Let Media3 manage defaults.
        }

        val tsFlags = buildList {
            add(DefaultTsPayloadReaderFactory.FLAG_ENABLE_HDMV_DTS_AUDIO_STREAMS)
            if (settings.tsNonIdrRecovery) {
                add(DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES)
                add(DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS)
            }
        }.fold(0) { acc, f -> acc or f }

        val extractorsFactory = DefaultExtractorsFactory().apply {
            setConstantBitrateSeekingEnabled(true)
            setConstantBitrateSeekingAlwaysEnabled(true)
            setMp3ExtractorFlags(
                Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING or
                    Mp3Extractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING
            )
            setAdtsExtractorFlags(AdtsExtractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
            setAmrExtractorFlags(AmrExtractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
            setTsExtractorFlags(tsFlags)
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
            val params = buildUponParameters()
                .setExceedVideoConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(mode == DecoderMode.HW_SW)
                .setAudioOffloadPreferences(
                    TrackSelectionParameters.AudioOffloadPreferences.Builder()
                        .setAudioOffloadMode(offloadMode)
                        .setIsGaplessSupportRequired(settings.gaplessAudioPlayback)
                        .build()
                )
                .setTunnelingEnabled(settings.hardwareTunneling && !isLite && mode == DecoderMode.HW)
            if (settings.preferredAudioLanguage.code.isNotBlank()) {
                params.setPreferredAudioLanguage(settings.preferredAudioLanguage.code)
            }
            if (settings.preferredSubtitleLanguage.code.isNotBlank()) {
                params.setPreferredTextLanguage(settings.preferredSubtitleLanguage.code)
            }
            setParameters(params)
        }

        val effectiveProfile = when (settings.bufferProfile) {
            com.example.data.BufferProfile.AUTO -> if (isLite) com.example.data.BufferProfile.LOW_RAM else com.example.data.BufferProfile.BALANCED
            else -> settings.bufferProfile
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ effectiveProfile.minBufferMs,
                /* maxBufferMs = */ effectiveProfile.maxBufferMs,
                /* bufferForPlaybackMs = */ 500,
                /* bufferForPlaybackAfterRebufferMs = */ 750,
            )
            .setTargetBufferBytes(effectiveProfile.targetBufferMb * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(effectiveProfile.backBufferMs, true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val seekParams = if (settings.fastKeyframeSeek) {
            SeekParameters.PREVIOUS_SYNC
        } else {
            SeekParameters.EXACT
        }

        val frameRateStrategy = if (settings.frameRateMatching) {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS
        } else {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        }

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(settings.pauseOnHeadsetUnplug)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setVideoChangeFrameRateStrategy(frameRateStrategy)
            .setSeekParameters(seekParams)
            .build()
            .apply {
                skipSilenceEnabled = settings.skipSilence
                setPlaybackSpeed(settings.defaultSpeed.coerceIn(0.25f, 4.0f))
            }
    }
}
