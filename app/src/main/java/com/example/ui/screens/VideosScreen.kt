package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.LinkedFolderEntity
import com.example.data.MediaItemEntity
import com.example.data.SortOrder
import com.example.data.formatDuration
import com.example.data.formatFileSize
import com.example.ui.components.CodecBadge
import com.example.ui.components.CodecEnginePill
import com.example.ui.components.MediaInfoDialog
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.PerformanceModePill
import com.example.ui.components.RenameMediaDialog
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle
import java.util.Locale

private enum class VideoFilter(val label: String) {
    ALL("All"),
    RECENT("Recent"),
    HISTORY("History"),
    FAVORITES("Favorites"),
    HIGH_RES("4K / HD"),
    SUBTITLED("Subtitled"),
    FOLDERS("Folders"),
}

@Composable
fun VideosScreen(
    videos: List<MediaItemEntity>,
    linkedFolders: List<LinkedFolderEntity>,
    lastPlayed: MediaItemEntity?,
    settings: AppSettings,
    searchQuery: String,
    isImporting: Boolean,
    onSearchChange: (String) -> Unit,
    onImportVideos: (List<android.net.Uri>) -> Unit,
    onLinkFolder: (android.net.Uri) -> Unit,
    onRescanFolders: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onCleanupMissing: () -> Unit,
    onOpenVideo: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onPlayAsAudio: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onMoveToVault: (MediaItemEntity) -> Unit,
    onRename: (MediaItemEntity, String) -> Unit,
    onDelete: (MediaItemEntity) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTogglePerformanceMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCodecSettings: () -> Unit,
    sortMedia: (List<MediaItemEntity>, SortOrder) -> List<MediaItemEntity>,
    modifier: Modifier = Modifier,
) {
    var activeFilter by remember { mutableStateOf(VideoFilter.ALL) }
    var searchOpen by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<MediaItemEntity?>(null) }
    var infoTarget by remember { mutableStateOf<MediaItemEntity?>(null) }

    // Zero-permission Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris -> if (uris.isNotEmpty()) onImportVideos(uris) }

    // Storage Access Framework document picker for MKV, AVI, TS, WebM, etc.
    val safVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> if (uris.isNotEmpty()) onImportVideos(uris) }

    // SAF Folder picker with persistable permission
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> if (uri != null) onLinkFolder(uri) }

    val filtered = remember(videos, searchQuery, activeFilter, settings.lastSortOrder) {
        val base = videos.filter { item ->
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() || item.title.contains(q, true) || item.folderName.contains(q, true) || item.containerExt.contains(q, true)
            val matchesFilter = when (activeFilter) {
                VideoFilter.ALL -> true
                VideoFilter.RECENT -> true
                VideoFilter.HISTORY -> item.lastPlayedAt > 0L
                VideoFilter.FAVORITES -> item.isFavorite
                VideoFilter.HIGH_RES -> item.height >= 720 || item.width >= 1280
                VideoFilter.SUBTITLED -> !item.subtitleUriString.isNullOrBlank()
                VideoFilter.FOLDERS -> true
            }
            matchesSearch && matchesFilter
        }
        when (activeFilter) {
            VideoFilter.RECENT -> base.sortedByDescending { it.addedAt }
            VideoFilter.HISTORY -> base.sortedByDescending { it.lastPlayedAt }
            else -> sortMedia(base, settings.lastSortOrder)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VortexPlay",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (videos.isEmpty()) "Media3 • FFmpeg Engine Ready" else "${videos.size} video${if (videos.size == 1) "" else "s"} in library",
                    style = TechMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // 1. Sort + Filter
            Box {
                IconButton(
                    onClick = { sortMenuExpanded = true },
                    modifier = Modifier.testTag("videos_sort_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort and filter videos")
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                ) {
                    Text(
                        text = "Sort by",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    SortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    order.label,
                                    fontWeight = if (order == settings.lastSortOrder) FontWeight.Bold else FontWeight.Normal,
                                    color = if (order == settings.lastSortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            onClick = {
                                onUpdateSettings { it.copy(lastSortOrder = order) }
                                sortMenuExpanded = false
                            },
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Filter",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    VideoFilter.entries.forEach { filter ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    filter.label,
                                    fontWeight = if (filter == activeFilter) FontWeight.Bold else FontWeight.Normal,
                                    color = if (filter == activeFilter) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            onClick = {
                                activeFilter = filter
                                sortMenuExpanded = false
                            },
                        )
                    }
                }
            }
            // 2. Search
            IconButton(
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) onSearchChange("")
                },
                modifier = Modifier.testTag("videos_search_button"),
            ) {
                Icon(
                    imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Search videos",
                )
            }
            // 3. 3-Dot Overflow Menu (Settings + View Mode + Performance + Decoder + Cleanup)
            Box {
                IconButton(
                    onClick = { overflowExpanded = true },
                    modifier = Modifier.testTag("home_overflow_menu_button"),
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(
                    expanded = overflowExpanded,
                    onDismissRequest = { overflowExpanded = false },
                ) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        text = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                        onClick = {
                            overflowExpanded = false
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("home_menu_settings"),
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                if (settings.gridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                contentDescription = null,
                            )
                        },
                        text = { Text(if (settings.gridView) "List View" else "Grid View") },
                        onClick = {
                            overflowExpanded = false
                            onUpdateSettings { it.copy(gridView = !it.gridView) }
                        },
                        modifier = Modifier.testTag("videos_view_toggle"),
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                        text = { Text("Performance: ${if (settings.isLiteMode) "Lite" else "Normal"}") },
                        onClick = {
                            overflowExpanded = false
                            onTogglePerformanceMode()
                        },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        text = { Text("Decoder & Codec Settings") },
                        onClick = {
                            overflowExpanded = false
                            onOpenCodecSettings()
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                        text = { Text("Remove Missing Files", color = MaterialTheme.colorScheme.secondary) },
                        onClick = {
                            overflowExpanded = false
                            onCleanupMissing()
                        },
                    )
                }
            }
        }

        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search title, folder, mkv, av1...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("videos_search_input"),
            )
        }

        if (isImporting) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // Quick Action Import Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                ImportActionChip(
                    icon = Icons.Rounded.VideoLibrary,
                    label = "Photo Picker",
                    accent = MaterialTheme.colorScheme.primary,
                    tag = "import_photo_picker",
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                )
            }
            item {
                ImportActionChip(
                    icon = Icons.Rounded.VideoFile,
                    label = "Open MKV / AVI",
                    accent = MaterialTheme.colorScheme.secondary,
                    tag = "import_saf_video",
                    onClick = { safVideoPicker.launch(arrayOf("video/*", "application/octet-stream")) },
                )
            }
            item {
                ImportActionChip(
                    icon = Icons.Rounded.CreateNewFolder,
                    label = "Link Folder",
                    accent = MaterialTheme.colorScheme.tertiary,
                    tag = "import_link_folder",
                    onClick = { folderPicker.launch(null) },
                )
            }
        }

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(VideoFilter.entries) { filter ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(filter.label, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }

        // Main Content
        if (activeFilter == VideoFilter.FOLDERS) {
            FoldersListSection(
                linkedFolders = linkedFolders,
                videos = videos,
                onLinkFolder = { folderPicker.launch(null) },
                onRescan = onRescanFolders,
                onRemoveFolder = onRemoveFolder,
                onOpenVideo = { onOpenVideo(it, videos) },
            )
        } else if (filtered.isEmpty()) {
            VideosEmptyHero(
                isFilteredEmpty = videos.isNotEmpty(),
                onPickVideo = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                onOpenFile = { safVideoPicker.launch(arrayOf("video/*", "application/octet-stream")) },
            )
        } else if (settings.gridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (lastPlayed != null && !lastPlayed.isPrivateVault && activeFilter == VideoFilter.ALL && searchQuery.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ContinueWatchingCard(
                            item = lastPlayed,
                            onPlay = { onOpenVideo(lastPlayed, filtered) },
                        )
                    }
                }
                items(filtered, key = { it.id }) { item ->
                    VideoGridCard(
                        item = item,
                        showCodecBadges = settings.showCodecBadges,
                        onPlay = { onOpenVideo(item, filtered) },
                        onPlayAsAudio = { onPlayAsAudio(item) },
                        onToggleFavorite = { onToggleFavorite(item) },
                        onMoveToVault = { onMoveToVault(item) },
                        onRename = { renameTarget = item },
                        onShowInfo = { infoTarget = item },
                        onDelete = { onDelete(item) },
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (lastPlayed != null && !lastPlayed.isPrivateVault && activeFilter == VideoFilter.ALL && searchQuery.isBlank()) {
                    item {
                        ContinueWatchingCard(
                            item = lastPlayed,
                            onPlay = { onOpenVideo(lastPlayed, filtered) },
                        )
                    }
                }
                items(filtered, key = { it.id }) { item ->
                    VideoListRow(
                        item = item,
                        showCodecBadges = settings.showCodecBadges,
                        onPlay = { onOpenVideo(item, filtered) },
                        onPlayAsAudio = { onPlayAsAudio(item) },
                        onToggleFavorite = { onToggleFavorite(item) },
                        onMoveToVault = { onMoveToVault(item) },
                        onRename = { renameTarget = item },
                        onShowInfo = { infoTarget = item },
                        onDelete = { onDelete(item) },
                    )
                }
            }
        }
    }

    renameTarget?.let { target ->
        RenameMediaDialog(
            currentTitle = target.title,
            onRename = { onRename(target, it) },
            onDismiss = { renameTarget = null },
        )
    }
    infoTarget?.let { target ->
        MediaInfoDialog(item = target, onDismiss = { infoTarget = null })
    }
}

