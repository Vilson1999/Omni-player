package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.data.AppSettings
import com.example.data.AspectRatioMode
import com.example.data.BookmarkEntity
import com.example.data.ControlAnimationStyle
import com.example.data.DecoderMode
import com.example.data.MediaItemEntity
import com.example.data.SubtitleEdgeStyle
import com.example.data.TrackInfo
import com.example.data.formatDuration
import com.example.playback.PlaybackUiState
import com.example.ui.components.CodecBadge
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.InfoRow
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HudMode { NONE, BRIGHTNESS, VOLUME, SEEK, SKIP_BACK, SKIP_FWD, BOOST, ZOOM, ASPECT }

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary
    val boostAmber = Color(0xFFFFB74D)

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var aspectRatioMode by remember { mutableStateOf(settings.defaultAspectRatio) }
    var isLandscape by remember { mutableStateOf(false) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Classic MX Player top status (clock & battery) refreshed only while controls are visible
    var clockText by remember { mutableStateOf(currentClock()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }
    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            clockText = currentClock()
            batteryPct = readBatteryPercent(context)
        }
    }

    // Video transforms
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var isMirrored by remember { mutableStateOf(false) }
    var nightDimStrength by remember { mutableFloatStateOf(0f) }
    var warmthTintStrength by remember { mutableFloatStateOf(0f) }
    var isBoostActive by remember { mutableStateOf(false) }

    // Virtual 0.0 -> 2.0 volume level (0..1 = system volume, 1..2 = LoudnessEnhancer boost!)
    var virtualVolume by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume +
                ((playbackState.volumeBoostPercent - 100) / 100f).coerceIn(0f, 1f)
        )
    }

    // Sheets
    var showMoreSheet by remember { mutableStateOf(false) }
    var showDecoderSheet by remember { mutableStateOf(false) }
    var showSyncSheet by remember { mutableStateOf(false) }
    var showSubSheet by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showAdjustSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val anySheetOpen = showMoreSheet || showDecoderSheet || showSyncSheet || showSubSheet ||
        showAudioSheet || showSpeedSheet || showInfoSheet || showBookmarksSheet ||
        showEqSheet || showAdjustSheet || showSleepSheet || showQueueSheet

    // Seekbar drag state
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosMs by remember { mutableFloatStateOf(0f) }

    // Gesture HUD state
    var hudMode by remember { mutableStateOf(HudMode.NONE) }
    var hudValue by remember { mutableFloatStateOf(0f) }
    var hudSeekDeltaMs by remember { mutableLongStateOf(0L) }
    var hudSeekTargetMs by remember { mutableLongStateOf(0L) }
    var hudVersion by remember { mutableIntStateOf(0) }

    val bookmarks by bookmarksFlow.collectAsState(initial = emptyList())
    val item = playbackState.currentItem
    val isPrivate = item?.isPrivateVault == true

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onAttachExternalSubtitle(uri) }

    BackHandler {
        when {
            isLocked -> isLocked = false
            kotlin.math.abs(zoomScale - 1f) > 0.05f -> {
                zoomScale = 1f
                panOffsetX = 0f
                panOffsetY = 0f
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
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(controlsVisible, playbackState.isPlaying, lastInteraction, isLocked, anySheetOpen, settings.controlsAutoHideSec) {
        if (controlsVisible && playbackState.isPlaying && !isLocked && !anySheetOpen) {
            delay(settings.controlsAutoHideSec.coerceIn(2, 15) * 1000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(hudVersion) {
        if (hudMode != HudMode.NONE && hudMode != HudMode.BOOST) {
            delay(900L)
            hudMode = HudMode.NONE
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
    val shownPosMs = if (isScrubbing) scrubPosMs.toLong() else playbackState.positionMs.coerceIn(0L, durationMs)

    val effectiveAnim = if (settings.isLiteMode) ControlAnimationStyle.FADE else settings.controlAnimationStyle
    val enterAnim = when (effectiveAnim) {
        ControlAnimationStyle.FADE -> fadeIn()
        ControlAnimationStyle.SLIDE -> fadeIn() + slideInVertically { it / 16 }
        ControlAnimationStyle.CINEMATIC -> fadeIn() + scaleIn(initialScale = 1.03f)
        ControlAnimationStyle.BOUNCE -> fadeIn() + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    val exitAnim = when (effectiveAnim) {
        ControlAnimationStyle.FADE -> fadeOut()
        ControlAnimationStyle.SLIDE -> fadeOut() + slideOutVertically { it / 16 }
        ControlAnimationStyle.CINEMATIC -> fadeOut() + scaleOut(targetScale = 1.02f)
        ControlAnimationStyle.BOUNCE -> fadeOut() + scaleOut(targetScale = 0.97f)
    }

    val hasSyncOffset = playbackState.audioDelayMs != 0L || (item?.subtitleDelayMs ?: 0L) != 0L
    val hasImageAdjust = isMirrored || nightDimStrength > 0f || warmthTintStrength > 0f || kotlin.math.abs(zoomScale - 1f) > 0.03f

    Box(modifier = Modifier.fillMaxSize().background(Color.Black).clipToBounds()) {
        // Direct GPU hardware overlay when video is untransformed (1x, unmirrored)
        val needsTransform = kotlin.math.abs(zoomScale - 1f) > 0.01f || isMirrored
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
                scaleX = zoomScale * (if (isMirrored) -1f else 1f)
                scaleY = zoomScale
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
                            null,
                        )
                    )
                    sub.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, settings.subtitleFontSizeSp)
                }
            },
            modifier = surfaceModifier,
        )

        if (nightDimStrength > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = nightDimStrength.coerceIn(0f, 0.72f))),
            )
        }
        if (warmthTintStrength > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(boostAmber.copy(alpha = (warmthTintStrength * 0.28f).coerceIn(0f, 0.28f))),
            )
        }

        // MX Player Gesture Layer
        if (!isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked, settings.gestureControls, settings.doubleTapSeekSec, settings.longPressBoostSpeed) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                                bumpInteraction()
                            },
                            onDoubleTap = { offset ->
                                if (isLocked || !settings.gestureControls) return@detectTapGestures
                                val skipMs = settings.doubleTapSeekSec * 1000L
                                when {
                                    offset.x < size.width * 0.35f -> {
                                        onSeekBy(-skipMs)
                                        hudMode = HudMode.SKIP_BACK
                                        hudSeekDeltaMs = -skipMs
                                    }
                                    offset.x > size.width * 0.65f -> {
                                        onSeekBy(skipMs)
                                        hudMode = HudMode.SKIP_FWD
                                        hudSeekDeltaMs = skipMs
                                    }
                                    else -> onTogglePlay()
                                }
                                hudVersion++
                            },
                            onLongPress = {
                                if (!isLocked && settings.gestureControls) {
                                    isBoostActive = true
                                    hudMode = HudMode.BOOST
                                    onSetTemporaryBoost(true, settings.longPressBoostSpeed)
                                }
                            },
                            onPress = {
                                tryAwaitRelease()
                                if (isBoostActive) {
                                    isBoostActive = false
                                    hudMode = HudMode.NONE
                                    onSetTemporaryBoost(false, 1f)
                                }
                            },
                        )
                    }
                    .pointerInput(isLocked, settings.gestureControls, settings.gesturePinchZoom) {
                        if (isLocked || !settings.gestureControls || !settings.gesturePinchZoom) return@pointerInput
                        detectTransformGestures { _, pan, zoom, _ ->
                            val isZooming = zoom != 1f
                            if (isZooming || zoomScale > 1.03f) {
                                val rawZoom = (zoomScale * zoom).coerceIn(0.5f, 4.0f)
                                val nextZoom = if (rawZoom in 0.96f..1.04f && !isZooming) 1f else rawZoom
                                zoomScale = nextZoom
                                if (nextZoom <= 1.02f) {
                                    panOffsetX = 0f
                                    panOffsetY = 0f
                                } else {
                                    val maxX = size.width * (nextZoom - 1f) * 0.5f
                                    val maxY = size.height * (nextZoom - 1f) * 0.5f
                                    panOffsetX = (panOffsetX + pan.x).coerceIn(-maxX, maxX)
                                    panOffsetY = (panOffsetY + pan.y).coerceIn(-maxY, maxY)
                                }
                                if (isZooming) {
                                    hudMode = HudMode.ZOOM
                                    hudValue = nextZoom
                                    hudVersion++
                                }
                            }
                        }
                    }
                    .pointerInput(isLocked, settings.gestureControls, settings.gestureBrightness, settings.gestureVolume, zoomScale, playbackState.volumeBoostPercent, settings.maxVolumeBoostPercent) {
                        if (isLocked || !settings.gestureControls || zoomScale > 1.05f) return@pointerInput
                        detectVerticalDragGestures(
                            onDragStart = {
                                val sysFrac = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
                                val boostFrac = ((playbackState.volumeBoostPercent - 100) / 100f).coerceIn(0f, 1f)
                                virtualVolume = if (sysFrac >= 0.99f && boostFrac > 0f) 1f + boostFrac else sysFrac
                            },
                        ) { change, dragAmount ->
                            val isLeft = change.position.x < size.width * 0.5f
                            val delta = -dragAmount / (size.height * 0.65f)
                            if (isLeft && settings.gestureBrightness) adjustBrightness(delta)
                            else if (!isLeft && settings.gestureVolume) adjustVolumeWithBoost(delta)
                        }
                    }
                    .pointerInput(isLocked, settings.gestureControls, settings.gestureSeek, settings.seekSwipeRangeSec, playbackState.durationMs, zoomScale) {
                        if (isLocked || !settings.gestureControls || !settings.gestureSeek || zoomScale > 1.05f) return@pointerInput
                        var startPos = 0L
                        var cumulative = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startPos = playbackState.positionMs
                                cumulative = 0f
                            },
                            onDragEnd = {
                                if (hudMode == HudMode.SEEK) onSeekTo(hudSeekTargetMs)
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                cumulative += dragAmount
                                val ratio = cumulative / size.width.coerceAtLeast(1)
                                val deltaMs = (ratio * settings.seekSwipeRangeSec * 1000f).toLong()
                                val target = (startPos + deltaMs).coerceIn(0L, durationMs)
                                hudSeekDeltaMs = target - startPos
                                hudSeekTargetMs = target
                                hudMode = HudMode.SEEK
                                hudVersion++
                            },
                        )
                    },
            )
        }

        // Long-press Speed Boost chip
        AnimatedVisibility(
            visible = isBoostActive && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 18.dp),
        ) {
            Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.78f)) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.FastForward, null, tint = themePrimary, modifier = Modifier.size(16.dp))
                    Text("${settings.longPressBoostSpeed}×", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Pinch-to-Zoom Reset Pill
        if (kotlin.math.abs(zoomScale - 1f) > 0.05f && !isInPipMode) {
            Surface(
                onClick = { zoomScale = 1f; panOffsetX = 0f; panOffsetY = 0f },
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 60.dp, end = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.ZoomIn, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("${(zoomScale * 100f).toInt()}% Reset", style = TechMonoStyle, color = Color.White)
                }
            }
        }

        // Left Brightness Bar (MX Player style)
        AnimatedVisibility(
            visible = hudMode == HudMode.BRIGHTNESS && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 28.dp),
        ) {
            CleanVerticalHud(
                icon = Icons.Rounded.Brightness6,
                fraction = hudValue.coerceIn(0f, 1f),
                label = "${(hudValue * 100).toInt()}%",
                accent = Color.White,
            )
        }

        // Right Volume / 200% Boost Bar (MX Player style)
        AnimatedVisibility(
            visible = hudMode == HudMode.VOLUME && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp),
        ) {
            val isBoosted = hudValue > 1.01f
            CleanVerticalHud(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                fraction = (hudValue / 2f).coerceIn(0f, 1f),
                label = "${(hudValue * 100).toInt()}%",
                accent = if (isBoosted) boostAmber else Color.White,
                subLabel = if (isBoosted) "BOOST" else null,
            )
        }

        // Clean Center Seek / Double-Tap / Zoom / Crop HUD
        AnimatedVisibility(
            visible = (hudMode == HudMode.SEEK || hudMode == HudMode.SKIP_BACK || hudMode == HudMode.SKIP_FWD ||
                hudMode == HudMode.ZOOM || hudMode == HudMode.ASPECT) && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.Black.copy(alpha = 0.72f)) {
                when (hudMode) {
                    HudMode.SEEK -> {
                        val sign = if (hudSeekDeltaMs >= 0) "+" else "-"
                        Column(
                            modifier = Modifier.width(190.dp).padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(formatDuration(hudSeekTargetMs), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text("[$sign${formatDuration(kotlin.math.abs(hudSeekDeltaMs))}]", style = TechMonoStyle, color = themePrimary)
                            LinearProgressIndicator(
                                progress = { (hudSeekTargetMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) },
                                color = themePrimary,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                            )
                        }
                    }
                    HudMode.ZOOM -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("${(hudValue * 100f).toInt()}%", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(if (hudValue > 1.02f) "ZOOM / PAN" else if (hudValue < 0.98f) "SHRUNK" else "ORIGINAL", style = TechMonoStyle, color = themePrimary)
                        }
                    }
                    HudMode.ASPECT -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Rounded.AspectRatio, null, tint = themePrimary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(aspectRatioMode.label, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    HudMode.SKIP_BACK -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Replay10, null, tint = Color.White, modifier = Modifier.size(26.dp))
                            Text("-${settings.doubleTapSeekSec}s", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                    HudMode.SKIP_FWD -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Forward10, null, tint = Color.White, modifier = Modifier.size(26.dp))
                            Text("+${settings.doubleTapSeekSec}s", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                    else -> Unit
                }
            }
        }

        if (playbackState.isBuffering && !isInPipMode) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.align(Alignment.Center).size(44.dp))
        }

        if (playbackState.errorMessage != null && !isInPipMode) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Playback Error (${settings.decoderMode.shortLabel})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                    Text(playbackState.errorMessage, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (settings.decoderMode != DecoderMode.HW_SW) {
                            Button(onClick = { onUpdateSettings { it.copy(decoderMode = DecoderMode.HW_SW) } }) { Text("Try HW+SW") }
                        }
                        if (settings.decoderMode != DecoderMode.SW) {
                            OutlinedButton(onClick = { onUpdateSettings { it.copy(decoderMode = DecoderMode.SW) } }) { Text("Try SW") }
                        }
                    }
                    OutlinedButton(onClick = { onClose(false) }) { Text("Back") }
                }
            }
        }

        // Kids Lock / Screen Lock Floating Unlock Button (MX Player top-left style)
        if (isLocked && controlsVisible && !isInPipMode) {
            Surface(
                onClick = { isLocked = false; bumpInteraction() },
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 18.dp, start = 18.dp)
                    .testTag("player_unlock_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock", tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Unlock", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }

        // Clean, Simple MX Player Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isInPipMode,
            enter = enterAnim,
            exit = exitAnim,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // ── Top Bar: Back · Title · Clock/Battery · Decoder · Audio · Subs · More ──
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)))
                        .statusBarsPadding()
                        .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onClose(false) }, modifier = Modifier.testTag("player_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = item?.title ?: "Video",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                    )
                    // Subtle Clock & Battery (classic MX Player touch)
                    if (settings.showClockAndBattery) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(end = 6.dp),
                        ) {
                            Icon(Icons.Rounded.BatteryFull, contentDescription = "Battery", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(14.dp))
                            Text("$batteryPct%", style = TechMonoStyle, color = Color.White.copy(alpha = 0.75f))
                            Text("•", style = TechMonoStyle, color = Color.White.copy(alpha = 0.4f))
                            Text(clockText, style = TechMonoStyle, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    // Decoder Pill (opens HW / HW+SW / SW picker)
                    Surface(
                        onClick = { showDecoderSheet = true; bumpInteraction() },
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.45f)),
                        modifier = Modifier.padding(end = 2.dp).testTag("player_decoder_cycle_pill"),
                    ) {
                        Text(
                            text = if (settings.decoderMode == DecoderMode.HW_SW) "HW+" else settings.decoderMode.shortLabel,
                            style = TechMonoStyle,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(onClick = { showAudioSheet = true; bumpInteraction() }) {
                        Icon(Icons.Rounded.Audiotrack, contentDescription = "Audio track", tint = Color.White)
                    }
                    IconButton(onClick = { showSubSheet = true; bumpInteraction() }) {
                        Icon(
                            Icons.Rounded.Subtitles,
                            contentDescription = "Subtitles",
                            tint = if (!playbackState.subtitlesDisabled && playbackState.subtitleTracks.any { it.isSelected }) themePrimary else Color.White,
                        )
                    }
                    IconButton(onClick = { showMoreSheet = true; bumpInteraction() }, modifier = Modifier.testTag("player_more_button")) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = Color.White)
                    }
                }

                // ── Center Minimal Transport: Prev · Play/Pause · Next ──
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    if (settings.showFrameStepButtons && !playbackState.isPlaying) {
                        IconButton(onClick = { onStepFrame(false); bumpInteraction() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous frame", tint = Color.White.copy(0.85f), modifier = Modifier.size(30.dp))
                        }
                    }
                    IconButton(onClick = { onSkipPrev(); bumpInteraction() }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                    Surface(
                        onClick = { onTogglePlay(); bumpInteraction() },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.48f),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.55f)),
                        modifier = Modifier.size(72.dp).testTag("player_play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(42.dp),
                            )
                        }
                    }
                    IconButton(onClick = { onSkipNext(); bumpInteraction() }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                    if (settings.showFrameStepButtons && !playbackState.isPlaying) {
                        IconButton(onClick = { onStepFrame(true); bumpInteraction() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next frame", tint = Color.White.copy(0.85f), modifier = Modifier.size(30.dp))
                        }
                    }
                }

                // ── Bottom Bar: Clean Seekbar + Classic MX Player Action Row ──
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                        .navigationBarsPadding()
                        .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                ) {
                    // Seekbar
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(formatDuration(shownPosMs), style = TimecodeMonoStyle, color = Color.White)
                        Slider(
                            value = shownPosMs.toFloat(),
                            onValueChange = { isScrubbing = true; scrubPosMs = it; bumpInteraction() },
                            onValueChangeFinished = { isScrubbing = false; onSeekTo(scrubPosMs.toLong()) },
                            valueRange = 0f..durationMs.toFloat(),
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = themePrimary,
                                activeTrackColor = themePrimary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                            ),
                        )
                        Surface(
                            onClick = { onUpdateSettings { it.copy(showRemainingTime = !it.showRemainingTime) }; bumpInteraction() },
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Transparent,
                        ) {
                            val rightText = if (settings.showRemainingTime) {
                                "-${formatDuration((durationMs - shownPosMs).coerceAtLeast(0L))}"
                            } else {
                                formatDuration(durationMs)
                            }
                            Text(rightText, style = TimecodeMonoStyle, color = Color.White.copy(0.85f), modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
                        }
                    }

                    // Classic MX Player single bottom action row (clean & balanced)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { isLocked = true }) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Lock screen", tint = Color.White)
                            }
                            IconButton(onClick = { onToggleMute(); bumpInteraction() }) {
                                Icon(
                                    imageVector = if (playbackState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (playbackState.isMuted) "Unmute" else "Mute",
                                    tint = if (playbackState.isMuted) boostAmber else Color.White,
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Surface(
                                onClick = { showSyncSheet = true; bumpInteraction() },
                                shape = RoundedCornerShape(50),
                                color = if (hasSyncOffset) themePrimary.copy(alpha = 0.24f) else Color.Transparent,
                                modifier = Modifier.testTag("player_sync_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = "A/V Sync", tint = if (hasSyncOffset) themePrimary else Color.White, modifier = Modifier.size(18.dp))
                                    Text("Sync", style = MaterialTheme.typography.labelMedium, color = if (hasSyncOffset) themePrimary else Color.White)
                                }
                            }
                            Surface(
                                onClick = { showSpeedSheet = true; bumpInteraction() },
                                shape = RoundedCornerShape(50),
                                color = if (playbackState.speed != 1f) themePrimary.copy(alpha = 0.24f) else Color.Transparent,
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.2g×", playbackState.speed),
                                    style = TechMonoStyle,
                                    color = if (playbackState.speed != 1f) themePrimary else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onCycleRepeat(); bumpInteraction() }) {
                                Icon(
                                    imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    contentDescription = "Repeat mode",
                                    tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) themePrimary else Color.White,
                                )
                            }
                            IconButton(onClick = onEnterPip) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in picture", tint = Color.White)
                            }
                            IconButton(onClick = {
                                isLandscape = !isLandscape
                                activity?.requestedOrientation = if (isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                bumpInteraction()
                            }) {
                                Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate screen", tint = if (isLandscape) themePrimary else Color.White)
                            }
                            IconButton(onClick = {
                                val list = AspectRatioMode.entries
                                aspectRatioMode = list[(list.indexOf(aspectRatioMode) + 1) % list.size]
                                if (aspectRatioMode == AspectRatioMode.FIT) {
                                    zoomScale = 1f
                                    panOffsetX = 0f
                                    panOffsetY = 0f
                                }
                                hudMode = HudMode.ASPECT
                                hudVersion++
                                bumpInteraction()
                            }) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "Aspect ratio (${aspectRatioMode.label})", tint = if (aspectRatioMode != AspectRatioMode.FIT) themePrimary else Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Decoder Mode Picker Sheet (MX Player HW / HW+ / SW) ──
    if (showDecoderSheet) {
        ModalBottomSheet(onDismissRequest = { showDecoderSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Decoder Mode", style = MaterialTheme.typography.headlineSmall)
                DecoderMode.entries.forEach { mode ->
                    val selected = settings.decoderMode == mode
                    Surface(
                        onClick = {
                            onUpdateSettings { it.copy(decoderMode = mode) }
                            showDecoderSheet = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = themePrimary)
                        }
                    }
                }
            }
        }
    }

    // ── Live Audio & Subtitle Sync Sheet (MX Player style!) ──
    if (showSyncSheet) {
        val audioDelay = playbackState.audioDelayMs
        val subDelay = item?.subtitleDelayMs ?: 0L
        ModalBottomSheet(onDismissRequest = { showSyncSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Audio & Subtitle Sync", style = MaterialTheme.typography.headlineSmall)

                val audioSign = if (audioDelay >= 0) "+" else ""
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Audio Delay", style = MaterialTheme.typography.titleSmall)
                    Text("${audioSign}${audioDelay} ms", style = TechMonoStyle, color = if (audioDelay != 0L) themePrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "Negative (-) pulls lagging Bluetooth audio earlier. Positive (+) delays early audio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = audioDelay.toFloat().coerceIn(-3000f, 3000f),
                    onValueChange = { onUpdateAudioDelay((it / 25f).toLong() * 25L) },
                    valueRange = -3000f..3000f,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(-500L to "-500", -100L to "-100", -50L to "-50", 0L to "Reset", 50L to "+50", 100L to "+100", 500L to "+500").forEach { (delta, lbl) ->
                        FilterChip(
                            selected = delta == 0L && audioDelay == 0L,
                            onClick = { onUpdateAudioDelay(if (delta == 0L) 0L else audioDelay + delta) },
                            label = { Text(lbl) },
                        )
                    }
                }
                OutlinedButton(
                    onClick = { onUpdateSettings { it.copy(defaultAudioDelayMs = audioDelay) } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save ${audioSign}${audioDelay} ms as Default (Bluetooth)")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                val subSign = if (subDelay >= 0) "+" else ""
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtitle Delay", style = MaterialTheme.typography.titleSmall)
                    Text("${subSign}${subDelay} ms", style = TechMonoStyle, color = if (subDelay != 0L) themeSecondary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(-500L to "-500", -100L to "-100", 0L to "Reset", 100L to "+100", 500L to "+500").forEach { (delta, lbl) ->
                        FilterChip(
                            selected = delta == 0L && subDelay == 0L,
                            onClick = { onUpdateSubtitleDelay(if (delta == 0L) 0L else subDelay + delta) },
                            label = { Text(lbl) },
                        )
                    }
                }
            }
        }
    }

    // ── More Options Sheet (Clean MX Player Tool Grid) ──
    if (showMoreSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Player Options", style = MaterialTheme.typography.headlineSmall)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 3,
                ) {
                    MoreOptionTile(Icons.Rounded.Sync, "A/V Sync", hasSyncOffset, Modifier.weight(1f)) { showMoreSheet = false; showSyncSheet = true }
                    MoreOptionTile(Icons.Rounded.GraphicEq, "Equalizer", settings.eqEnabled, Modifier.weight(1f)) { showMoreSheet = false; showEqSheet = true }
                    MoreOptionTile(Icons.Rounded.Speed, "Speed", playbackState.speed != 1f, Modifier.weight(1f)) { showMoreSheet = false; showSpeedSheet = true }
                    MoreOptionTile(Icons.Rounded.Tune, "Display", hasImageAdjust, Modifier.weight(1f)) { showMoreSheet = false; showAdjustSheet = true }
                    val abActive = playbackState.abLoopAMs != null
                    MoreOptionTile(Icons.Rounded.Repeat, if (abActive) "A–B On" else "A–B Loop", abActive, Modifier.weight(1f)) { showMoreSheet = false; onSetAbLoop() }
                    MoreOptionTile(Icons.Rounded.Bedtime, "Sleep", playbackState.sleepTimerRemainingMs != null, Modifier.weight(1f)) { showMoreSheet = false; showSleepSheet = true }
                    MoreOptionTile(Icons.Rounded.BookmarkAdd, "Marks (${bookmarks.size})", bookmarks.isNotEmpty(), Modifier.weight(1f)) { showMoreSheet = false; showBookmarksSheet = true }
                    MoreOptionTile(Icons.AutoMirrored.Rounded.QueueMusic, "Queue (${playbackState.queue.size})", false, Modifier.weight(1f)) { showMoreSheet = false; showQueueSheet = true }
                    if (!isPrivate && settings.backgroundVideoAudio) {
                        MoreOptionTile(Icons.Rounded.Headphones, "Play Audio", false, Modifier.weight(1f)) { showMoreSheet = false; onClose(true) }
                    }
                    MoreOptionTile(Icons.Rounded.Info, "Media Info", false, Modifier.weight(1f)) { showMoreSheet = false; showInfoSheet = true }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // ── Video Image Adjustments Sheet ──
    if (showAdjustSheet) {
        ModalBottomSheet(onDismissRequest = { showAdjustSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Display & Image", style = MaterialTheme.typography.headlineSmall)
                Text("Crop / Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioMode.entries.forEach { mode ->
                        FilterChip(
                            selected = aspectRatioMode == mode,
                            onClick = {
                                aspectRatioMode = mode
                                if (mode == AspectRatioMode.FIT) {
                                    zoomScale = 1f; panOffsetX = 0f; panOffsetY = 0f
                                }
                            },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Text("Zoom: ${(zoomScale * 100f).toInt()}%", style = TechMonoStyle)
                Slider(
                    value = zoomScale,
                    onValueChange = {
                        zoomScale = it
                        if (it <= 1.02f) { panOffsetX = 0f; panOffsetY = 0f }
                    },
                    valueRange = 0.5f..4.0f,
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Flip, null, tint = themePrimary)
                        Column {
                            Text("Mirror / Flip Horizontal", style = MaterialTheme.typography.titleSmall)
                            Text("Flip video left-to-right", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = isMirrored, onCheckedChange = { isMirrored = it })
                }
                Text("Night Screen Dimmer: ${(nightDimStrength * 100).toInt()}%", style = TechMonoStyle)
                Slider(value = nightDimStrength, onValueChange = { nightDimStrength = it }, valueRange = 0f..0.7f)
                Text("Warmth / Eye-Comfort Tint: ${(warmthTintStrength * 100).toInt()}%", style = TechMonoStyle)
                Slider(value = warmthTintStrength, onValueChange = { warmthTintStrength = it }, valueRange = 0f..1f)
                OutlinedButton(
                    onClick = { isMirrored = false; nightDimStrength = 0f; warmthTintStrength = 0f; zoomScale = 1f; panOffsetX = 0f; panOffsetY = 0f },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Reset Video Transform") }
            }
        }
    }

    if (showSleepSheet) {
        ModalBottomSheet(onDismissRequest = { showSleepSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Sleep Timer", style = MaterialTheme.typography.headlineSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = playbackState.sleepTimerRemainingMs == null, onClick = { onSetSleepMinutes(null); showSleepSheet = false }, label = { Text("Off") })
                    listOf(10, 15, 30, 45, 60, 90).forEach { mins ->
                        FilterChip(selected = false, onClick = { onSetSleepMinutes(mins); showSleepSheet = false }, label = { Text("$mins min") })
                    }
                }
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp)) {
                Text("Playlist Queue (${playbackState.queue.size})", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(8.dp))
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(playbackState.queue) { idx, qItem ->
                        val active = idx == playbackState.queueIndex
                        Surface(
                            onClick = { onJumpToQueueItem(qItem); showQueueSheet = false },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(qItem.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (active) {
                                    CodecBadge("NOW", accent = themePrimary)
                                    Spacer(Modifier.width(4.dp))
                                }
                                IconButton(onClick = { onMoveQueueItem(idx, idx - 1) }, enabled = idx > 0) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveQueueItem(idx, idx + 1) }, enabled = idx < playbackState.queue.lastIndex) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubSheet) {
        ModalBottomSheet(onDismissRequest = { showSubSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Subtitles", style = MaterialTheme.typography.headlineSmall)
                Button(onClick = { subtitlePicker.launch(arrayOf("*/*")); showSubSheet = false }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Subtitle (.srt / .vtt / .ass)")
                }
                TrackRow("Disable subtitles", playbackState.subtitlesDisabled) { onSelectSubtitleTrack(null); showSubSheet = false }
                playbackState.subtitleTracks.forEach { tr ->
                    TrackRow(tr.label, !playbackState.subtitlesDisabled && tr.isSelected) { onSelectSubtitleTrack(tr); showSubSheet = false }
                }
                Text("Size: ${settings.subtitleFontSizeSp.toInt()} sp", style = TechMonoStyle)
                Slider(value = settings.subtitleFontSizeSp, onValueChange = { v -> onUpdateSettings { it.copy(subtitleFontSizeSp = v) } }, valueRange = 12f..32f)
                OutlinedButton(onClick = { showSubSheet = false; showSyncSheet = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Synchronize Subtitles (${item?.subtitleDelayMs ?: 0L} ms)")
                }
            }
        }
    }

    if (showAudioSheet) {
        ModalBottomSheet(onDismissRequest = { showAudioSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Audio", style = MaterialTheme.typography.headlineSmall)
                if (playbackState.audioTracks.isEmpty()) {
                    Text("No alternate audio tracks detected.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    playbackState.audioTracks.forEach { tr ->
                        TrackRow(tr.label, tr.isSelected) { onSelectAudioTrack(tr); showAudioSheet = false }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { showAudioSheet = false; showSyncSheet = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync")
                    }
                    OutlinedButton(onClick = { showAudioSheet = false; showEqSheet = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("EQ & Boost")
                    }
                }
            }
        }
    }

    if (showSpeedSheet) {
        ModalBottomSheet(onDismissRequest = { showSpeedSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Playback Speed", style = MaterialTheme.typography.headlineSmall)
                Text("${String.format(Locale.US, "%.2f×", playbackState.speed)} • Pitch ${String.format(Locale.US, "%.2f×", playbackState.pitch)}", style = TechMonoStyle)
                Slider(value = playbackState.speed, onValueChange = { onSetSpeedPitch(it, playbackState.pitch) }, valueRange = 0.25f..4.0f)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f).forEach { spd ->
                        FilterChip(selected = kotlin.math.abs(playbackState.speed - spd) < 0.02f, onClick = { onSetSpeedPitch(spd, 1.0f) }, label = { Text("${spd}×") })
                    }
                }
                if (playbackState.abLoopAMs != null) {
                    OutlinedButton(onClick = onClearAbLoop, modifier = Modifier.fillMaxWidth()) { Text("Clear A–B Loop") }
                }
            }
        }
    }

    if (showInfoSheet) {
        val d = playbackState.diagnostics
        ModalBottomSheet(onDismissRequest = { showInfoSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Media Info", style = MaterialTheme.typography.headlineSmall)
                InfoRow("Engine Mode", settings.performanceMode.label)
                InfoRow("Container", d.container)
                InfoRow("Video Codec", d.videoCodec)
                InfoRow("Video Decoder", d.videoDecoder)
                InfoRow("Accel Mode", when (d.videoIsHardware) { true -> "Hardware (MediaCodec)"; false -> "Software"; null -> "—" })
                InfoRow("Resolution", d.resolution)
                InfoRow("Frame Rate", d.frameRate)
                InfoRow("Video Bitrate", d.videoBitrate)
                InfoRow("Dropped Frames", d.droppedFrames.toString())
                InfoRow("Audio Codec", d.audioCodec)
                InfoRow("Audio Decoder", d.audioDecoder)
                InfoRow("Channels", d.audioChannels)
                InfoRow("Audio Sample Rate", d.audioSampleRate)
                InfoRow("Audio Bitrate", d.audioBitrate)
                InfoRow("A/V Sync Offset", "${playbackState.audioDelayMs} ms")
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val summary = buildString {
                            appendLine("VortexPlay Codec Diagnostics")
                            appendLine("Title: ${item?.title ?: "—"}")
                            appendLine("Engine Mode: ${settings.performanceMode.label}")
                            appendLine("Container: ${d.container}")
                            appendLine("Video: ${d.videoCodec} (${d.resolution}, ${d.frameRate}, ${d.videoBitrate})")
                            appendLine("Video Decoder: ${d.videoDecoder}")
                            appendLine("Dropped Frames: ${d.droppedFrames}")
                            appendLine("Audio: ${d.audioCodec} (${d.audioChannels}, ${d.audioSampleRate}, ${d.audioBitrate})")
                            appendLine("Audio Decoder: ${d.audioDecoder}")
                            appendLine("A/V Sync Offset: ${playbackState.audioDelayMs} ms")
                        }
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "VortexPlay Media Info")
                            putExtra(Intent.EXTRA_TEXT, summary)
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Share Codec Info")) }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("share_codec_info_button"),
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share Media Info")
                }
            }
        }
    }

    if (showBookmarksSheet) {
        var note by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showBookmarksSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Video Bookmarks", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Label at ${formatDuration(playbackState.positionMs)}") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { onAddBookmark(playbackState.positionMs, note); note = "" }) { Text("Add") }
                }
                bookmarks.forEach { bm ->
                    Surface(onClick = { onSeekTo(bm.positionMs); showBookmarksSheet = false }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(formatDuration(bm.positionMs), style = TimecodeMonoStyle, color = themePrimary)
                            Spacer(Modifier.width(12.dp))
                            Text(bm.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteBookmark(bm.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark") }
                        }
                    }
                }
            }
        }
    }

    if (showEqSheet) {
        EqualizerBottomSheet(settings = settings, onUpdateSettings = onUpdateSettings, onDismiss = { showEqSheet = false })
    }
}

@Composable
private fun CleanVerticalHud(
    icon: ImageVector,
    fraction: Float,
    label: String,
    accent: Color,
    subLabel: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, style = TechMonoStyle, color = accent, fontWeight = FontWeight.Bold)
            if (subLabel != null) {
                Text(subLabel, style = TechMonoStyle, color = accent)
            }
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(110.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction.coerceIn(0.02f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(accent),
                )
            }
            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MoreOptionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun currentClock(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}

private fun readBatteryPercent(context: Context): Int {
    return runCatching {
        val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level >= 0 && scale > 0) (level * 100) / scale else 100
    }.getOrDefault(100)
}
