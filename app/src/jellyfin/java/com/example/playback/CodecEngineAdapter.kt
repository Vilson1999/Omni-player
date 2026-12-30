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

/**
 * Jellyfin Media3 FFmpeg codec adapter.
 *
 * Note: Jellyfin's official `org.jellyfin.media3:media3-ffmpeg-decoder` artifact ships FFmpeg
 * audio decoders only. Video decoding uses Android's hardware/platform MediaCodec decoders.
 */
@OptIn(UnstableApi::class)
object CodecEngineAdapter {

    const val engineId: String = "jellyfin"
    const val engineLabel: String = "Jellyfin FFmpeg (Audio)"
    const val videoDecoderSummary: String = "Platform HW/SW (audio-only extension)"
    const val hasSoftwareVideoDecoder: Boolean = false

    fun buildRenderersFactory(
        context: Context,
        syncOffsets: PlaybackSyncOffsets,
        floatAudioOutput: Boolean = true,
    ): DefaultRenderersFactory {
        return object : DefaultRenderersFactory(context) {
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
        return runCatching {
            val clazz = Class.forName("androidx.media3.decoder.ffmpeg.FfmpegLibrary")
            val method = clazz.getMethod("isAvailable")
            method.invoke(null) as? Boolean ?: false
        }.getOrDefault(false)
    }

    fun getVersion(): String {
        return runCatching {
            val clazz = Class.forName("androidx.media3.decoder.ffmpeg.FfmpegLibrary")
            val method = clazz.getMethod("getVersion")
            (method.invoke(null) as? String)?.takeIf { it.isNotBlank() } ?: "Bundled 1.9.0+1"
        }.getOrDefault("Unavailable")
    }

    fun bundledDiagnostics(): List<CodecDiagnostic> {
        if (!isAvailable()) return emptyList()
        val version = getVersion()
        val ffmpegFormats = listOf(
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
            "audio/x-ms-wma" to "WMA",
        )
        return ffmpegFormats.map { (mime, cat) ->
            CodecDiagnostic(
                name = "jellyfin.ffmpeg.audio ($version)",
                mimeType = mime,
                category = cat,
                isHardware = false,
                isVideo = false,
            )
        }
    }
}
