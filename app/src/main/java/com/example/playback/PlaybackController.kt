package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.common.Format
import com.example.data.ActiveMediaDiagnostics
import com.example.data.AppSettings
import com.example.data.CodecInspector
import com.example.data.DecoderMode
import com.example.data.MediaItemEntity
import com.example.data.MediaKind
import com.example.data.MediaRepository
import com.example.data.TrackInfo
import com.example.data.formatFileSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

enum class VideoOrientation { UNKNOWN, PORTRAIT, LANDSCAPE }

fun resolveVideoOrientation(width: Int, height: Int, rotationDegrees: Int = 0): VideoOrientation {
    if (width <= 0 || height <= 0) return VideoOrientation.UNKNOWN
    val normalizedRotation = ((rotationDegrees % 360) + 360) % 360
    val swap = normalizedRotation == 90 || normalizedRotation == 270
    val displayW = if (swap) height else width
    val displayH = if (swap) width else height
    return if (displayW > displayH) VideoOrientation.LANDSCAPE else VideoOrientation.PORTRAIT
}

/**
 * Resolves true display dimensions from ExoPlayer's VideoSize without relying on
 * deprecated VideoSize.unappliedRotationDegrees and without double-swapping when
 * Media3 has already rotated the surface dimensions.
 */
fun resolveDisplayedVideoSize(
    videoWidth: Int,
    videoHeight: Int,
    formatWidth: Int,
    formatHeight: Int,
    formatRotationDegrees: Int,
): Pair<Int, Int> {
    if (videoWidth <= 0 || videoHeight <= 0) return 0 to 0
    val normalizedRotation = ((formatRotationDegrees % 360) + 360) % 360
    val rotationSwaps = normalizedRotation == 90 || normalizedRotation == 270
    val looksUnrotated = rotationSwaps &&
        formatWidth > 0 && formatHeight > 0 &&
        videoWidth == formatWidth && videoHeight == formatHeight
    return if (looksUnrotated) videoHeight to videoWidth else videoWidth to videoHeight
}

data class PlaybackUiState(
    val currentItem: MediaItemEntity? = null,
    val queue: List<MediaItemEntity> = emptyList(),
    val queueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isAudioMode: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleEnabled: Boolean = false,
    val audioTracks: List<TrackInfo> = emptyList(),
    val subtitleTracks: List<TrackInfo> = emptyList(),
    val subtitlesDisabled: Boolean = false,
    val diagnostics: ActiveMediaDiagnostics = ActiveMediaDiagnostics(),
    val errorMessage: String? = null,
    val abLoopAMs: Long? = null,
    val abLoopBMs: Long? = null,
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerEndOfTrack: Boolean = false,
    val audioDelayMs: Long = 0L,
    val isMuted: Boolean = false,
    val volumeBoostPercent: Int = 100,
    val activeDecoderMode: DecoderMode = DecoderMode.HW,
    val decoderFallbackNotice: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoOrientation: VideoOrientation = VideoOrientation.UNKNOWN,
)