@Composable
private fun ImportActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: MediaItemEntity,
    onPlay: () -> Unit,
) {
    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth().testTag("continue_watching_card"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.width(124.dp)) {
                MediaThumbnail(item = item, aspectRatioValue = 16f / 9f, cornerRadius = 14.dp)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = "Resume",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "CONTINUE WATCHING",
                    style = TechMonoStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${formatDuration(item.lastPositionMs)} / ${formatDuration(item.durationMs)}",
                    style = TimecodeMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.progressFraction > 0f) {
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoGridCard(
    item: MediaItemEntity,
    showCodecBadges: Boolean,
    onPlay: () -> Unit,
    onPlayAsAudio: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToVault: () -> Unit,
    onRename: () -> Unit,
    onShowInfo: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("video_card_${item.id}"),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth()) {
                MediaThumbnail(item = item, aspectRatioValue = 16f / 10f, cornerRadius = 16.dp)
                // Duration pill
                if (item.durationMs > 0L) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                    ) {
                        Text(
                            formatDuration(item.durationMs),
                            style = TimecodeMonoStyle,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (item.isFavorite) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = "Favorite",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(18.dp),
                    )
                }
                if (!item.subtitleUriString.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                    ) {
                        Icon(
                            Icons.Rounded.Subtitles,
                            contentDescription = "Has subtitle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(4.dp).size(14.dp),
                        )
                    }
                }
                if (item.progressFraction > 0f) {
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 0.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showCodecBadges) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (item.containerExt.isNotBlank()) {
                                CodecBadge(item.containerExt)
                            }
                            if (item.resolutionBadge.isNotBlank()) {
                                CodecBadge(item.resolutionBadge, accent = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", modifier = Modifier.size(20.dp))
                    }
                    VideoOverflowMenu(
                        expanded = menuOpen,
                        isFavorite = item.isFavorite,
                        onDismiss = { menuOpen = false },
                        onPlay = onPlay,
                        onPlayAsAudio = onPlayAsAudio,
                        onToggleFavorite = onToggleFavorite,
                        onMoveToVault = onMoveToVault,
                        onRename = onRename,
                        onShowInfo = onShowInfo,
                        onDelete = onDelete,
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoListRow(
    item: MediaItemEntity,
    showCodecBadges: Boolean,
    onPlay: () -> Unit,
    onPlayAsAudio: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToVault: () -> Unit,
    onRename: () -> Unit,
    onShowInfo: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.width(108.dp)) {
                MediaThumbnail(item = item, aspectRatioValue = 16f / 10f, cornerRadius = 12.dp)
                if (item.durationMs > 0L) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp),
                        shape = RoundedCornerShape(5.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                    ) {
                        Text(
                            formatDuration(item.durationMs),
                            style = TimecodeMonoStyle,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (showCodecBadges) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (item.containerExt.isNotBlank()) CodecBadge(item.containerExt)
                        if (item.resolutionBadge.isNotBlank()) CodecBadge(item.resolutionBadge, accent = MaterialTheme.colorScheme.secondary)
                    }
                }
                Text(
                    buildString {
                        append(item.folderName)
                        val sz = formatFileSize(item.sizeBytes)
                        if (sz.isNotBlank()) append(" • $sz")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More actions")
                }
                VideoOverflowMenu(
                    expanded = menuOpen,
                    isFavorite = item.isFavorite,
                    onDismiss = { menuOpen = false },
                    onPlay = onPlay,
                    onPlayAsAudio = onPlayAsAudio,
                    onToggleFavorite = onToggleFavorite,
                    onMoveToVault = onMoveToVault,
                    onRename = onRename,
                    onShowInfo = onShowInfo,
                    onDelete = onDelete,
                )
            }
        }
    }
}

