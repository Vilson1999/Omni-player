package com.example.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AppSettings
import com.example.data.BottomBarConfig
import com.example.data.CornerRadiusPreset
import com.example.data.FontScalePreset
import com.example.data.GlobalMotionStyle
import com.example.data.LibraryViewMode
import com.example.data.LinkedFolderEntity
import com.example.data.MediaPermissionsHelper
import com.example.data.MediaSortField
import com.example.data.ThemeMode
import com.example.data.formatFileSize
import com.example.ui.components.BottomBarCustomizationContent
import com.example.ui.components.InfoRow
import com.example.ui.theme.TechMonoStyle

internal fun LazyListScope.homeLibrarySettingsItems(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    item {
        SettingsSectionCard("Start Screen & Navigation") {
            ChipChoiceRow(
                label = "Default Launch Tab",
                options = BottomBarConfig.ALL_TABS,
                selected = settings.startTabRoute,
                nameOf = { BottomBarConfig.labelOf(it) },
            ) { route ->
                onUpdateSettings { it.copy(startTabRoute = route) }
            }
        }
    }
    item {
        SettingsSectionCard("Bottom Bar Tabs (Add, Remove, Reorder)") {
            BottomBarCustomizationContent(
                currentTabs = settings.bottomBarTabs,
                onTabsChange = { updated ->
                    onUpdateSettings { it.copy(bottomBarTabs = updated) }
                },
            )
        }
    }
    item {
        SettingsSectionCard("Library Layout & Sorting") {
            ChipChoiceRow(
                label = "View Mode",
                options = LibraryViewMode.entries,
                selected = settings.viewMode,
                nameOf = { it.label },
            ) { mode ->
                onUpdateSettings { it.copy(viewMode = mode) }
            }
            SwitchSettingRow(
                title = "Grid Library View",
                subtitle = "Show videos & folders in a multi-column grid",
                checked = settings.gridView,
                onCheckedChange = { v -> onUpdateSettings { it.copy(gridView = v) } },
            )
            if (settings.gridView) {
                ChipChoiceRow(
                    label = "Grid Columns",
                    options = listOf(2, 3, 4),
                    selected = settings.gridColumns,
                    nameOf = { "$it cols" },
                ) { cols ->
                    onUpdateSettings { it.copy(gridColumns = cols) }
                }
            }
            SwitchSettingRow(
                title = "Compact Cards",
                subtitle = "Tighter padding and denser lists to fit more items on screen",
                checked = settings.compactLibraryCards,
                onCheckedChange = { v -> onUpdateSettings { it.copy(compactLibraryCards = v) } },
            )
            ChipChoiceRow(
                label = "Default Sort Field",
                options = MediaSortField.entries,
                selected = settings.sortField,
                nameOf = { it.label },
            ) { field ->
                onUpdateSettings { it.copy(sortField = field) }
            }
            SwitchSettingRow(
                title = "Sort Ascending (A–Z / Oldest First)",
                subtitle = "Toggle off for descending order",
                checked = settings.sortAscending,
                onCheckedChange = { v -> onUpdateSettings { it.copy(sortAscending = v) } },
            )
        }
    }
    item {
        SettingsSectionCard("Card Metadata Fields") {
            SwitchSettingRow("Show Thumbnails", "Display video & album previews", settings.fieldThumbnail) { v ->
                onUpdateSettings { it.copy(fieldThumbnail = v) }
            }
            SwitchSettingRow("Show Codec Badges", "Display MKV / MP4 / 4K pills on cards", settings.showCodecBadges) { v ->
                onUpdateSettings { it.copy(showCodecBadges = v) }
            }
            SwitchSettingRow("Show Duration", "Display total clip length", settings.fieldLength) { v ->
                onUpdateSettings { it.copy(fieldLength = v) }
            }
            SwitchSettingRow("Duration Over Thumbnail", "Pin duration pill inside thumbnail corner", settings.displayLengthOverThumbnail) { v ->
                onUpdateSettings { it.copy(displayLengthOverThumbnail = v) }
            }
            SwitchSettingRow("Show File Extension", "Display .mp4 / .mkv / .flac tag", settings.fieldExtension) { v ->
                onUpdateSettings { it.copy(fieldExtension = v) }
            }
            SwitchSettingRow("Show Resolution", "Display 720p / 1080p / 4K info", settings.fieldResolution) { v ->
                onUpdateSettings { it.copy(fieldResolution = v) }
            }
            SwitchSettingRow("Show File Size", "Display MB / GB size under title", settings.fieldSize) { v ->
                onUpdateSettings { it.copy(fieldSize = v) }
            }
            SwitchSettingRow("Show Date Added", "Display file modification date", settings.fieldDate) { v ->
                onUpdateSettings { it.copy(fieldDate = v) }
            }
            SwitchSettingRow("Show Folder Path", "Display folder location on each card", settings.fieldPath) { v ->
                onUpdateSettings { it.copy(fieldPath = v) }
            }
            SwitchSettingRow("Show Played Time", "Display last watched timestamp", settings.fieldPlayedTime) { v ->
                onUpdateSettings { it.copy(fieldPlayedTime = v) }
            }
            SwitchSettingRow("Show Frame Rate", "Display fps badge when available", settings.fieldFrameRate) { v ->
                onUpdateSettings { it.copy(fieldFrameRate = v) }
            }
        }
    }
}

