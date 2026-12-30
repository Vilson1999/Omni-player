package com.example.data

import android.media.MediaCodecList
import android.os.Build
import com.example.playback.CodecEngineAdapter

/**
 * Inspects real device MediaCodec decoders and FFmpeg software extension availability.
 */
object CodecInspector {

    fun friendlyCodecName(mimeType: String): String {
        val lower = mimeType.lowercase()
        return when {
            lower.contains("av01") || lower.contains("av1") -> "AV1"
            lower.contains("hevc") || lower.contains("h265") -> "H.265 / HEVC"
            lower.contains("avc") || lower.contains("h264") -> "H.264 / AVC"
            lower.contains("vp9") -> "VP9"
            lower.contains("vp8") -> "VP8"
            lower.contains("dolby-vision") -> "Dolby Vision"
            lower.contains("mp4v") -> "MPEG-4"
            lower.contains("mpeg2") -> "MPEG-2"
            lower.contains("iamf") -> "IAMF (Spatial)"
            lower.contains("mha1") || lower.contains("mhm1") || lower.contains("mpegh") -> "MPEG-H 3D"
            lower.contains("opus") -> "Opus"
            lower.contains("flac") -> "FLAC"
            lower.contains("eac3-joc") -> "Dolby Atmos / E-AC-3"
            lower.contains("eac3") -> "E-AC-3"
            lower.contains("ac3") -> "AC-3"
            lower.contains("dts") -> "DTS"
            lower.contains("truehd") -> "TrueHD"
            lower.contains("alac") -> "ALAC"
            lower.contains("vorbis") -> "Vorbis"
            lower.contains("mp4a") || lower.contains("aac") -> "AAC"
            lower.contains("mpeg") -> "MP3"
            lower.contains("raw") || lower.contains("pcm") -> "PCM"
            lower.contains("wma") -> "WMA"
            lower.contains("amr") -> "AMR"
            else -> mimeType.substringAfter('/').uppercase()
        }
    }

    fun isFfmpegExtensionAvailable(): Boolean = CodecEngineAdapter.isAvailable()

    fun getFfmpegVersion(): String = CodecEngineAdapter.getVersion()

    fun getCodecEngineLabel(): String = CodecEngineAdapter.engineLabel

    fun getVideoDecoderSummary(): String = CodecEngineAdapter.videoDecoderSummary

    fun hasSoftwareVideoDecoder(): Boolean = CodecEngineAdapter.hasSoftwareVideoDecoder

    fun scanDeviceDecoders(): List<CodecDiagnostic> {
        val results = mutableListOf<CodecDiagnostic>()
        val seen = mutableSetOf<String>()
        val list = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos

        for (info in list) {
            if (info.isEncoder) continue
            val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.isHardwareAccelerated
            } else {
                !info.name.lowercase().startsWith("omx.google.") &&
                    !info.name.lowercase().startsWith("c2.android.")
            }
            for (type in info.supportedTypes) {
                val isVideo = type.startsWith("video/")
                val isAudio = type.startsWith("audio/")
                if (!isVideo && !isAudio) continue
                val key = "${info.name}|$type"
                if (!seen.add(key)) continue
                results.add(
                    CodecDiagnostic(
                        name = info.name,
                        mimeType = type,
                        category = friendlyCodecName(type),
                        isHardware = isHw,
                        isVideo = isVideo,
                    )
                )
            }
        }

        // Add active codec engine's bundled software decoders (NextLib video+audio or Jellyfin audio-only)
        results.addAll(CodecEngineAdapter.bundledDiagnostics())

        return results.sortedWith(compareByDescending<CodecDiagnostic> { it.isVideo }.thenByDescending { it.isHardware }.thenBy { it.category })
    }
}