@Composable
private fun VideoOverflowMenu(
    expanded: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPlayAsAudio: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToVault: () -> Unit,
    onRename: () -> Unit,
    onShowInfo: () -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Play Video") },
            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
            onClick = { onDismiss(); onPlay() },
        )
        DropdownMenuItem(
            text = { Text("Play as Audio") },
            leadingIcon = { Icon(Icons.Rounded.Headphones, null) },
            onClick = { onDismiss(); onPlayAsAudio() },
        )
        DropdownMenuItem(
            text = { Text(if (isFavorite) "Remove Favorite" else "Add to Favorites") },
            leadingIcon = { Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null) },
            onClick = { onDismiss(); onToggleFavorite() },
        )
        DropdownMenuItem(
            text = { Text("Move to Private Space") },
            leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.tertiary) },
            onClick = { onDismiss(); onMoveToVault() },
        )
        DropdownMenuItem(
            text = { Text("Rename Label") },
            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
            onClick = { onDismiss(); onRename() },
        )
        DropdownMenuItem(
            text = { Text("Media Info") },
            leadingIcon = { Icon(Icons.Rounded.Info, null) },
            onClick = { onDismiss(); onShowInfo() },
        )
        DropdownMenuItem(
            text = { Text("Remove from Library", color = MaterialTheme.colorScheme.error) },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
            onClick = { onDismiss(); onDelete() },
        )
    }
}