internal fun LazyListScope.appearanceThemeSettingsItems(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    item {
        // Live mini preview of active theme, shape, and font scale
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(if (settings.highContrastBorders) 1.5.dp else 0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (settings.highContrastBorders) 0.75f else 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${settings.colorPalette.label} • ${settings.cornerRadiusPreset.label}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Font ${settings.fontScalePreset.label} • ${settings.themeMode.name.lowercase().replaceFirstChar(Char::uppercase)}${if (settings.amoledBlack) " AMOLED" else ""}",
                        style = TechMonoStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
    item {
        SettingsSectionCard("Color Palettes & Theme Mode") {
            ThemePalettePicker(
                selected = settings.colorPalette,
                onSelect = { palette ->
                    onUpdateSettings { it.copy(colorPalette = palette, dynamicColor = false) }
                },
            )
            ChipChoiceRow(
                "Theme Mode",
                ThemeMode.entries,
                settings.themeMode,
                { it.name.lowercase().replaceFirstChar(Char::uppercase) },
            ) { mode ->
                onUpdateSettings { it.copy(themeMode = mode) }
            }
            SwitchSettingRow(
                title = "AMOLED Pure Black",
                subtitle = "Uses #000000 background on dark themes to save OLED battery",
                checked = settings.amoledBlack,
                onCheckedChange = { v -> onUpdateSettings { it.copy(amoledBlack = v) } },
            )
            SwitchSettingRow(
                title = "Material You Dynamic Color",
                subtitle = "Adapt palette from Android wallpaper (Android 12+)",
                checked = settings.dynamicColor,
                onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicColor = v) } },
            )
            SwitchSettingRow(
                title = "Material 3 Expressive",
                subtitle = "Bolder Outfit display type, springy pill navigation & richer tinted containers",
                checked = settings.material3Expressive,
                onCheckedChange = { v -> onUpdateSettings { it.copy(material3Expressive = v) } },
            )
        }
    }
    item {
        SettingsSectionCard("Shape, Typography & Glass Effects") {
            ChipChoiceRow(
                label = "Card Corner Radius",
                options = CornerRadiusPreset.entries,
                selected = settings.cornerRadiusPreset,
                nameOf = { it.label },
            ) { radius ->
                onUpdateSettings { it.copy(cornerRadiusPreset = radius) }
            }
            ChipChoiceRow(
                label = "App Text Size",
                options = FontScalePreset.entries,
                selected = settings.fontScalePreset,
                nameOf = { it.label },
            ) { scale ->
                onUpdateSettings { it.copy(fontScalePreset = scale) }
            }
            SwitchSettingRow(
                title = "High-Contrast Borders",
                subtitle = "Crisper outlines around cards, pills, and controls",
                checked = settings.highContrastBorders,
                onCheckedChange = { v -> onUpdateSettings { it.copy(highContrastBorders = v) } },
            )
            SwitchSettingRow(
                title = "UI Blur (Frosted Glass)",
                subtitle = "Blur backdrops behind bottom bar & mini player (Android 12+; auto-off in Lite mode)",
                checked = settings.uiBlurEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(uiBlurEnabled = v) } },
            )
            if (settings.uiBlurEnabled) {
                SliderSettingRow(
                    label = "Blur Strength: ${settings.uiBlurStrengthDp} dp",
                    value = settings.uiBlurStrengthDp.toFloat(),
                    valueRange = 8f..32f,
                    onValueChange = { v -> onUpdateSettings { it.copy(uiBlurStrengthDp = v.toInt()) } },
                )
            }
        }
    }
}

