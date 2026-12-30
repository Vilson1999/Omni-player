package com.example.ui.screens

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.playback.PlaybackUiState

/**
 * Pure check for whether a touch X coordinate lies inside the Android system
 * back/edge gesture exclusion margin so player drags don't fight OS gestures.
 */
internal fun isWithinSystemEdgeMargin(x: Float, width: Float, edgeMarginPx: Float): Boolean {
    if (width <= 0f || edgeMarginPx <= 0f) return false
    return x < edgeMarginPx || x > (width - edgeMarginPx)
}

@Composable
internal fun VideoPlayerGestureLayer(
    isLocked: Boolean,
    zoomScale: Float,
    settings: AppSettings,
    playbackState: PlaybackUiState,
    durationMs: Long,
    onToggleControls: () -> Unit,
    onDoubleTapSeek: (isForward: Boolean, skipMs: Long) -> Unit,
    onDoubleTapPlayPause: () -> Unit,
    onBoostChange: (Boolean) -> Unit,
    onZoomPanChange: (zoom: Float, panX: Float, panY: Float, showHud: Boolean) -> Unit,
    onBrightnessDragStart: () -> Unit,
    onBrightnessDelta: (Float) -> Unit,
    onVolumeDragStart: () -> Unit,
    onVolumeDelta: (Float) -> Unit,
    onHorizontalSeekStart: () -> Unit,
    onHorizontalSeekUpdate: (deltaMs: Long, targetMs: Long) -> Unit,
    onHorizontalSeekCommit: (targetMs: Long) -> Unit,
    onHorizontalSeekCancel: () -> Unit,
) {
    val edgeMarginPx = with(LocalDensity.current) { 24.dp.toPx() }
    val latestPositionMs by rememberUpdatedState(playbackState.positionMs)
    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestZoomScale by rememberUpdatedState(zoomScale)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isLocked, settings.gestureControls, settings.doubleTapSeekSec, settings.longPressBoostSpeed) {
                detectTapGestures(
                    onTap = { onToggleControls() },
                    onDoubleTap = { offset ->
                        if (isLocked || !settings.gestureControls) return@detectTapGestures
                        val skipSec = settings.doubleTapSeekSec.takeIf { it > 0 } ?: 10
                        val skipMs = skipSec * 1000L
                        when (resolveDoubleTapZone(offset.x, size.width.toFloat())) {
                            DoubleTapZone.LEFT -> onDoubleTapSeek(false, skipMs)
                            DoubleTapZone.RIGHT -> onDoubleTapSeek(true, skipMs)
                            DoubleTapZone.CENTER -> onDoubleTapPlayPause()
                        }
                    },
                    onLongPress = {
                        if (!isLocked && settings.gestureControls) {
                            onBoostChange(true)
                        }
                    },
                    onPress = {
                        tryAwaitRelease()
                        onBoostChange(false)
                    },
                )
            }
            .pointerInput(isLocked, settings.gestureControls, settings.gesturePinchZoom) {
                if (isLocked || !settings.gestureControls || !settings.gesturePinchZoom) return@pointerInput
                detectTransformGestures { _, pan, zoom, _ ->
                    val isZooming = zoom != 1f
                    val curZoom = latestZoomScale
                    if (isZooming || curZoom > 1.03f) {
                        val rawZoom = (curZoom * zoom).coerceIn(0.5f, 4.0f)
                        val nextZoom = if (rawZoom in 0.96f..1.04f && !isZooming) 1f else rawZoom
                        if (nextZoom <= 1.02f) {
                            onZoomPanChange(nextZoom, 0f, 0f, isZooming)
                        } else {
                            val maxX = size.width * (nextZoom - 1f) * 0.5f
                            val maxY = size.height * (nextZoom - 1f) * 0.5f
                            onZoomPanChange(nextZoom, pan.x.coerceIn(-maxX, maxX), pan.y.coerceIn(-maxY, maxY), isZooming)
                        }
                    }
                }
            }
            .pointerInput(
                isLocked,
                settings.gestureControls,
                settings.gestureBrightness,
                settings.gestureVolume,
                settings.invertGestureSides,
                settings.maxVolumeBoostPercent,
                edgeMarginPx,
            ) {
                if (isLocked || !settings.gestureControls) return@pointerInput
                var ignoreDrag = false
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        ignoreDrag = latestZoomScale > 1.05f ||
                            isWithinSystemEdgeMargin(startOffset.x, size.width.toFloat(), edgeMarginPx)
                        if (!ignoreDrag) {
                            val isLeft = startOffset.x < size.width * 0.5f
                            val isBrightnessSide = if (settings.invertGestureSides) !isLeft else isLeft
                            if (isBrightnessSide) onBrightnessDragStart()
                            else onVolumeDragStart()
                        }
                    },
                    onDragEnd = { ignoreDrag = false },
                    onDragCancel = { ignoreDrag = false },
                ) { change, dragAmount ->
                    if (ignoreDrag) return@detectVerticalDragGestures
                    val isLeft = change.position.x < size.width * 0.5f
                    val isBrightnessSide = if (settings.invertGestureSides) !isLeft else isLeft
                    val delta = -dragAmount / (size.height * 0.65f)
                    if (isBrightnessSide && settings.gestureBrightness) onBrightnessDelta(delta)
                    else if (!isBrightnessSide && settings.gestureVolume) onVolumeDelta(delta)
                }
            }
            .pointerInput(
                isLocked,
                settings.gestureControls,
                settings.gestureSeek,
                settings.seekSwipeRangeSec,
                edgeMarginPx,
            ) {
                if (isLocked || !settings.gestureControls || !settings.gestureSeek) return@pointerInput
                var ignoreDrag = false
                var startPos = 0L
                var cumulative = 0f
                var target = 0L
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        ignoreDrag = latestZoomScale > 1.05f ||
                            isWithinSystemEdgeMargin(startOffset.x, size.width.toFloat(), edgeMarginPx)
                        if (!ignoreDrag) {
                            startPos = latestPositionMs
                            target = startPos
                            cumulative = 0f
                            onHorizontalSeekStart()
                        }
                    },
                    onDragEnd = {
                        if (!ignoreDrag && kotlin.math.abs(target - startPos) > 0L) {
                            onHorizontalSeekCommit(target)
                        } else if (!ignoreDrag) {
                            onHorizontalSeekCancel()
                        }
                        ignoreDrag = false
                    },
                    onDragCancel = {
                        if (!ignoreDrag) onHorizontalSeekCancel()
                        ignoreDrag = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (ignoreDrag) return@detectHorizontalDragGestures
                        cumulative += dragAmount
                        val ratio = cumulative / size.width.coerceAtLeast(1)
                        val deltaMs = (ratio * settings.seekSwipeRangeSec * 1000f).toLong()
                        target = (startPos + deltaMs).coerceIn(0L, latestDurationMs)
                        onHorizontalSeekUpdate(target - startPos, target)
                    },
                )
            },
    )
}