@Composable
private fun FoldersListSection(
    linkedFolders: List<LinkedFolderEntity>,
    videos: List<MediaItemEntity>,
    onLinkFolder: () -> Unit,
    onRescan: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onOpenVideo: (MediaItemEntity) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onLinkFolder,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Link Folder")
                }
                OutlinedButton(
                    onClick = onRescan,
                    enabled = linkedFolders.isNotEmpty(),
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rescan")
                }
            }
        }
        if (linkedFolders.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(40.dp),
                        )
                        Text("No folders linked yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Select any folder with Android's secure folder picker. Permissions stay saved without broad storage access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(linkedFolders, key = { it.treeUri }) { folder ->
                val count = videos.count { it.folderName == folder.displayName }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(folder.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$count videos • ${folder.mediaCount} total scanned",
                                style = TechMonoStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onRemoveFolder(folder.treeUri) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Unlink folder")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideosEmptyHero(
    isFilteredEmpty: Boolean,
    onPickVideo: () -> Unit,
    onOpenFile: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_cinema_hero) else null
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(24.dp)),
            ) {
                val heroContext = androidx.compose.ui.platform.LocalContext.current
                val heroImageLoader = remember(heroContext) { com.example.VortexApp.getImageLoader(heroContext) }
                AsyncImage(
                    model = R.drawable.img_cinema_hero,
                    contentDescription = "VortexPlay Cinema Banner",
                    imageLoader = heroImageLoader,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CodecBadge("AV1", accent = Color(0xFF22D3EE))
                        CodecBadge("H.265", accent = Color(0xFFFF9F43))
                        CodecBadge("VP9", accent = Color(0xFF22D3EE))
                        CodecBadge("OPUS • FLAC", accent = Color(0xFFA78BFA))
                    }
                    Text(
                        text = if (isFilteredEmpty) "No matching videos" else "Every Format. Hardware Smooth.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = if (isFilteredEmpty) {
                            "Try clearing your filter or search query."
                        } else {
                            "100% offline playback for MP4, MKV, AVI, WebM, IAMF & MPEG-H with FFmpeg fallback and subtitles."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPickVideo,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("empty_pick_video_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Videos")
                }
                OutlinedButton(
                    onClick = onOpenFile,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("empty_open_file_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.VideoFile, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("MKV / AVI")
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Supported Engine Matrix", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Containers: MP4, MKV, AVI, WebM, MOV, FLV, MPEG-TS, Ogg, FLAC\n" +
                            "Video: H.264/AVC, H.265/HEVC, AV1, VP9, MPEG-4\n" +
                            "Audio: FFmpeg (AC-3, E-AC-3, DTS, TrueHD, ALAC, WMA), Opus, FLAC, AAC, Vorbis, IAMF & MPEG-H*",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "*IAMF and MPEG-H use platform MediaCodec decoders on supported Android devices.",
                        style = TechMonoStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}
