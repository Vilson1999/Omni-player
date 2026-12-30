package com.example.playback

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.metadata.MetadataOutput
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.video.VideoRendererEventListener
import com.example.data.CodecDiagnostic
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory

/**
 * NextLib Media3 codec adapter (bundles FFmpeg video + audio decoders, dav1d AV1, and libass/bitmap subtitle extensions).
 */
@OptIn(UnstableApi::class)
object CodecEngineAdapter {

    const val engineId: String = "nextlib"
    const val engineLabel: String = "NextLib (Video + Audio)"
    const val videoDecoderSummary: String = "FFmpeg SW + dav1d AV1"
    const val hasSoftwareVideoDecoder: Boolean = true

    fun buildRenderersFactory(
        context: Context,
        syncOffsets: PlaybackSyncOffsets,
        floatAudioOutput: Boolean = true,
    ): DefaultRenderersFactory {
        return object : NextRenderersFactory(context) {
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
            setEnableAudioFloatOutput(floatAudioOutput)
            setEnableAudioTrackPlaybackParams(true)
            setAllowedVideoJoiningTimeMs(3_000L)
        }
    }

    fun isFfmpegPreferredAudioMime(mimeType: String): Boolean {
        val lower = mimeType.lowercase()
        return lower.contains("ac3") ||
            lower.contains("eac3") ||
            lower.contains("dts") ||
            lower.contains("true-hd") ||
            lower.contains("truehd") ||
            lower.contains("alac") ||
            lower.contains("flac") ||
            lower.contains("wma")
    }

    fun isAvailable(): Boolean {
        return try {
            val clazz = Class.forName("io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegLibrary")
            val method = clazz.getMethod("isAvailable")
            method.invoke(null) as? Boolean ?: false
        } catch (_: Throwable) {
            runCatching {
                Class.forName("io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory")
                true
            }.getOrDefault(false)
        }
    }

    fun getVersion(): String {
        val reflected = runCatching {
            val clazz = Class.forName("io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegLibrary")
            val method = clazz.getMethod("getVersion")
            (method.invoke(null) as? String)?.takeIf { it.isNotBlank() }
        }.getOrNull()
        return reflected ?: if (isAvailable()) "NextLib 1.11.1-0.19.0" else "Unavailable"
    }

    fun bundledDiagnostics(): List<CodecDiagnostic> {
        if (!isAvailable()) return emptyList()
        val version = getVersion()
        val videoFormats = listOf(
            "video/avc" to "H.264 / AVC",
            "video/hevc" to "H.265 / HEVC",
            "video/x-vnd.on2.vp8" to "VP8",
            "video/x-vnd.on2.vp9" to "VP9",
            "video/av01" to "AV1 (dav1d)",
            "video/mpeg2" to "MPEG-2",
            "video/mp4v-es" to "MPEG-4",
        )
        val audioFormats = listOf(
            "audio/ac3" to "AC-3",
            "audio/eac3" to "E-AC-3",
            "audio/vnd.dts" to "DTS",
            "audio/true-hd" to "TrueHD",
            "audio/flac" to "FLAC",
            "audio/opus" to "Opus",
            "audio/alac" to "ALAC",
            "audio/vorbis" to "Vorbis",
            "audio/mpeg" to "MP3",
            "audio/mp4a-latm" to "AAC",
            "audio/3gpp" to "AMR",
            "audio/x-ms-wma" to "WMA",
        )
        return videoFormats.map { (mime, cat) ->
            CodecDiagnostic(
                name = "nextlib.ffmpeg.video ($version)",
                mimeType = mime,
                category = cat,
                isHardware = false,
                isVideo = true,
            )
        } + audioFormats.map { (mime, cat) ->
            CodecDiagnostic(
                name = "nextlib.ffmpeg.audio ($version)",
                mimeType = mime,
                category = cat,
                isHardware = false,
                isVideo = false,
            )
        }
    }
}
