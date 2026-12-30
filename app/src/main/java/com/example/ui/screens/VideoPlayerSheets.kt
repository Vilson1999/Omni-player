package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.DecoderMode
import com.example.ui.theme.TechMonoStyle

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DecoderPickerSheet(
    currentMode: DecoderMode,
    themePrimary: Color,
    onSelectMode: (DecoderMode) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Decoder Mode", style = MaterialTheme.typography.headlineSmall)
            DecoderMode.entries.forEach { mode ->
                val selected = currentMode == mode
                Surface(
                    onClick = {
                        onSelectMode(mode)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = themePrimary)
                        }
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SyncOffsetSheet(
    audioDelayMs: Long,
    subDelayMs: Long,
    themePrimary: Color,
    themeSecondary: Color,
    onUpdateAudioDelay: (Long) -> Unit,
    onSaveDefaultAudioDelay: (Long) -> Unit,
    onUpdateSubtitleDelay: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Audio & Subtitle Sync", style = MaterialTheme.typography.headlineSmall)

            val audioSign = if (audioDelayMs >= 0) "+" else ""
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Audio Delay", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${audioSign}${audioDelayMs} ms",
                    style = TechMonoStyle,
                    color = if (audioDelayMs != 0L) themePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "Negative (-) pulls lagging Bluetooth audio earlier. Positive (+) delays early audio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = audioDelayMs.toFloat().coerceIn(-3000f, 3000f),
                onValueChange = { onUpdateAudioDelay((it / 25f).toLong() * 25L) },
                valueRange = -3000f..3000f,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(-500L to "-500", -100L to "-100", -50L to "-50", 0L to "Reset", 50L to "+50", 100L to "+100", 500L to "+500")
                    .forEach { (delta, lbl) ->
                        FilterChip(
                            selected = delta == 0L && audioDelayMs == 0L,
                            onClick = { onUpdateAudioDelay(if (delta == 0L) 0L else audioDelayMs + delta) },
                            label = { Text(lbl) },
                        )
                    }
            }
            OutlinedButton(
                onClick = { onSaveDefaultAudioDelay(audioDelayMs) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save ${audioSign}${audioDelayMs} ms as Default (Bluetooth)")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            val subSign = if (subDelayMs >= 0) "+" else ""
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Subtitle Delay", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${subSign}${subDelayMs} ms",
                    style = TechMonoStyle,
                    color = if (subDelayMs != 0L) themeSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(-500L to "-500", -100L to "-100", 0L to "Reset", 100L to "+100", 500L to "+500")
                    .forEach { (delta, lbl) ->
                        FilterChip(
                            selected = delta == 0L && subDelayMs == 0L,
                            onClick = { onUpdateSubtitleDelay(if (delta == 0L) 0L else subDelayMs + delta) },
                            label = { Text(lbl) },
                        )
                    }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SleepTimerSheet(
    activeRemainingMs: Long?,
    onSetMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Sleep Timer (10s Fade-Out)", style = MaterialTheme.typography.headlineSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = activeRemainingMs == null,
                    onClick = { onSetMinutes(null); onDismiss() },
                    label = { Text("Off") },
                )
                listOf(10, 15, 30, 45, 60, 90).forEach { mins ->
                    FilterChip(
                        selected = false,
                        onClick = { onSetMinutes(mins); onDismiss() },
                        label = { Text("$mins min") },
                    )
                }
            }
        }
    }
}