@OptIn(UnstableApi::class)
class PlaybackController(
    private val context: Context,
    private val repository: MediaRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioFx = AudioFxManager()
    private val syncOffsets = PlaybackSyncOffsets()

    private var currentSettings: AppSettings = AppSettings()
    private var lastNonZeroVolume: Float = 1f
    var player: ExoPlayer = PlayerFactory.buildExoPlayer(context, currentSettings, syncOffsets)
        private set

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var fallbackNoticeJob: Job? = null
    private var isUiVisible: Boolean = true
    private var activeDecoderMode: DecoderMode = DecoderFallbackChain.initialMode()
    private val attemptedDecoderModes = mutableSetOf(DecoderFallbackChain.initialMode())
    private var lastVideoDecoderName: String = "—"
    private var lastVideoDecoderHw: Boolean? = null
    private var lastAudioDecoderName: String = "—"
    private var droppedFramesCount: Int = 0
    private var lastFormatWidth: Int = 0
    private var lastFormatHeight: Int = 0
    private var lastFormatRotationDegrees: Int = 0
    private var lastSeekTargetMs: Long = 0L
    private var lastSeekAtMs: Long = 0L
    private var onPlayerSwapped: ((ExoPlayer) -> Unit)? = null
    private var mediaControllerFuture: ListenableFuture<MediaController>? = null

    fun setPlayerSwappedListener(listener: ((ExoPlayer) -> Unit)?) {
        onPlayerSwapped = listener
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startProgressLoop()
            } else {
                // Stop polling immediately when paused to save CPU & battery
                progressJob?.cancel()
                progressJob = null
                saveCurrentPositionNow()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = player.duration.coerceAtLeast(0L),
                    errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage,
                )
            }
            if (playbackState == Player.STATE_READY) {
                audioFx.attachToSession(player.audioSessionId, currentSettings)
                refreshTracksAndDiagnostics()
                checkUnsupportedTracksAndFallback()
            }
            if (playbackState == Player.STATE_ENDED && _state.value.sleepTimerEndOfTrack) {
                _state.update { it.copy(sleepTimerEndOfTrack = false, sleepTimerRemainingMs = null) }
                player.pause()
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (audioSessionId > 0) {
                audioFx.attachToSession(audioSessionId, currentSettings)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val idx = player.currentMediaItemIndex
            val queue = _state.value.queue
            val nextEntity = queue.getOrNull(idx)
            if (_state.value.sleepTimerEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                player.pause()
                _state.update { it.copy(sleepTimerEndOfTrack = false, sleepTimerRemainingMs = null) }
            }
            droppedFramesCount = 0
            lastFormatWidth = 0
            lastFormatHeight = 0
            lastFormatRotationDegrees = 0
            val nextOrient = if (nextEntity != null && nextEntity.width > 0 && nextEntity.height > 0) {
                resolveVideoOrientation(nextEntity.width, nextEntity.height)
            } else {
                VideoOrientation.UNKNOWN
            }
            _state.update {
                it.copy(
                    currentItem = nextEntity ?: it.currentItem,
                    queueIndex = idx,
                    abLoopAMs = null,
                    abLoopBMs = null,
                    diagnostics = it.diagnostics.copy(droppedFrames = 0),
                    videoWidth = nextEntity?.width ?: 0,
                    videoHeight = nextEntity?.height ?: 0,
                    videoOrientation = nextOrient,
                )
            }
            refreshTracksAndDiagnostics()
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                val (displayW, displayH) = resolveDisplayedVideoSize(
                    videoWidth = videoSize.width,
                    videoHeight = videoSize.height,
                    formatWidth = lastFormatWidth,
                    formatHeight = lastFormatHeight,
                    formatRotationDegrees = lastFormatRotationDegrees,
                )
                val orient = resolveVideoOrientation(displayW, displayH, 0)
                _state.update {
                    it.copy(
                        videoWidth = displayW,
                        videoHeight = displayH,
                        videoOrientation = orient,
                    )
                }
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            refreshTracksAndDiagnostics()
            if (player.playbackState == Player.STATE_READY) {
                checkUnsupportedTracksAndFallback()
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (DecoderFallbackChain.isRecoverableDecoderError(error.errorCode)) {
                if (tryNextDecoderFallback("decoder error")) {
                    return
                }
            }
            val msg = when (error.errorCode) {
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
                -> "Playback failed after trying HW, HW+SW, and SW decoders (${error.errorCodeName})."
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "File not found or permission expired. Re-import the media file."
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> "Offline player: only local on-device media files are supported."
                else -> error.localizedMessage ?: "Playback failed (${error.errorCodeName})."
            }
            _state.update { it.copy(errorMessage = msg, isPlaying = false, isBuffering = false) }
        }
    }

    private val analyticsListener = object : AnalyticsListener {
        override fun onVideoDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            lastVideoDecoderName = decoderName
            val lower = decoderName.lowercase()
            lastVideoDecoderHw = !lower.startsWith("c2.android.") &&
                !lower.startsWith("omx.google.") &&
                !lower.contains("ffmpeg") &&
                !lower.contains("libdav1d") &&
                !lower.contains("dav1d")
            refreshTracksAndDiagnostics()
        }

        override fun onAudioDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            lastAudioDecoderName = decoderName
            refreshTracksAndDiagnostics()
        }

        override fun onVideoInputFormatChanged(
            eventTime: AnalyticsListener.EventTime,
            format: Format,
            decoderReuseEvaluation: DecoderReuseEvaluation?,
        ) {
            if (format.width > 0 && format.height > 0) {
                lastFormatWidth = format.width
                lastFormatHeight = format.height
                lastFormatRotationDegrees = format.rotationDegrees
            }
            refreshTracksAndDiagnostics()
        }

        override fun onDroppedVideoFrames(
            eventTime: AnalyticsListener.EventTime,
            droppedFrames: Int,
            elapsedMs: Long,
        ) {
            droppedFramesCount += droppedFrames
            _state.update { it.copy(diagnostics = it.diagnostics.copy(droppedFrames = droppedFramesCount)) }
        }
    }

    init {
        attachListeners(player)
    }

    private fun attachListeners(exo: ExoPlayer) {
        exo.addListener(playerListener)
        exo.addAnalyticsListener(analyticsListener)
    }

    fun applySettings(settings: AppSettings) {
        val decoderSettingChanged = settings.decoderMode != currentSettings.decoderMode
        val needsRebuild =
            settings.performanceMode != currentSettings.performanceMode ||
                decoderSettingChanged ||
                settings.preferFfmpegAudio != currentSettings.preferFfmpegAudio ||
                settings.decoderFallback != currentSettings.decoderFallback ||
                settings.asyncCodecQueueing != currentSettings.asyncCodecQueueing ||
                settings.audioOffload != currentSettings.audioOffload ||
                settings.bufferProfile != currentSettings.bufferProfile ||
                settings.floatAudioOutput != currentSettings.floatAudioOutput ||
                settings.frameRateMatching != currentSettings.frameRateMatching ||
                settings.hardwareTunneling != currentSettings.hardwareTunneling ||
                settings.tsNonIdrRecovery != currentSettings.tsNonIdrRecovery ||
                settings.pauseOnHeadsetUnplug != currentSettings.pauseOnHeadsetUnplug

        val prevDefaultAudioDelay = currentSettings.defaultAudioDelayMs
        val prevAudioLang = currentSettings.preferredAudioLanguage
        val prevSubLang = currentSettings.preferredSubtitleLanguage
        currentSettings = settings
        player.skipSilenceEnabled = settings.skipSilence
        player.setSeekParameters(
            if (settings.fastKeyframeSeek) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT
        )
        audioFx.applySettings(settings)
        if (settings.defaultAudioDelayMs != prevDefaultAudioDelay && _state.value.currentItem == null) {
            syncOffsets.audioDelayMs = settings.defaultAudioDelayMs
            _state.update { it.copy(audioDelayMs = settings.defaultAudioDelayMs) }
        }
        if (settings.preferredAudioLanguage != prevAudioLang || settings.preferredSubtitleLanguage != prevSubLang) {
            val builder = player.trackSelectionParameters.buildUpon()
            builder.setPreferredAudioLanguage(settings.preferredAudioLanguage.code.ifBlank { null })
            builder.setPreferredTextLanguage(settings.preferredSubtitleLanguage.code.ifBlank { null })
            player.trackSelectionParameters = builder.build()
        }

        if (needsRebuild && _state.value.currentItem != null) {
            val targetMode = if (decoderSettingChanged) {
                attemptedDecoderModes.clear()
                attemptedDecoderModes.add(settings.decoderMode)
                settings.decoderMode
            } else {
                activeDecoderMode
            }
            rebuildPlayerWithMode(targetMode, notice = null)
        }
    }

    private fun tryNextDecoderFallback(reason: String): Boolean {
        if (!currentSettings.decoderFallback) return false
        val prev = activeDecoderMode
        val next = DecoderFallbackChain.nextFallback(prev) ?: return false
        if (next in attemptedDecoderModes) return false
        attemptedDecoderModes.add(next)
        rebuildPlayerWithMode(
            targetMode = next,
            notice = "${prev.shortLabel} unavailable ($reason) → ${next.shortLabel}",
        )
        return true
    }

    private fun checkUnsupportedTracksAndFallback() {
        val groups = player.currentTracks.groups
        if (groups.isEmpty()) return
        val audioMode = _state.value.isAudioMode

        val videoGroups = groups.filter { it.type == C.TRACK_TYPE_VIDEO }
        val audioGroups = groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        val videoUnsupported = !audioMode && videoGroups.isNotEmpty() && videoGroups.none { it.isSupported }
        val audioUnsupported = audioGroups.isNotEmpty() && audioGroups.none { it.isSupported }

        if (videoUnsupported) {
            tryNextDecoderFallback("unsupported video")
        } else if (audioUnsupported) {
            tryNextDecoderFallback("unsupported audio")
        }
    }

    private fun rebuildPlayerWithMode(targetMode: DecoderMode, notice: String?) {
        val savedItem = _state.value.currentItem
        val savedQueue = _state.value.queue
        val savedIndex = _state.value.queueIndex.coerceAtLeast(0)
        val savedPos = player.currentPosition.coerceAtLeast(0L)
        val wasPlaying = player.playWhenReady || player.isPlaying
        val audioMode = _state.value.isAudioMode
        val speed = _state.value.speed
        val pitch = _state.value.pitch
        val repeatMode = player.repeatMode
        val shuffleEnabled = player.shuffleModeEnabled

        activeDecoderMode = targetMode
        lastVideoDecoderName = "—"
        lastVideoDecoderHw = null
        lastAudioDecoderName = "—"

        player.removeListener(playerListener)
        player.removeAnalyticsListener(analyticsListener)
        player.release()
        audioFx.release()

        player = PlayerFactory.buildExoPlayer(
            context = context,
            settings = currentSettings,
            syncOffsets = syncOffsets,
            modeOverride = targetMode,
        )
        attachListeners(player)
        onPlayerSwapped?.invoke(player)
        player.repeatMode = repeatMode
        player.shuffleModeEnabled = shuffleEnabled
        player.setPlaybackParameters(PlaybackParameters(speed, pitch))

        if (savedQueue.isNotEmpty()) {
            val items = savedQueue.map { buildMediaItem(it) }
            player.setMediaItems(items, savedIndex, savedPos)
            player.prepare()
            player.playWhenReady = wasPlaying
        } else if (savedItem != null) {
            player.setMediaItem(buildMediaItem(savedItem), savedPos)
            player.prepare()
            player.playWhenReady = wasPlaying
        }

        _state.update {
            it.copy(
                isAudioMode = audioMode,
                errorMessage = null,
                activeDecoderMode = targetMode,
                decoderFallbackNotice = notice ?: it.decoderFallbackNotice,
            )
        }
        if (notice != null) {
            scheduleClearFallbackNotice()
        }
    }

    private fun scheduleClearFallbackNotice() {
        fallbackNoticeJob?.cancel()
        fallbackNoticeJob = scope.launch {
            delay(3_500L)
            _state.update { it.copy(decoderFallbackNotice = null) }
        }
    }

    fun playMedia(
        item: MediaItemEntity,
        queue: List<MediaItemEntity> = listOf(item),
        asAudioOnly: Boolean = item.mediaKind == MediaKind.AUDIO,
        startFromBeginning: Boolean = false,
    ) {
        saveCurrentPositionNow()
        val effectiveQueue = if (queue.any { it.id == item.id }) queue else listOf(item)
        val index = effectiveQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        val startPos = if (!startFromBeginning && currentSettings.resumePlayback && item.lastPositionMs > 1_500L &&
            (item.durationMs <= 0L || item.lastPositionMs < item.durationMs - 5_000L)
        ) {
            item.lastPositionMs
        } else 0L

        droppedFramesCount = 0
        lastVideoDecoderName = "—"
        lastVideoDecoderHw = null
        lastAudioDecoderName = "—"

        // Start with the user's preferred decoder mode (defaults to HW) -> auto-fallback HW+SW -> SW
        val initialMode = currentSettings.decoderMode
        attemptedDecoderModes.clear()
        attemptedDecoderModes.add(initialMode)
        if (activeDecoderMode != initialMode) {
            activeDecoderMode = initialMode
            player.removeListener(playerListener)
            player.removeAnalyticsListener(analyticsListener)
            player.release()
            audioFx.release()
            player = PlayerFactory.buildExoPlayer(
                context = context,
                settings = currentSettings,
                syncOffsets = syncOffsets,
                modeOverride = initialMode,
            )
            attachListeners(player)
            onPlayerSwapped?.invoke(player)
        }

        val mediaItems = effectiveQueue.map { buildMediaItem(it) }
        player.setMediaItems(mediaItems, index, startPos)
        player.prepare()
        player.playWhenReady = true
        player.setPlaybackParameters(PlaybackParameters(currentSettings.defaultSpeed, _state.value.pitch))

        syncOffsets.subtitleDelayMs = item.subtitleDelayMs
        if (syncOffsets.audioDelayMs == 0L && currentSettings.defaultAudioDelayMs != 0L) {
            syncOffsets.audioDelayMs = currentSettings.defaultAudioDelayMs
        }

        val initialOrient = if (!asAudioOnly && item.width > 0 && item.height > 0) {
            resolveVideoOrientation(item.width, item.height)
        } else {
            VideoOrientation.UNKNOWN
        }
        lastFormatWidth = 0
        lastFormatHeight = 0
        lastFormatRotationDegrees = 0
        lastSeekAtMs = 0L
        lastSeekTargetMs = startPos

        _state.update {
            it.copy(
                currentItem = item,
                queue = effectiveQueue,
                queueIndex = index,
                isAudioMode = asAudioOnly,
                positionMs = startPos,
                durationMs = item.durationMs,
                speed = currentSettings.defaultSpeed,
                audioDelayMs = syncOffsets.audioDelayMs,
                errorMessage = null,
                abLoopAMs = null,
                abLoopBMs = null,
                activeDecoderMode = initialMode,
                decoderFallbackNotice = null,
                videoWidth = item.width,
                videoHeight = item.height,
                videoOrientation = initialOrient,
            )
        }
        startProgressLoop()
        ensureMediaServiceStarted()
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val seekParams = if (currentSettings.fastKeyframeSeek) {
            SeekParameters.PREVIOUS_SYNC
        } else {
            SeekParameters.EXACT
        }
        player.setSeekParameters(seekParams)
        val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
        val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        lastSeekTargetMs = clamped
        lastSeekAtMs = System.currentTimeMillis()
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        val now = System.currentTimeMillis()
        val basePos = if (now - lastSeekAtMs in 0..450L) lastSeekTargetMs else player.currentPosition.coerceAtLeast(0L)
        seekTo(basePos + deltaMs)
    }

    /**
     * Precision frame step (~1 frame at 24–30 fps = 40ms). Pauses playback cleanly for inspection.
     */
    fun stepFrame(forward: Boolean) {
        if (player.isPlaying) player.pause()
        val delta = if (forward) 40L else -40L
        player.setSeekParameters(SeekParameters.EXACT)
        val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
        val target = player.currentPosition + delta
        val clamped = if (dur > 0L) target.coerceIn(0L, dur) else target.coerceAtLeast(0L)
        lastSeekTargetMs = clamped
        lastSeekAtMs = System.currentTimeMillis()
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun setTemporaryBoostSpeed(active: Boolean, boostSpeed: Float) {
        val target = if (active) boostSpeed.coerceIn(1.25f, 4.0f) else _state.value.speed
        player.setPlaybackParameters(PlaybackParameters(target, _state.value.pitch))
    }

    fun skipNext() {
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        if (player.currentPosition > 4_000L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val next = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = next
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float = _state.value.pitch) {
        val s = speed.coerceIn(0.25f, 4.0f)
        val p = pitch.coerceIn(0.5f, 2.0f)
        player.setPlaybackParameters(PlaybackParameters(s, p))
        _state.update { it.copy(speed = s, pitch = p) }
    }

    fun switchToAudioMode() {
        _state.update { it.copy(isAudioMode = true) }
        ensureMediaServiceStarted()
    }

    fun setAbLoopPoint() {
        val cur = player.currentPosition.coerceAtLeast(0L)
        _state.update { state ->
            when {
                state.abLoopAMs == null -> state.copy(abLoopAMs = cur, abLoopBMs = null)
                state.abLoopBMs == null && cur > state.abLoopAMs + 500L -> state.copy(abLoopBMs = cur)
                else -> state.copy(abLoopAMs = null, abLoopBMs = null)
            }
        }
    }

    fun clearAbLoop() {
        _state.update { it.copy(abLoopAMs = null, abLoopBMs = null) }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (!_state.value.isMuted) {
            player.volume = lastNonZeroVolume.coerceIn(0.1f, 1f)
        }
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingMs = null, sleepTimerEndOfTrack = false) }
            return
        }
        val endMs = minutes * 60_000L
        val baseVolume = if (_state.value.isMuted) 0f else lastNonZeroVolume.coerceIn(0.1f, 1f)
        _state.update { it.copy(sleepTimerRemainingMs = endMs, sleepTimerEndOfTrack = false) }
        sleepTimerJob = scope.launch {
            var remaining = endMs
            val fadeWindowMs = 10_000L
            while (remaining > 0L && isActive) {
                delay(500L)
                remaining -= 500L
                if (remaining in 1..fadeWindowMs && !_state.value.isMuted) {
                    val factor = remaining.toFloat() / fadeWindowMs.toFloat()
                    player.volume = (baseVolume * factor).coerceIn(0.02f, 1f)
                }
                _state.update { it.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0L)) }
            }
            if (isActive) {
                player.pause()
                if (!_state.value.isMuted) {
                    player.volume = baseVolume
                }
                _state.update { it.copy(sleepTimerRemainingMs = null) }
            }
        }
    }

    fun setSleepEndOfTrack() {
        sleepTimerJob?.cancel()
        _state.update { it.copy(sleepTimerRemainingMs = null, sleepTimerEndOfTrack = true) }
    }

    fun selectAudioTrack(track: TrackInfo) {
        val group = player.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .build()
        refreshTracksAndDiagnostics()
    }

    fun selectSubtitleTrack(track: TrackInfo?) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (track == null) {
            builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            _state.update { it.copy(subtitlesDisabled = true) }
        } else {
            val group = player.currentTracks.groups.getOrNull(track.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            _state.update { it.copy(subtitlesDisabled = false) }
        }
        player.trackSelectionParameters = builder.build()
        refreshTracksAndDiagnostics()
    }

    fun attachExternalSubtitle(uri: Uri) {
        val current = _state.value.currentItem ?: return
        val updated = current.copy(subtitleUriString = uri.toString())
        val pos = player.currentPosition.coerceAtLeast(0L)
        val wasPlaying = player.isPlaying
        scope.launch {
            repository.updateSubtitle(current.id, uri.toString(), current.subtitleDelayMs)
        }
        val queue = _state.value.queue.map { if (it.id == current.id) updated else it }
        val idx = queue.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
        player.setMediaItems(queue.map { buildMediaItem(it) }, idx, pos)
        player.prepare()
        player.playWhenReady = wasPlaying
        _state.update { it.copy(currentItem = updated, queue = queue, subtitlesDisabled = false) }
    }

    fun updateSubtitleDelay(delayMs: Long) {
        val current = _state.value.currentItem ?: return
        val clamped = delayMs.coerceIn(-10_000L, 10_000L)
        syncOffsets.subtitleDelayMs = clamped
        val updated = current.copy(subtitleDelayMs = clamped)
        scope.launch {
            repository.updateSubtitle(current.id, current.subtitleUriString, clamped)
        }
        _state.update { it.copy(currentItem = updated) }
    }

    fun updateAudioDelay(delayMs: Long) {
        val clamped = delayMs.coerceIn(-5_000L, 5_000L)
        syncOffsets.audioDelayMs = clamped
        _state.update { it.copy(audioDelayMs = clamped) }
    }

    fun toggleMute() {
        val currentlyMuted = _state.value.isMuted
        if (currentlyMuted) {
            player.volume = lastNonZeroVolume.coerceIn(0.1f, 1f)
            _state.update { it.copy(isMuted = false) }
        } else {
            if (player.volume > 0f) lastNonZeroVolume = player.volume
            player.volume = 0f
            _state.update { it.copy(isMuted = true) }
        }
    }

    fun setVolumeBoostPercent(percent: Int) {
        val clamped = percent.coerceIn(100, 200)
        val extraFraction = (clamped - 100) / 100f
        audioFx.setSwipeVolumeBoostFraction(extraFraction)
        _state.update { it.copy(volumeBoostPercent = clamped) }
    }

    fun updateQueueMove(fromIndex: Int, toIndex: Int) {
        val queue = _state.value.queue
        if (fromIndex !in queue.indices || toIndex !in queue.indices || fromIndex == toIndex) return
        val next = queue.toMutableList()
        val moved = next.removeAt(fromIndex)
        next.add(toIndex, moved)
        player.moveMediaItem(fromIndex, toIndex)
        _state.update {
            it.copy(
                queue = next,
                queueIndex = player.currentMediaItemIndex,
                currentItem = next.getOrNull(player.currentMediaItemIndex),
            )
        }
    }

    fun updateQueueRemove(index: Int) {
        if (index !in _state.value.queue.indices) return
        val newQueue = _state.value.queue.toMutableList().also { it.removeAt(index) }
        player.removeMediaItem(index)
        _state.update {
            it.copy(
                queue = newQueue,
                queueIndex = player.currentMediaItemIndex,
                currentItem = newQueue.getOrNull(player.currentMediaItemIndex),
            )
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun stopAndClear() {
        saveCurrentPositionNow()
        player.stop()
        player.clearMediaItems()
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        _state.value = PlaybackUiState()
    }

    fun saveCurrentPositionNow() {
        val item = _state.value.currentItem ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        if (pos <= 0L) return
        scope.launch(Dispatchers.IO) {
            repository.saveProgress(item.id, pos, item.isPrivateVault)
        }
    }

    fun refreshTracksAndDiagnostics() {
        val audioList = mutableListOf<TrackInfo>()
        val subList = mutableListOf<TrackInfo>()
        var videoFormat: Format? = null
        var audioFormat: Format? = null

        player.currentTracks.groups.forEachIndexed { groupIdx, group ->
            when (group.type) {
                C.TRACK_TYPE_VIDEO -> {
                    for (i in 0 until group.length) {
                        if (group.isTrackSelected(i)) {
                            videoFormat = group.getTrackFormat(i)
                        }
                    }
                }
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val f = group.getTrackFormat(i)
                        val selected = group.isTrackSelected(i)
                        if (selected) audioFormat = f
                        val lang = f.language?.takeIf { it != "und" }?.uppercase(Locale.US) ?: ""
                        val codec = CodecInspector.friendlyCodecName(f.sampleMimeType.orEmpty())
                        val ch = if (f.channelCount > 0) "${f.channelCount}ch" else ""
                        val label = listOfNotNull(
                            f.label?.takeIf { it.isNotBlank() } ?: "Track ${audioList.size + 1}",
                            lang.takeIf { it.isNotBlank() },
                            codec,
                            ch.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                        audioList.add(
                            TrackInfo(
                                groupIndex = groupIdx,
                                trackIndex = i,
                                label = label,
                                language = lang,
                                mimeType = f.sampleMimeType.orEmpty(),
                                channels = f.channelCount.coerceAtLeast(0),
                                sampleRate = f.sampleRate.coerceAtLeast(0),
                                bitrate = f.bitrate.coerceAtLeast(0),
                                isSelected = selected,
                            )
                        )
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val f = group.getTrackFormat(i)
                        val lang = f.language?.takeIf { it != "und" }?.uppercase(Locale.US) ?: ""
                        val label = listOfNotNull(
                            f.label?.takeIf { it.isNotBlank() } ?: "Subtitle ${subList.size + 1}",
                            lang.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                        subList.add(
                            TrackInfo(
                                groupIndex = groupIdx,
                                trackIndex = i,
                                label = label,
                                language = lang,
                                mimeType = f.sampleMimeType.orEmpty(),
                                isSelected = group.isTrackSelected(i),
                            )
                        )
                    }
                }
            }
        }

        val item = _state.value.currentItem
        val vf = videoFormat
        val af = audioFormat
        val diag = ActiveMediaDiagnostics(
            container = item?.containerExt?.uppercase(Locale.US)?.ifBlank { "Auto" } ?: "—",
            videoCodec = vf?.sampleMimeType?.let { CodecInspector.friendlyCodecName(it) } ?: "—",
            videoDecoder = lastVideoDecoderName,
            videoIsHardware = lastVideoDecoderHw,
            resolution = if (vf != null && vf.width > 0 && vf.height > 0) "${vf.width} × ${vf.height}" else "—",
            frameRate = if (vf != null && vf.frameRate > 0f) String.format(Locale.US, "%.2f fps", vf.frameRate) else "—",
            videoBitrate = if (vf != null && vf.bitrate > 0) "${vf.bitrate / 1000} kbps" else formatFileSize(item?.sizeBytes ?: 0L).ifBlank { "—" },
            audioCodec = af?.sampleMimeType?.let { CodecInspector.friendlyCodecName(it) } ?: "—",
            audioDecoder = lastAudioDecoderName,
            audioChannels = when (af?.channelCount) {
                1 -> "Mono (1.0)"
                2 -> "Stereo (2.0)"
                6 -> "5.1 Surround"
                8 -> "7.1 Surround"
                null, -1, 0 -> "—"
                else -> "${af.channelCount} channels"
            },
            audioSampleRate = if (af != null && af.sampleRate > 0) String.format(Locale.US, "%.1f kHz", af.sampleRate / 1000f) else "—",
            audioBitrate = if (af != null && af.bitrate > 0) "${af.bitrate / 1000} kbps" else "—",
            droppedFrames = droppedFramesCount,
        )

        if (vf != null && vf.width > 0 && vf.height > 0) {
            lastFormatWidth = vf.width
            lastFormatHeight = vf.height
            lastFormatRotationDegrees = vf.rotationDegrees
        }
        val resolvedOrient = if (vf != null && vf.width > 0 && vf.height > 0) {
            resolveVideoOrientation(vf.width, vf.height, vf.rotationDegrees)
        } else {
            VideoOrientation.UNKNOWN
        }
        val swapFmt = vf != null && (((vf.rotationDegrees % 360) + 360) % 360 in setOf(90, 270))
        val fmtW = if (vf != null && vf.width > 0) (if (swapFmt) vf.height else vf.width) else 0
        val fmtH = if (vf != null && vf.height > 0) (if (swapFmt) vf.width else vf.height) else 0

        _state.update {
            it.copy(
                audioTracks = audioList,
                subtitleTracks = subList,
                diagnostics = diag,
                durationMs = player.duration.coerceAtLeast(it.durationMs).coerceAtLeast(0L),
                videoWidth = if (it.videoWidth > 0) it.videoWidth else fmtW,
                videoHeight = if (it.videoHeight > 0) it.videoHeight else fmtH,
                videoOrientation = if (it.videoOrientation != VideoOrientation.UNKNOWN) it.videoOrientation else resolvedOrient,
            )
        }
    }

    fun setUiVisible(visible: Boolean) {
        isUiVisible = visible
        if (visible && player.isPlaying) {
            startProgressLoop()
        }
    }

    fun trimIdleResources() {
        if (!player.isPlaying) {
            progressJob?.cancel()
            progressJob = null
            audioFx.release()
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        if (!player.isPlaying) return
        progressJob = scope.launch {
            var lastSavedAt = 0L
            while (isActive && player.isPlaying) {
                val cur = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.coerceAtLeast(0L)
                val st = _state.value
                // Enforce A-B Loop
                if (st.abLoopAMs != null && st.abLoopBMs != null && cur >= st.abLoopBMs) {
                    player.seekTo(st.abLoopAMs)
                }
                // Only emit state updates when position actually moved by >= 200ms (cuts unnecessary Compose recompositions)
                if (kotlin.math.abs(cur - st.positionMs) >= 200L || dur != st.durationMs) {
                    _state.update { it.copy(positionMs = cur, durationMs = dur) }
                }
                val now = System.currentTimeMillis()
                if (now - lastSavedAt >= 5_000L) {
                    lastSavedAt = now
                    saveCurrentPositionNow()
                }
                // Adaptive polling: 1000ms in background/Lite mode, 350ms when actively visible in Normal mode
                val pollMs = when {
                    !isUiVisible -> 1_200L
                    currentSettings.isLiteMode -> 600L
                    else -> 350L
                }
                delay(pollMs)
            }
        }
    }

    private fun buildMediaItem(item: MediaItemEntity): MediaItem {
        val uri = Uri.parse(item.uriString)
        val metadata = if (item.isPrivateVault) {
            // Protect Private Space filenames and thumbnails from appearing on lock-screen notifications
            MediaMetadata.Builder()
                .setTitle("Private Media")
                .setArtist("VortexPlay Vault")
                .setAlbumTitle("")
                .build()
        } else {
            MediaMetadata.Builder()
                .setTitle(item.title)
                .setArtist(item.artist.ifBlank { item.folderName })
                .setAlbumTitle(item.album.ifBlank { "VortexPlay" })
                .setArtworkUri(item.thumbnailPath?.let { Uri.parse("file://$it") })
                .build()
        }

        val builder = MediaItem.Builder()
            .setMediaId(item.id)
            .setUri(uri)
            .setMediaMetadata(metadata)

        if (!item.subtitleUriString.isNullOrBlank()) {
            val subUri = Uri.parse(item.subtitleUriString)
            val subMime = inferSubtitleMime(item.subtitleUriString)
            val config = MediaItem.SubtitleConfiguration.Builder(subUri)
                .setMimeType(subMime)
                .setLanguage("en")
                .setLabel("External Subtitle")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            builder.setSubtitleConfigurations(listOf(config))
        }

        return builder.build()
    }

    private fun inferSubtitleMime(uriStr: String): String {
        val lower = uriStr.lowercase(Locale.US)
        return when {
            lower.contains(".vtt") -> MimeTypes.TEXT_VTT
            lower.contains(".ass") || lower.contains(".ssa") -> MimeTypes.TEXT_SSA
            lower.contains(".ttml") || lower.contains(".xml") -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    private fun ensureMediaServiceStarted() {
        MediaNotificationHelper.ensureChannel(context)
        if (mediaControllerFuture != null) return
        runCatching {
            val token = SessionToken(context, ComponentName(context, VortexMediaService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            mediaControllerFuture = future
            future.addListener(
                {
                    if (future.isCancelled) return@addListener
                    val connected = runCatching { future.get() }.isSuccess
                    if (!connected) {
                        mediaControllerFuture = null
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
        }.onFailure {
            mediaControllerFuture = null
        }
    }

    fun release() {
        saveCurrentPositionNow()
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        mediaControllerFuture?.let { MediaController.releaseFuture(it) }
        mediaControllerFuture = null
        onPlayerSwapped = null
        player.release()
        audioFx.release()
    }
}
