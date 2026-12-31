package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AspectRatioMode
import com.example.ui.theme.TechMonoStyle
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val CUSTOM_RESIZE_MIN_SCALE = 0.25f
internal const val CUSTOM_RESIZE_MAX_SCALE = 3.50f
private const val CUSTOM_RESIZE_STEP = 0.05f

internal enum class ResizeArrowDirection(val rotationDeg: Float, val description: String, val tag: String) {
    UP(0f, "Increase video height", "custom_resize_up"),
    RIGHT(90f, "Increase video length", "custom_resize_right"),
    DOWN(180f, "Decrease video height", "custom_resize_down"),
    LEFT(270f, "Decrease video length", "custom_resize_left"),
}

/**
 * Pure scale calculator for custom video resizing.
 * When linked, up/right enlarge both axes proportionally (preserving aspect ratio)
 * and down/left shrink both axes proportionally. When unlinked, axes adjust independently.
 */
internal fun applyCustomResizeStep(
    currentScaleX: Float,
    currentScaleY: Float,
    direction: ResizeArrowDirection,
    linked: Boolean,
    step: Float = CUSTOM_RESIZE_STEP,
    minScale: Float = CUSTOM_RESIZE_MIN_SCALE,
    maxScale: Float = CUSTOM_RESIZE_MAX_SCALE,
): Pair<Float, Float> {
    val sx = currentScaleX.coerceIn(minScale, maxScale)
    val sy = currentScaleY.coerceIn(minScale, maxScale)
    return if (linked) {
        val enlarge = direction == ResizeArrowDirection.UP || direction == ResizeArrowDirection.RIGHT
        val factor = if (enlarge) {
            val maxAllowed = minOf(maxScale / sx, maxScale / sy)
            minOf(1f + step, maxAllowed)
        } else {
            val minAllowed = maxOf(minScale / sx, minScale / sy)
            maxOf(1f / (1f + step), minAllowed)
        }
        (sx * factor).coerceIn(minScale, maxScale) to (sy * factor).coerceIn(minScale, maxScale)
    } else {
        when (direction) {
            ResizeArrowDirection.RIGHT -> (sx + step).coerceIn(minScale, maxScale) to sy
            ResizeArrowDirection.LEFT -> (sx - step).coerceIn(minScale, maxScale) to sy
            ResizeArrowDirection.UP -> sx to (sy + step).coerceIn(minScale, maxScale)
            ResizeArrowDirection.DOWN -> sx to (sy - step).coerceIn(minScale, maxScale)
        }
    }
}

@Composable
internal fun VideoResizeListPopup(
    selectedMode: AspectRatioMode,
    isCustomActive: Boolean,
    themePrimary: Color,
    uiBlurEnabled: Boolean,
    material3Expressive: Boolean,
    onSelectMode: (AspectRatioMode) -> Unit,
    onSelectCustom: () -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerAnchoredPopup(
        title = "Video Size",
        alignment = Alignment.BottomEnd,
        bottomPadding = 112.dp,
        endPadding = 12.dp,
        maxWidth = 224.dp,
        maxHeight = 380.dp,
        uiBlurEnabled = uiBlurEnabled,
        material3Expressive = material3Expressive,
        testTag = "player_resize_list_popup",
        onDismiss = onDismiss,
    ) {
        AspectRatioMode.entries.forEach { mode ->
            val selected = !isCustomActive && selectedMode == mode
            Surface(
                onClick = {
                    onSelectMode(mode)
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) themePrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("resize_option_${mode.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) themePrimary else Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = themePrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

        Surface(
            onClick = onSelectCustom,
            shape = RoundedCornerShape(12.dp),
            color = if (isCustomActive) themePrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.09f),
            border = BorderStroke(
                width = 0.8.dp,
                color = if (isCustomActive) themePrimary.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("resize_option_custom"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenWith,
                        contentDescription = null,
                        tint = if (isCustomActive) themePrimary else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Custom",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isCustomActive) themePrimary else Color.White,
                    )
                }
                if (isCustomActive) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Custom active",
                        tint = themePrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Floating circular custom video resize control pad with 4 hollow arrows and a center Link toggle.
 * Keeps the screen unobstructed so the user can see live video resizing as they tap arrows.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CustomResizeCircularPopup(
    scaleX: Float,
    scaleY: Float,
    linked: Boolean,
    themePrimary: Color,
    onStep: (ResizeArrowDirection) -> Unit,
    onToggleLink: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .testTag("custom_resize_circular_popup"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Circular 5-control pad: Up, Down, Left, Right hollow arrows + Center Link toggle
            Surface(
                shape = CircleShape,
                color = Color(0xFF10141C).copy(alpha = 0.78f),
                border = BorderStroke(1.2.dp, themePrimary.copy(alpha = 0.55f)),
                shadowElevation = 14.dp,
                modifier = Modifier.size(216.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                ) {
                    HollowArrowButton(
                        direction = ResizeArrowDirection.UP,
                        tint = Color.White,
                        onClick = { onStep(ResizeArrowDirection.UP) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    HollowArrowButton(
                        direction = ResizeArrowDirection.DOWN,
                        tint = Color.White,
                        onClick = { onStep(ResizeArrowDirection.DOWN) },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                    HollowArrowButton(
                        direction = ResizeArrowDirection.LEFT,
                        tint = Color.White,
                        onClick = { onStep(ResizeArrowDirection.LEFT) },
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                    HollowArrowButton(
                        direction = ResizeArrowDirection.RIGHT,
                        tint = Color.White,
                        onClick = { onStep(ResizeArrowDirection.RIGHT) },
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )

                    // Center Link / Unlink toggle button (ON by default)
                    Surface(
                        onClick = onToggleLink,
                        shape = CircleShape,
                        color = if (linked) themePrimary else Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (linked) themePrimary else Color.White.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(56.dp)
                            .testTag("custom_resize_link_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (linked) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                                contentDescription = if (linked) "Unlink width and height" else "Link width and height",
                                tint = if (linked) Color.Black else Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }

            // Compact live scale readout + Reset / Close controls
            val pctX = (scaleX * 100f).roundToInt()
            val pctY = (scaleY * 100f).roundToInt()
            val isDefault = abs(scaleX - 1f) < 0.005f && abs(scaleY - 1f) < 0.005f
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF10141C).copy(alpha = 0.80f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(start = 14.dp, end = 2.dp),
                ) {
                    Text(
                        text = if (linked && pctX == pctY) "$pctX%" else "$pctX% × $pctY%",
                        style = TechMonoStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDefault) Color.White else themePrimary,
                    )
                    IconButton(
                        onClick = onReset,
                        enabled = !isDefault,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("custom_resize_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset video size",
                            tint = if (isDefault) Color.White.copy(alpha = 0.35f) else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("custom_resize_done_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close custom resize",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HollowArrowButton(
    direction: ResizeArrowDirection,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(56.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .testTag(direction.tag),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                // Hollow upward-pointing arrow outline
                moveTo(w * 0.50f, h * 0.12f)
                lineTo(w * 0.86f, h * 0.48f)
                lineTo(w * 0.65f, h * 0.48f)
                lineTo(w * 0.65f, h * 0.88f)
                lineTo(w * 0.35f, h * 0.88f)
                lineTo(w * 0.35f, h * 0.48f)
                lineTo(w * 0.14f, h * 0.48f)
                close()
            }
            rotate(degrees = direction.rotationDeg) {
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}
