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
                val hwOnly = all.filter { isHardwareDecoder(it) }
                // Strict HW mode returns hardware decoders for video; keeps audio safe if no HW audio decoder exists
                if (hwOnly.isNotEmpty() || mimeType.startsWith("video/")) hwOnly else all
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
    ): ExoPlayer {
        val isLite = settings.isLiteMode
        val mode = settings.decoderMode

        val extensionMode = when (mode) {
            DecoderMode.HW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            DecoderMode.SW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            DecoderMode.HW_SW -> if (settings.preferFfmpegAudio) {
                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            } else {
                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            }
        }

        val allowFallback = when (mode) {
            DecoderMode.HW -> false
            DecoderMode.SW, DecoderMode.HW_SW -> settings.decoderFallback || mode == DecoderMode.HW_SW
        }

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun createRenderers(
                eventHandler: Handler,
                videoRendererEventListener: VideoRendererEventListener,
                audioRendererEventListener: AudioRendererEventListener,
                textRendererOutput: TextOutput,
                metadataRendererOutput: MetadataOutput,
            ): Array<Renderer> {
                val base = super.createRenderers(
                    eventHandler,
                    videoRendererEventListener,
                    audioRendererEventListener,
                    textRendererOutput,
                    metadataRendererOutput,
                )
                return base.map { renderer ->
                    when (renderer.trackType) {
                        C.TRACK_TYPE_VIDEO -> SyncOffsetRenderer(renderer) {
                            syncOffsets.audioDelayMs * 1_000L
                        }
                        C.TRACK_TYPE_TEXT -> SyncOffsetRenderer(renderer) {
                            -syncOffsets.subtitleDelayMs * 1_000L
                        }
                        else -> renderer
                    }
                }.toTypedArray()
            }
        }.apply {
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
            // Lite mode: tight memory footprint tuned for 2–3 GB RAM devices
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 5_000,
                    /* maxBufferMs = */ 15_000,
                    /* bufferForPlaybackMs = */ 1_000,
                    /* bufferForPlaybackAfterRebufferMs = */ 2_000,
                )
                .setTargetBufferBytes(12 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .setBackBuffer(0, false)
                .build()
        } else {
            // Normal mode: smooth 4K playback with a 48 MB RAM cap to prevent OOM on 3–4 GB devices
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 15_000,
                    /* maxBufferMs = */ 45_000,
                    /* bufferForPlaybackMs = */ 1_500,
                    /* bufferForPlaybackAfterRebufferMs = */ 3_000,
                )
                .setTargetBufferBytes(48 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .setBackBuffer(8_000, true)
                .build()
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
            .apply {
                skipSilenceEnabled = settings.skipSilence
                setPlaybackSpeed(settings.defaultSpeed.coerceIn(0.25f, 4.0f))
            }
    }
}
