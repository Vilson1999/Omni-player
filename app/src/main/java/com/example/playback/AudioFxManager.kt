package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.data.AppSettings

/**
 * Manages real Android AudioEffect DSP (5-band Equalizer, Bass Boost, Virtualizer, Loudness Enhancer)
 * bound to the active ExoPlayer audioSessionId.
 */
class AudioFxManager {
    private var currentSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    var minLevelMb: Short = -1500
        private set
    var maxLevelMb: Short = 1500
        private set

    fun attachToSession(sessionId: Int, settings: AppSettings) {
        if (sessionId <= 0) return
        if (sessionId == currentSessionId && equalizer != null) {
            applySettings(settings)
            return
        }
        release()
        currentSessionId = sessionId
        runCatching {
            equalizer = Equalizer(0, sessionId).also { eq ->
                eq.bandLevelRange?.let { range ->
                    minLevelMb = range[0]
                    maxLevelMb = range[1]
                }
            }
        }
        runCatching {
            bassBoost = BassBoost(0, sessionId)
        }
        runCatching {
            virtualizer = Virtualizer(0, sessionId)
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId)
        }
        applySettings(settings)
    }

    private var swipeBoostMb: Int = 0
    private var lastSettings: AppSettings = AppSettings()

    fun setSwipeVolumeBoostFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        swipeBoostMb = (clamped * 1500f).toInt()
        applyLoudness(lastSettings)
    }

    private fun applyLoudness(settings: AppSettings) {
        loudnessEnhancer?.let { le ->
            runCatching {
                val baseGain = if (settings.loudnessBoostEnabled) settings.loudnessBoostMb.coerceIn(0, 1200) else 0
                val gain = maxOf(baseGain, swipeBoostMb)
                le.enabled = gain > 0
                le.setTargetGain(gain)
            }
        }
    }

    fun applySettings(settings: AppSettings) {
        lastSettings = settings
        equalizer?.let { eq ->
            runCatching {
                eq.enabled = settings.eqEnabled
                val bands = eq.numberOfBands.toInt().coerceAtLeast(0)
                for (i in 0 until minOf(bands, settings.eqBandGainsMb.size)) {
                    val level = settings.eqBandGainsMb[i]
                        .coerceIn(minLevelMb.toInt(), maxLevelMb.toInt())
                        .toShort()
                    eq.setBandLevel(i.toShort(), level)
                }
            }
        }
        bassBoost?.let { bb ->
            runCatching {
                val strength = settings.bassBoostStrength.coerceIn(0, 1000).toShort()
                bb.enabled = settings.eqEnabled && strength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(strength)
                }
            }
        }
        virtualizer?.let { v ->
            runCatching {
                val strength = settings.virtualizerStrength.coerceIn(0, 1000).toShort()
                v.enabled = settings.eqEnabled && strength > 0
                if (v.strengthSupported) {
                    v.setStrength(strength)
                }
            }
        }
        applyLoudness(settings)
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        currentSessionId = 0
    }
}
