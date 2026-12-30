package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppSettings
import com.example.data.LibraryViewMode
import com.example.data.MediaSortField

/**
 * MX Player-style View Mode / Layout / Sort / Order / Fields / Advanced modal dialog.
 * Commits changes atomically when the user taps Done (triggers re-scan if hidden/.nomedia changed).
 */
@Composable
fun SortFilterDialog(
    initialSettings: AppSettings,
    onDismiss: () -> Unit,
    onApply: (AppSettings, Boolean) -> Unit,
) {
    var draft by remember(initialSettings) { mutableStateOf(initialSettings) }
    var fieldsExpanded by remember { mutableStateOf(true) }
    var advancedExpanded by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 680.dp)
                .testTag("sort_filter_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Row 1: View Mode | Layout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1.55f)) {
                            Text(
                                text = "View Mode",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                DialogIconOption(
                                    icon = Icons.Rounded.FolderOpen,
                                    label = "All folders",
                                    selected = draft.viewMode == LibraryViewMode.ALL_FOLDERS,
                                    tag = "view_mode_all_folders",
                                    modifier = Modifier.weight(1f),
                                ) { draft = draft.copy(viewMode = LibraryViewMode.ALL_FOLDERS) }
                                DialogIconOption(
                                    icon = Icons.Rounded.Folder,
                                    label = "Folders",
                                    selected = draft.viewMode == LibraryViewMode.FOLDERS,
                                    tag = "view_mode_folders",
                                    modifier = Modifier.weight(1f),
                                ) { draft = draft.copy(viewMode = LibraryViewMode.FOLDERS) }
                                DialogIconOption(
                                    icon = Icons.Rounded.Description,
                                    label = "Files",
                                    selected = draft.viewMode == LibraryViewMode.FILES,
                                    tag = "view_mode_files",
                                    modifier = Modifier.weight(1f),
                                ) { draft = draft.copy(viewMode = LibraryViewMode.FILES) }
                            }
                        }

                        VerticalDivider(
                            modifier = Modifier
                                .height(68.dp)
                                .padding(horizontal = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Layout",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                DialogIconOption(
                                    icon = Icons.AutoMirrored.Rounded.ViewList,
                                    label = "List",
                                    selected = !draft.gridView,
                                    tag = "layout_list",
                                    modifier = Modifier.weight(1f),
                                ) { draft = draft.copy(gridView = false) }
                                DialogIconOption(
                                    icon = Icons.Rounded.GridView,
                                    label = "Grid",
                                    selected = draft.gridView,
                                    tag = "layout_grid",
                                    modifier = Modifier.weight(1f),
                                ) { draft = draft.copy(gridView = true) }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    // Sort 5x2 Grid
                    Text(
                        text = "Sort",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val firstRow = listOf(
                        MediaSortField.TITLE to Icons.AutoMirrored.Rounded.Sort,
                        MediaSortField.DATE to Icons.Rounded.CalendarToday,
                        MediaSortField.PLAYED_TIME to Icons.Rounded.History,
                        MediaSortField.STATUS to Icons.Rounded.PlayCircleOutline,
                        MediaSortField.LENGTH to Icons.Rounded.Timer,
                    )
                    val secondRow = listOf(
                        MediaSortField.SIZE to Icons.Rounded.SdStorage,
                        MediaSortField.RESOLUTION to Icons.Rounded.Hd,
                        MediaSortField.PATH to Icons.Rounded.FolderOpen,
                        MediaSortField.FRAME_RATE to Icons.Rounded.Speed,
                        MediaSortField.TYPE to Icons.Rounded.VideoFile,
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        firstRow.forEach { (field, icon) ->
                            DialogIconOption(
                                icon = icon,
                                label = field.label,
                                selected = draft.sortField == field,
                                tag = "sort_${field.name.lowercase()}",
                                modifier = Modifier.weight(1f),
                            ) { draft = draft.copy(sortField = field) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        secondRow.forEach { (field, icon) ->
                            DialogIconOption(
                                icon = icon,
                                label = field.label,
                                selected = draft.sortField == field,
                                tag = "sort_${field.name.lowercase()}",
                                modifier = Modifier.weight(1f),
                            ) { draft = draft.copy(sortField = field) }
                        }
                    }

                    // Ascending / Descending Segmented Bar
                    val (ascLabel, descLabel) = orderLabelsFor(draft.sortField)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            OrderSegmentButton(
                                label = ascLabel,
                                icon = Icons.Rounded.ArrowUpward,
                                selected = draft.sortAscending,
                                tag = "sort_order_asc",
                                modifier = Modifier.weight(1f),
                            ) { draft = draft.copy(sortAscending = true) }
                            VerticalDivider(
                                modifier = Modifier.height(44.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            OrderSegmentButton(
                                label = descLabel,
                                icon = Icons.Rounded.ArrowDownward,
                                selected = !draft.sortAscending,
                                tag = "sort_order_desc",
                                modifier = Modifier.weight(1f),
                            ) { draft = draft.copy(sortAscending = false) }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    // Collapsible Fields 3x3 checkbox grid
                    CollapsibleSectionHeader(
                        title = "Fields",
                        expanded = fieldsExpanded,
                        onToggle = { fieldsExpanded = !fieldsExpanded },
                    )
                    AnimatedVisibility(visible = fieldsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                FieldCheckCell("Thumbnail", draft.fieldThumbnail, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldThumbnail = it)
                                }
                                FieldCheckCell("Length", draft.fieldLength, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldLength = it)
                                }
                                FieldCheckCell("File extension", draft.fieldExtension, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldExtension = it)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                FieldCheckCell("Played time", draft.fieldPlayedTime, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldPlayedTime = it)
                                }
                                FieldCheckCell("Resolution", draft.fieldResolution, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldResolution = it)
                                }
                                FieldCheckCell("Frame rate", draft.fieldFrameRate, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldFrameRate = it)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                FieldCheckCell("Path", draft.fieldPath, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldPath = it)
                                }
                                FieldCheckCell("Size", draft.fieldSize, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldSize = it)
                                }
                                FieldCheckCell("Date", draft.fieldDate, Modifier.weight(1f)) {
                                    draft = draft.copy(fieldDate = it)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    // Collapsible Advanced switches
                    CollapsibleSectionHeader(
                        title = "Advanced",
                        expanded = advancedExpanded,
                        onToggle = { advancedExpanded = !advancedExpanded },
                    )
                    AnimatedVisibility(visible = advancedExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AdvancedSwitchRow(
                                label = "Display length over thumbnail",
                                checked = draft.displayLengthOverThumbnail,
                                tag = "adv_length_over_thumb",
                            ) { draft = draft.copy(displayLengthOverThumbnail = it) }
                            AdvancedSwitchRow(
                                label = "Show hidden files and folders",
                                checked = draft.showHiddenFilesAndFolders,
                                tag = "adv_show_hidden",
                            ) { draft = draft.copy(showHiddenFilesAndFolders = it) }
                            AdvancedSwitchRow(
                                label = "Recognize .nomedia",
                                checked = draft.recognizeNoMedia,
                                tag = "adv_recognize_nomedia",
                            ) { draft = draft.copy(recognizeNoMedia = it) }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("sort_dialog_cancel"),
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val scanChanged =
                                draft.showHiddenFilesAndFolders != initialSettings.showHiddenFilesAndFolders ||
                                    draft.recognizeNoMedia != initialSettings.recognizeNoMedia
                            onApply(draft, scanChanged)
                        },
                        modifier = Modifier.testTag("sort_dialog_done"),
                    ) {
                        Text(
                            "Done",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

private fun orderLabelsFor(field: MediaSortField): Pair<String, String> = when (field) {
    MediaSortField.DATE, MediaSortField.PLAYED_TIME -> "Old to New" to "New to Old"
    MediaSortField.SIZE -> "Small to Big" to "Big to Small"
    MediaSortField.LENGTH -> "Short to Long" to "Long to Short"
    MediaSortField.RESOLUTION, MediaSortField.FRAME_RATE -> "Low to High" to "High to Low"
    else -> "A to Z" to "Z to A"
}

@Composable
private fun DialogIconOption(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OrderSegmentButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer
    val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .height(44.dp)
            .background(bg)
            .clickable(onClick = onClick)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = fg,
        )
    }
}

@Composable
private fun CollapsibleSectionHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Icon(
            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FieldCheckCell(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AdvancedSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
