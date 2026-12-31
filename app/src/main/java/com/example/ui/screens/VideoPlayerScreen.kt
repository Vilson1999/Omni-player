package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.data.AppSettings
import com.example.data.AspectRatioMode
import com.example.data.BookmarkEntity
import com.example.data.MediaItemEntity
import com.example.data.SubtitleEdgeStyle
import com.example.data.TrackInfo
import com.example.playback.FramePreviewHelper
import com.example.playback.PlaybackUiState
import com.example.playback.VideoOrientation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    player: ExoPlayer,
    playbackState: PlaybackUiState,
    settings: AppSettings,
    isInPipMode: Boolean,
    bookmarksFlow: Flow<List<BookmarkEntity>>,
    onClose: (keepAudio: Boolean) -> Unit,
    onEnterPip: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onStepFrame: (Boolean) -> Unit,
    onSetTemporaryBoost: (Boolean, Float) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleMute: () -> Unit,
    onSetVolumeBoostPercent: (Int) -> Unit,
    onJumpToQueueItem: (MediaItemEntity) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onSetSpeedPitch: (Float, Float) -> Unit,
    onSetAbLoop: () -> Unit,
    onClearAbLoop: () -> Unit,
    onSetSleepMinutes: (Int?) -> Unit,
    onSelectAudioTrack: (TrackInfo) -> Unit,
    onSelectSubtitleTrack: (TrackInfo?) -> Unit,
    onAttachExternalSubtitle: (android.net.Uri) -> Unit,
    onUpdateSubtitleDelay: (Long) -> Unit,
    onUpdateAudioDelay: (Long) -> Unit,
    onAddBookmark: (Long, String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val coroutineScope = rememberCoroutineScope()

    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary
    val boostAmber = Color(0xFFFFB74D)

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var aspectRatioMode by remember { mutableStateOf(settings.defaultAspectRatio) }
    var isLandscape by remember { mutableStateOf(false) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var activePopup by remember { mutableStateOf(PlayerPopup.NONE) }

    // Clock & real dynamic battery state (refreshes every 30s while controls are visible)
    var clockText by remember { mutableStateOf(currentClockText()) }
    var battery by remember { mutableStateOf(readBatterySnapshot(context)) }
    LaunchedEffect(controlsVisible) {
        while (controlsVisible) {
            clockText = currentClockText()
            battery = readBatterySnapshot(context)
            delay(30_000L)
        }
    }

    // Video transforms
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var customScaleX by remember { mutableFloatStateOf(1f) }
    var customScaleY by remember { mutableFloatStateOf(1f) }
    var isResizeLinked by remember { mutableStateOf(true) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var isMirrored by remember { mutableStateOf(false) }
    var nightDimStrength by remember { mutableFloatStateOf(0f) }
    var warmthTintStrength by remember { mutableFloatStateOf(0f) }
    var isBoostActive by remember { mutableStateOf(false) }

    var virtualVolume by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume +
                ((playbackState.volumeBoostPercent - 100) / 100f).coerceIn(0f, 1f),
        )
    }

    // Scrubbing & thumbnail preview (shared between slider and horizontal swipe-seek)
    var isScrubbing by remember { mutableStateOf(false) }
    var resumeAfterScrub by remember { mutableStateOf(false) }
    var scrubPosMs by remember { mutableFloatStateOf(0f) }
    var scrubPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Gesture HUD state
    var hudMode by remember { mutableStateOf(HudMode.NONE) }
    var hudValue by remember { mutableFloatStateOf(0f) }
    var hudSeekDeltaMs by remember { mutableLongStateOf(0L) }
    var hudSeekTargetMs by remember { mutableLongStateOf(0L) }
    var hudVersion by remember { mutableIntStateOf(0) }
    var isHorizontalDragging by remember { mutableStateOf(false) }
    var gesturePreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Cumulative double-tap seek + center play/pause flash
    var doubleTapAccumulatedSec by remember { mutableIntStateOf(0) }
    var lastDoubleTapDir by remember { mutableIntStateOf(0) } // -1 left, +1 right
    var lastDoubleTapAtMs by remember { mutableLongStateOf(0L) }
    var doubleTapFlashIsPlaying by remember { mutableStateOf(false) }

    // Delayed buffering spinner (suppresses brief single-frame flash on fast seeks)
    var showDelayedBuffering by remember { mutableStateOf(false) }
    LaunchedEffect(playbackState.isBuffering) {
        if (playbackState.isBuffering) {
            delay(280L)
            showDelayedBuffering = true
        } else {
            showDelayedBuffering = false
        }
    }

    val bookmarks by bookmarksFlow.collectAsState(initial = emptyList())
    val item = playbackState.currentItem
    val isPrivate = item?.isPrivateVault == true
    var manualOrientationOverride by remember(item?.id) { mutableStateOf<Boolean?>(null) }

    // Auto-dismiss any open popup when entering Picture-in-Picture mode
    LaunchedEffect(isInPipMode) {
        if (isInPipMode) {
            activePopup = PlayerPopup.NONE
            hudMode = HudMode.NONE
            isHorizontalDragging = false
        }
    }

    // Auto portrait / landscape rotation matching the video's true displayed dimensions
    LaunchedEffect(item?.id, playbackState.videoOrientation, manualOrientationOverride, isInPipMode, settings.autoRotateToVideo) {
        if (isInPipMode) return@LaunchedEffect
        val targetLandscape = when (manualOrientationOverride) {
            true -> true
            false -> false
            null -> {
                if (!settings.autoRotateToVideo) return@LaunchedEffect
                when (playbackState.videoOrientation) {
                    VideoOrientation.LANDSCAPE -> true
                    VideoOrientation.PORTRAIT -> false
                    VideoOrientation.UNKNOWN -> return@LaunchedEffect
                }
            }
        }
        isLandscape = targetLandscape
        activity?.requestedOrientation = if (targetLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
    }

    // Thumbnail preview while dragging bottom seekbar
    LaunchedEffect(isScrubbing, scrubPosMs.toLong() / 2000L, item?.uriString, settings.isLiteMode, settings.showSeekPreviewThumbnails) {
        if (isScrubbing && item != null && !settings.isLiteMode && settings.showSeekPreviewThumbnails) {
            scrubPreviewBitmap = FramePreviewHelper.getScrubFrame(
                context = context,
                uriString = item.uriString,
                positionMs = scrubPosMs.toLong(),
                isLiteMode = settings.isLiteMode,
            )
        } else if (!isScrubbing || !settings.showSeekPreviewThumbnails) {
            scrubPreviewBitmap = null
        }
    }

    // Thumbnail preview while horizontal swipe-seeking
    LaunchedEffect(isHorizontalDragging, hudSeekTargetMs / 2000L, item?.uriString, settings.isLiteMode, settings.showSeekPreviewThumbnails) {
        if (isHorizontalDragging && item != null && !settings.isLiteMode && settings.showSeekPreviewThumbnails) {
            gesturePreviewBitmap = FramePreviewHelper.getScrubFrame(
                context = context,
                uriString = item.uriString,
                positionMs = hudSeekTargetMs,
                isLiteMode = settings.isLiteMode,
            )
        } else if (!isHorizontalDragging || !settings.showSeekPreviewThumbnails) {
            gesturePreviewBitmap = null
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onAttachExternalSubtitle(uri) }

    BackHandler {
        when {
            activePopup != PlayerPopup.NONE -> activePopup = PlayerPopup.NONE
            isLocked -> isLocked = false
            kotlin.math.abs(zoomScale - 1f) > 0.05f -> {
                zoomScale = 1f; panOffsetX = 0f; panOffsetY = 0f
            }
            else -> onClose(false)
        }
    }

    DisposableEffect(view, settings.keepScreenOn, isPrivate, settings.vaultFlagSecure) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            if (settings.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (isPrivate && settings.vaultFlagSecure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            val w = activity?.window
            if (w != null) {
                WindowCompat.getInsetsController(w, view).show(WindowInsetsCompat.Type.systemBars())
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (!(isPrivate && settings.vaultFlagSecure)) w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                // Always restore system brightness when leaving the player
                val lp = w.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = lp
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(
        controlsVisible,
        playbackState.isPlaying,
        lastInteraction,
        isLocked,
        activePopup,
        isScrubbing,
        isHorizontalDragging,
        settings.controlsAutoHideSec,
    ) {
        if (controlsVisible && playbackState.isPlaying && !isLocked &&
            activePopup == PlayerPopup.NONE && !isScrubbing && !isHorizontalDragging
        ) {
            delay(settings.controlsAutoHideSec.coerceIn(2, 15) * 1000L)
            controlsVisible = false
        }
    }

    // Never auto-clear HudMode.SEEK while the user is actively holding/dragging horizontally
    LaunchedEffect(hudVersion, isHorizontalDragging) {
        if (hudMode != HudMode.NONE && hudMode != HudMode.BOOST && !isHorizontalDragging) {
            delay(900L)
            if (!isHorizontalDragging) {
                hudMode = HudMode.NONE
                doubleTapAccumulatedSec = 0
                lastDoubleTapDir = 0
            }
        }
    }

    fun bumpInteraction() {
        lastInteraction = System.currentTimeMillis()
    }

    fun adjustBrightness(deltaFraction: Float) {
        val window = activity?.window ?: return
        val lp = window.attributes
        val current = if (lp.screenBrightness in 0f..1f) lp.screenBrightness else 0.5f
        val next = (current + deltaFraction).coerceIn(0.02f, 1f)
        lp.screenBrightness = next
        window.attributes = lp
        hudMode = HudMode.BRIGHTNESS
        hudValue = next
        hudVersion++
    }

    fun adjustVolumeWithBoost(deltaFraction: Float) {
        val maxVirtual = (settings.maxVolumeBoostPercent.coerceIn(100, 200) / 100f)
        val next = (virtualVolume + deltaFraction * 1.4f).coerceIn(0f, maxVirtual)
        virtualVolume = next
        if (next <= 1f) {
            val step = (next * maxVolume).toInt().coerceIn(0, maxVolume)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0)
            if (playbackState.volumeBoostPercent > 100) onSetVolumeBoostPercent(100)
        } else {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0)
            val pct = (next * 100f).toInt().coerceIn(100, settings.maxVolumeBoostPercent.coerceIn(100, 200))
            onSetVolumeBoostPercent(pct)
        }
        hudMode = HudMode.VOLUME
        hudValue = next
        hudVersion++
    }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val shownPosMs = when {
        isHorizontalDragging -> hudSeekTargetMs.coerceIn(0L, durationMs)
        isScrubbing -> scrubPosMs.toLong().coerceIn(0L, durationMs)
        else -> playbackState.positionMs.coerceIn(0L, durationMs)
    }
    val hasSyncOffset = playbackState.audioDelayMs != 0L || (item?.subtitleDelayMs ?: 0L) != 0L
    val isCustomSizeActive = kotlin.math.abs(customScaleX - 1f) > 0.005f || kotlin.math.abs(customScaleY - 1f) > 0.005f
    val hasImageAdjust = isMirrored || nightDimStrength > 0f || warmthTintStrength > 0f || kotlin.math.abs(zoomScale - 1f) > 0.03f || isCustomSizeActive

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black).clipToBounds()) {
        val isCompact = maxWidth < 520.dp
        val isCurrentlyLandscape = maxWidth > maxHeight
        val isRotatedFromOriginal = when (playbackState.videoOrientation) {
            VideoOrientation.LANDSCAPE -> !isCurrentlyLandscape
            VideoOrientation.PORTRAIT -> isCurrentlyLandscape
            VideoOrientation.UNKNOWN -> manualOrientationOverride != null
        }

        val needsTransform = kotlin.math.abs(zoomScale - 1f) > 0.01f || isMirrored || isCustomSizeActive
        val forcedAspect = when (aspectRatioMode) {
            AspectRatioMode.RATIO_16_9 -> 16f / 9f
            AspectRatioMode.RATIO_4_3 -> 4f / 3f
            AspectRatioMode.RATIO_21_9 -> 21f / 9f
            else -> null
        }
        val aspectModifier = if (forcedAspect != null) {
            Modifier.align(Alignment.Center).aspectRatio(forcedAspect)
        } else {
            Modifier.fillMaxSize()
        }
        val surfaceModifier = if (needsTransform) {
            aspectModifier.graphicsLayer {
                scaleX = zoomScale * customScaleX * (if (isMirrored) -1f else 1f)
                scaleY = zoomScale * customScaleY
                translationX = panOffsetX
                translationY = panOffsetY
            }
        } else {
            aspectModifier
        }

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    keepScreenOn = settings.keepScreenOn
                }
            },
            update = { playerView ->
                if (playerView.player !== player) playerView.player = player
                playerView.resizeMode = when (aspectRatioMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.RATIO_16_9,
                    AspectRatioMode.RATIO_4_3,
                    AspectRatioMode.RATIO_21_9 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
                playerView.subtitleView?.let { sub ->
                    val edgeType = when (settings.subtitleEdgeStyle) {
                        SubtitleEdgeStyle.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
                        SubtitleEdgeStyle.OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
                        SubtitleEdgeStyle.DROP_SHADOW -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
                        SubtitleEdgeStyle.RAISED -> CaptionStyleCompat.EDGE_TYPE_RAISED
                    }
                    sub.setStyle(
                        CaptionStyleCompat(
                            Color(settings.subtitleColorPreset.colorHex).toArgb(),
                            Color.Black.copy(alpha = settings.subtitleBgOpacity).toArgb(),
                            android.graphics.Color.TRANSPARENT,
                            edgeType,
                            android.graphics.Color.BLACK,
                            if (settings.subtitleBoldText) android.graphics.Typeface.DEFAULT_BOLD else null,
                        ),
                    )
                    sub.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, settings.subtitleFontSizeSp)
                    sub.setBottomPaddingFraction(settings.subtitleBottomMarginFraction.coerceIn(0.02f, 0.30f))
                }
            },
            modifier = surfaceModifier,
        )

        if (nightDimStrength > 0f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = nightDimStrength.coerceIn(0f, 0.72f))))
        }
        if (warmthTintStrength > 0f) {
            Box(Modifier.fillMaxSize().background(boostAmber.copy(alpha = (warmthTintStrength * 0.28f).coerceIn(0f, 0.28f))))
        }

        if (!isInPipMode) {
            VideoPlayerGestureLayer(
                isLocked = isLocked,
                zoomScale = zoomScale,
                settings = settings,
                playbackState = playbackState,
                durationMs = durationMs,
                onToggleControls = { controlsVisible = !controlsVisible; bumpInteraction() },
                onDoubleTapSeek = { isForward, skipMs ->
                    val dir = if (isForward) 1 else -1
                    val now = System.currentTimeMillis()
                    val stepSec = (skipMs / 1000L).toInt().coerceAtLeast(1)
                    if (lastDoubleTapDir == dir && now - lastDoubleTapAtMs <= 900L) {
                        doubleTapAccumulatedSec += stepSec
                    } else {
                        doubleTapAccumulatedSec = stepSec
                    }
                    lastDoubleTapDir = dir
                    lastDoubleTapAtMs = now
                    onSeekBy(if (isForward) skipMs else -skipMs)
                    hudSeekDeltaMs = if (isForward) skipMs else -skipMs
                    hudMode = if (isForward) HudMode.SKIP_FWD else HudMode.SKIP_BACK
                    hudVersion++
                },
                onDoubleTapPlayPause = {
                    val willPlay = !playbackState.isPlaying
                    doubleTapFlashIsPlaying = willPlay
                    onTogglePlay()
                    hudMode = HudMode.PLAY_PAUSE_FLASH
                    hudVersion++
                },
                onBoostChange = { active ->
                    if (active) {
                        isBoostActive = true
                        hudMode = HudMode.BOOST
                        onSetTemporaryBoost(true, settings.longPressBoostSpeed)
                    } else if (isBoostActive) {
                        isBoostActive = false
                        hudMode = HudMode.NONE
                        onSetTemporaryBoost(false, 1f)
                    }
                },
                onZoomPanChange = { nextZoom, panXDelta, panYDelta, showHud ->
                    zoomScale = nextZoom
                    if (nextZoom <= 1.02f) {
                        panOffsetX = 0f; panOffsetY = 0f
                    } else {
                        val maxX = constraints.maxWidth * (nextZoom - 1f) * 0.5f
                        val maxY = constraints.maxHeight * (nextZoom - 1f) * 0.5f
                        panOffsetX = (panOffsetX + panXDelta).coerceIn(-maxX, maxX)
                        panOffsetY = (panOffsetY + panYDelta).coerceIn(-maxY, maxY)
                    }
                    if (showHud) {
                        hudMode = HudMode.ZOOM
                        hudValue = nextZoom
                        hudVersion++
                    }
                },
                onBrightnessDragStart = {},
                onBrightnessDelta = { adjustBrightness(it) },
                onVolumeDragStart = {
                    val sysFrac = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
                    val boostFrac = ((playbackState.volumeBoostPercent - 100) / 100f).coerceIn(0f, 1f)
                    virtualVolume = if (sysFrac >= 0.99f && boostFrac > 0f) 1f + boostFrac else sysFrac
                },
                onVolumeDelta = { adjustVolumeWithBoost(it) },
                onHorizontalSeekStart = {
                    isHorizontalDragging = true
                    resumeAfterScrub = playbackState.isPlaying
                    if (playbackState.isPlaying) player.pause()
                    hudSeekDeltaMs = 0L
                    hudSeekTargetMs = playbackState.positionMs
                    hudMode = HudMode.SEEK
                },
                onHorizontalSeekUpdate = { deltaMs, targetMs ->
                    hudSeekDeltaMs = deltaMs
                    hudSeekTargetMs = targetMs
                    hudMode = HudMode.SEEK
                },
                onHorizontalSeekCommit = { targetMs ->
                    val shouldResume = resumeAfterScrub
                    resumeAfterScrub = false
                    isHorizontalDragging = false
                    onSeekTo(targetMs)
                    if (shouldResume) player.play()
                    hudMode = HudMode.NONE
                },
                onHorizontalSeekCancel = {
                    val shouldResume = resumeAfterScrub
                    resumeAfterScrub = false
                    isHorizontalDragging = false
                    if (shouldResume) player.play()
                    hudMode = HudMode.NONE
                },
            )
        }

        VideoPlayerHudOverlays(
            hudMode = hudMode,
            hudValue = hudValue,
            hudSeekDeltaMs = hudSeekDeltaMs,
            hudSeekTargetMs = hudSeekTargetMs,
            doubleTapAccumulatedSec = doubleTapAccumulatedSec,
            doubleTapFlashIsPlaying = doubleTapFlashIsPlaying,
            durationMs = durationMs,
            isBoostActive = isBoostActive,
            isLocked = isLocked,
            controlsVisible = controlsVisible,
            isInPipMode = isInPipMode,
            showDelayedBuffering = showDelayedBuffering,
            zoomScale = zoomScale,
            aspectRatioMode = aspectRatioMode,
            gesturePreviewBitmap = gesturePreviewBitmap,
            settings = settings,
            playbackState = playbackState,
            themePrimary = themePrimary,
            boostAmber = boostAmber,
            onResetZoom = { zoomScale = 1f; panOffsetX = 0f; panOffsetY = 0f },
            onUnlock = { isLocked = false; bumpInteraction() },
            onTryDecoder = { mode -> onUpdateSettings { it.copy(decoderMode = mode) } },
            onClose = { onClose(false) },
        )

        // Show default bottom progress bar during horizontal swipe seek; keep video clear during custom resize
        VideoPlayerControlsOverlay(
            visible = ((controlsVisible && !isLocked && !isInPipMode) || (isHorizontalDragging && !isLocked && !isInPipMode)) &&
                activePopup != PlayerPopup.CUSTOM_RESIZE,
            item = item,
            playbackState = playbackState,
            settings = settings,
            durationMs = durationMs,
            shownPosMs = shownPosMs,
            isScrubbing = isScrubbing || isHorizontalDragging,
            isHorizontalSeeking = isHorizontalDragging,
            seekDeltaMs = hudSeekDeltaMs,
            scrubPreviewBitmap = if (isHorizontalDragging) gesturePreviewBitmap else scrubPreviewBitmap,
            clockText = clockText,
            battery = battery,
            isRotatedFromOriginal = isRotatedFromOriginal,
            aspectRatioMode = aspectRatioMode,
            isCustomSizeActive = isCustomSizeActive,
            themePrimary = themePrimary,
            boostAmber = boostAmber,
            onClose = { onClose(false) },
            onOpenPopup = { activePopup = it },
            onLock = { isLocked = true },
            onToggleMute = onToggleMute,
            onTogglePlay = onTogglePlay,
            onSkipPrev = onSkipPrev,
            onSkipNext = onSkipNext,
            onStepFrame = onStepFrame,
            onScrubChange = { nextPos ->
                if (!isScrubbing) {
                    resumeAfterScrub = playbackState.isPlaying
                    if (playbackState.isPlaying) player.pause()
                }
                isScrubbing = true
                scrubPosMs = nextPos
                bumpInteraction()
            },
            onScrubFinish = {
                val shouldResume = resumeAfterScrub
                val target = scrubPosMs.toLong()
                resumeAfterScrub = false
                isScrubbing = false
                onSeekTo(target)
                if (shouldResume) player.play()
            },
            onToggleRemainingTime = { onUpdateSettings { it.copy(showRemainingTime = !it.showRemainingTime) }; bumpInteraction() },
            onCycleRepeat = onCycleRepeat,
            onEnterPip = onEnterPip,
            onRotate = {
                val nextLandscape = !isCurrentlyLandscape
                manualOrientationOverride = nextLandscape
                isLandscape = nextLandscape
                activity?.requestedOrientation = if (nextLandscape) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                }
                bumpInteraction()
            },
            onCycleAspect = {
                val list = AspectRatioMode.entries
                aspectRatioMode = list[(list.indexOf(aspectRatioMode) + 1) % list.size]
                customScaleX = 1f
                customScaleY = 1f
                if (aspectRatioMode == AspectRatioMode.FIT) {
                    zoomScale = 1f; panOffsetX = 0f; panOffsetY = 0f
                }
                hudMode = HudMode.ASPECT
                hudVersion++
                bumpInteraction()
            },
            onOpenResizeList = { activePopup = PlayerPopup.RESIZE_LIST },
            onBumpInteraction = ::bumpInteraction,
        )

        if (!isInPipMode) {
            PlayerPopupsHost(
                activePopup = activePopup,
                isCompact = isCompact,
                item = item,
                isPrivate = isPrivate,
                playbackState = playbackState,
                settings = settings,
                bookmarks = bookmarks,
                aspectRatioMode = aspectRatioMode,
                customScaleX = customScaleX,
                customScaleY = customScaleY,
                isResizeLinked = isResizeLinked,
                zoomScale = zoomScale,
                isMirrored = isMirrored,
                nightDimStrength = nightDimStrength,
                warmthTintStrength = warmthTintStrength,
                hasSyncOffset = hasSyncOffset,
                hasImageAdjust = hasImageAdjust,
                themePrimary = themePrimary,
                themeSecondary = themeSecondary,
                context = context,
                coroutineScope = coroutineScope,
                onSelectPopup = { activePopup = it },
                onOpenSubtitlePicker = { subtitlePicker.launch(arrayOf("*/*")) },
                onCloseToAudio = { onClose(true) },
                onSeekTo = onSeekTo,
                onCycleRepeat = onCycleRepeat,
                onSetAbLoop = onSetAbLoop,
                onClearAbLoop = onClearAbLoop,
                onSetSleepMinutes = onSetSleepMinutes,
                onJumpToQueueItem = onJumpToQueueItem,
                onMoveQueueItem = onMoveQueueItem,
                onSelectAudioTrack = onSelectAudioTrack,
                onSelectSubtitleTrack = onSelectSubtitleTrack,
                onSetSpeedPitch = onSetSpeedPitch,
                onUpdateAudioDelay = onUpdateAudioDelay,
                onUpdateSubtitleDelay = onUpdateSubtitleDelay,
                onAddBookmark = onAddBookmark,
                onDeleteBookmark = onDeleteBookmark,
                onAspectRatioChange = { mode ->
                    aspectRatioMode = mode
                    customScaleX = 1f
                    customScaleY = 1f
                    if (mode == AspectRatioMode.FIT) {
                        zoomScale = 1f; panOffsetX = 0f; panOffsetY = 0f
                    }
                    hudMode = HudMode.ASPECT
                    hudVersion++
                },
                onCustomResizeStep = { dir ->
                    val (nx, ny) = applyCustomResizeStep(
                        currentScaleX = customScaleX,
                        currentScaleY = customScaleY,
                        direction = dir,
                        linked = isResizeLinked,
                    )
                    customScaleX = nx
                    customScaleY = ny
                },
                onToggleResizeLink = { isResizeLinked = !isResizeLinked },
                onResetCustomResize = { customScaleX = 1f; customScaleY = 1f },
                onZoomChange = { z ->
                    zoomScale = z
                    if (z <= 1.02f) { panOffsetX = 0f; panOffsetY = 0f }
                },
                onMirroredChange = { isMirrored = it },
                onNightDimChange = { nightDimStrength = it },
                onWarmthChange = { warmthTintStrength = it },
                onResetTransform = {
                    isMirrored = false; nightDimStrength = 0f; warmthTintStrength = 0f
                    zoomScale = 1f; customScaleX = 1f; customScaleY = 1f; panOffsetX = 0f; panOffsetY = 0f
                },
                onUpdateSettings = onUpdateSettings,
            )
        }
    }
}