internal fun LazyListScope.animationsSettingsItems(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    item {
        SettingsSectionCard("Global Motion & Transitions") {
            ChipChoiceRow(
                label = "Motion Preset",
                options = GlobalMotionStyle.entries,
                selected = settings.globalMotionStyle,
                nameOf = { it.label },
            ) { style ->
                onUpdateSettings { it.copy(globalMotionStyle = style) }
            }
            ChipChoiceRow(
                label = "Player Controls Animation",
                options = com.example.data.ControlAnimationStyle.entries,
                selected = settings.controlAnimationStyle,
                nameOf = { it.label },
            ) { anim ->
                onUpdateSettings { it.copy(controlAnimationStyle = anim) }
            }
            Text(
                text = when (settings.globalMotionStyle) {
                    GlobalMotionStyle.SMOOTH -> "Balanced 300ms curves across screens and popups."
                    GlobalMotionStyle.EXPRESSIVE -> "Playful spring physics with subtle overshoot."
                    GlobalMotionStyle.SNAPPY -> "Faster transitions (~190ms) for brisk navigation."
                    GlobalMotionStyle.REDUCED -> "Minimal motion for battery savings and accessibility."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    item {
        SettingsSectionCard("Micro-Interactions & Feedback") {
            SwitchSettingRow(
                title = "Animate Bottom Navigation Icons",
                subtitle = "Bouncy scale pop when switching Home tabs",
                checked = settings.animateBottomNavIcons,
                onCheckedChange = { v -> onUpdateSettings { it.copy(animateBottomNavIcons = v) } },
            )
            SwitchSettingRow(
                title = "Haptic Feedback",
                subtitle = "Subtle vibration ticks on gestures, locks & seeks",
                checked = settings.hapticFeedbackEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedbackEnabled = v) } },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.storageFoldersSettingsItems(
    settings: AppSettings,
    linkedFolders: List<LinkedFolderEntity>,
    cacheBytes: Long,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onScanStorage: (AppSettings?) -> Unit,
    onLinkFolder: (Uri) -> Unit,
    onRescanFolders: () -> Unit,
    onRemoveLinkedFolder: (String) -> Unit,
    onClearCache: () -> Unit,
    onCleanupMissing: () -> Unit,
) {
    item {
        StoragePermissionsAndScanCard(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onScanStorage = onScanStorage,
        )
    }
    item {
        LinkedFoldersManagerCard(
            linkedFolders = linkedFolders,
            onLinkFolder = onLinkFolder,
            onRescanFolders = onRescanFolders,
            onRemoveLinkedFolder = onRemoveLinkedFolder,
        )
    }
    item {
        ExcludedFoldersCard(
            excluded = settings.excludedFolderNames,
            onChange = { next -> onUpdateSettings { it.copy(excludedFolderNames = next) } },
        )
    }
    item {
        SettingsSectionCard("Duration Filters & Maintenance") {
            ChipChoiceRow(
                label = "Hide Short Videos Under",
                options = listOf(0, 5, 15, 30, 60),
                selected = settings.minVideoDurationSec,
                nameOf = { if (it == 0) "Show All" else "${it}s" },
            ) { sec ->
                onUpdateSettings { it.copy(minVideoDurationSec = sec) }
            }
            InfoRow("Thumbnail Cache", formatFileSize(cacheBytes).ifBlank { "0 KB" })
            OutlinedButton(
                onClick = onCleanupMissing,
                modifier = Modifier.fillMaxWidth().testTag("cleanup_missing_files_button"),
            ) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Remove Missing Library Files")
            }
            OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Clear Thumbnail Cache")
            }
        }
    }
}

@Composable
private fun LinkedFoldersManagerCard(
    linkedFolders: List<LinkedFolderEntity>,
    onLinkFolder: (Uri) -> Unit,
    onRescanFolders: () -> Unit,
    onRemoveLinkedFolder: (String) -> Unit,
) {
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> if (uri != null) onLinkFolder(uri) }

    SettingsSectionCard("Linked Folders (${linkedFolders.size})") {
        Text(
            "Add SD card or custom directories using Android SAF without extra permissions.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { folderPicker.launch(null) },
                modifier = Modifier.weight(1f).testTag("settings_add_folder_button"),
            ) {
                Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Folder")
            }
            OutlinedButton(
                onClick = onRescanFolders,
                enabled = linkedFolders.isNotEmpty(),
                modifier = Modifier.weight(1f).testTag("settings_rescan_linked_button"),
            ) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rescan All")
            }
        }
        if (linkedFolders.isEmpty()) {
            Text(
                "No custom folders linked yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            linkedFolders.forEach { folder ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(folder.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${folder.mediaCount} item${if (folder.mediaCount == 1) "" else "s"}", style = TechMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onRemoveLinkedFolder(folder.treeUri) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Unlink ${folder.displayName}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExcludedFoldersCard(
    excluded: List<String>,
    onChange: (List<String>) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    SettingsSectionCard("Hidden / Excluded Folder Names") {
        Text(
            "Exclude noisy folders like Notifications, Ringtones, Alarms, or Stickers from your library views.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("e.g. Ringtones") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("excluded_folder_input"),
            )
            Button(
                onClick = {
                    val cleaned = draft.trim()
                    if (cleaned.isNotEmpty() && excluded.none { it.equals(cleaned, ignoreCase = true) }) {
                        onChange(excluded + cleaned)
                    }
                    draft = ""
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier.testTag("excluded_folder_add_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add excluded folder", modifier = Modifier.size(18.dp))
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("Ringtones", "Notifications", "Alarms", "WhatsApp Audio").forEach { preset ->
                val active = excluded.any { it.equals(preset, ignoreCase = true) }
                if (!active) {
                    InputChip(
                        selected = false,
                        onClick = { onChange(excluded + preset) },
                        label = { Text("+ $preset") },
                    )
                }
            }
        }
        if (excluded.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                excluded.forEach { name ->
                    InputChip(
                        selected = true,
                        onClick = { onChange(excluded.filterNot { it.equals(name, ignoreCase = true) }) },
                        label = { Text(name) },
                        trailingIcon = {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove $name", modifier = Modifier.size(16.dp))
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun StoragePermissionsAndScanCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onScanStorage: (AppSettings?) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var perms by remember { mutableStateOf(MediaPermissionsHelper.inspect(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                perms = MediaPermissionsHelper.inspect(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        perms = MediaPermissionsHelper.inspect(context)
        if (perms.hasAnyMediaAccess) {
            onScanStorage(null)
        }
    }

    SettingsSectionCard("Media & Storage Permissions") {
        InfoRow("Video Access", if (perms.hasVideoAccess) "Granted" else "Not Granted")
        InfoRow("Audio Access", if (perms.hasAudioAccess) "Granted" else "Not Granted")
        InfoRow(
            "All Files Access (Hidden / .nomedia)",
            if (perms.hasAllFilesAccess) "Granted" else "Not Granted",
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    mediaPermissionLauncher.launch(MediaPermissionsHelper.requiredRuntimePermissions())
                },
                modifier = Modifier.weight(1f).testTag("settings_grant_media_button"),
            ) {
                Text("Grant Media")
            }
            OutlinedButton(
                onClick = { MediaPermissionsHelper.openAllFilesAccessSettings(context) },
                modifier = Modifier.weight(1f).testTag("settings_all_files_button"),
            ) {
                Text("All Files")
            }
        }
        OutlinedButton(
            onClick = { onScanStorage(null) },
            modifier = Modifier.fillMaxWidth().testTag("settings_scan_now_button"),
        ) {
            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Scan Storage Now")
        }
        SwitchSettingRow(
            title = "Auto-Scan on Launch",
            subtitle = "Automatically scan all storage volumes when app opens",
            checked = settings.autoScanOnLaunch,
            onCheckedChange = { v -> onUpdateSettings { it.copy(autoScanOnLaunch = v) } },
        )
        SwitchSettingRow(
            title = "Rescan on App Resume",
            subtitle = "Refresh folders automatically when returning from other apps",
            checked = settings.rescanOnResume,
            onCheckedChange = { v -> onUpdateSettings { it.copy(rescanOnResume = v) } },
        )
        SwitchSettingRow(
            title = "Show Hidden Files and Folders",
            subtitle = "Include dot-prefixed folders like .hidden or .secret",
            checked = settings.showHiddenFilesAndFolders,
            onCheckedChange = { v ->
                val next = settings.copy(showHiddenFilesAndFolders = v)
                onUpdateSettings { next }
                onScanStorage(next)
            },
        )
        SwitchSettingRow(
            title = "Recognize .nomedia",
            subtitle = "When OFF, scans inside folders containing .nomedia files",
            checked = settings.recognizeNoMedia,
            onCheckedChange = { v ->
                val next = settings.copy(recognizeNoMedia = v)
                onUpdateSettings { next }
                onScanStorage(next)
            },
        )
    }
}
