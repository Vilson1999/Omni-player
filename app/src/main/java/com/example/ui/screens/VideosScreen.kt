package com.example.ui.screens

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AppSettings
import com.example.data.LibraryViewMode
import com.example.data.LinkedFolderEntity
import com.example.data.MediaItemEntity
import com.example.data.MediaKind
import com.example.data.MediaListSorter
import com.example.data.MediaPermissionsHelper
import com.example.data.MediaSortField
import com.example.data.formatDuration
import com.example.data.formatFileSize
import com.example.ui.components.MediaInfoDialog
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.RenameMediaDialog
import com.example.ui.components.SortFilterDialog
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle
import java.util.Date
import java.util.Locale

private data class VideoFolderGroup(
    val name: String,
    val videos: List<MediaItemEntity>,
    val latestAddedAt: Long,
    val lastPlayedAt: Long,
    val totalSize: Long,
    val unplayedCount: Int,
)

@Composable
fun VideosScreen(
    videos: List<MediaItemEntity>,
    linkedFolders: List<LinkedFolderEntity>,
    lastPlayed: MediaItemEntity?,
    settings: AppSettings,
    searchQuery: String,
    isImporting: Boolean,
    isScanning: Boolean,
    onSearchChange: (String) -> Unit,
    onImportVideos: (List<android.net.Uri>) -> Unit,
    onLinkFolder: (android.net.Uri) -> Unit,
    onScanStorage: (AppSettings?) -> Unit,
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
    onOpenVault: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var perms by remember { mutableStateOf(MediaPermissionsHelper.inspect(context)) }
    var dismissedAllFilesHint by remember { mutableStateOf(false) }

    var selectedFolderName by remember { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<MediaItemEntity?>(null) }
    var infoTarget by remember { mutableStateOf<MediaItemEntity?>(null) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val updated = MediaPermissionsHelper.inspect(context)
                val gainedAccess = !perms.hasAnyMediaAccess && updated.hasAnyMediaAccess
                val gainedAllFiles = !perms.hasAllFilesAccess && updated.hasAllFilesAccess
                perms = updated
                if (gainedAccess || gainedAllFiles) {
                    onScanStorage(null)
                }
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

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris -> if (uris.isNotEmpty()) onImportVideos(uris) }

    val safVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> if (uris.isNotEmpty()) onImportVideos(uris) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> if (uri != null) onLinkFolder(uri) }

    if (selectedFolderName != null) {
        BackHandler {
            selectedFolderName = null
            if (searchOpen) {
                searchOpen = false
                onSearchChange("")
            }
        }
    }

    val query = searchQuery.trim()

    val visibleVideos = remember(videos, settings.excludedFolderNames, settings.minVideoDurationSec) {
        val excluded = settings.excludedFolderNames.map { it.trim().lowercase(Locale.US) }.toSet()
        val minMs = settings.minVideoDurationSec.coerceAtLeast(0) * 1000L
        videos.filter { item ->
            val folder = item.folderName.ifBlank { "Internal" }.trim().lowercase(Locale.US)
            val excludedMatch = excluded.isNotEmpty() && folder in excluded
            val tooShort = minMs > 0L && item.durationMs in 1L until minMs
            !excludedMatch && !tooShort
        }
    }

    val sortedAllVideos = remember(visibleVideos, settings.sortField, settings.sortAscending) {
        MediaListSorter.sort(visibleVideos, settings.sortField, settings.sortAscending)
    }

    val folderGroups = remember(
        visibleVideos,
        linkedFolders,
        settings.excludedFolderNames,
        settings.viewMode,
        settings.sortField,
        settings.sortAscending,
        query,
    ) {
        val excluded = settings.excludedFolderNames.map { it.trim().lowercase(Locale.US) }.toSet()
        val byFolder = visibleVideos.groupBy { it.folderName.ifBlank { "Internal" } }.toMutableMap()
        if (settings.viewMode == LibraryViewMode.ALL_FOLDERS) {
            linkedFolders.forEach { linked ->
                if (!byFolder.containsKey(linked.displayName) && linked.displayName.trim().lowercase(Locale.US) !in excluded) {
                    byFolder[linked.displayName] = emptyList()
                }
            }
        }
        val groups = byFolder.map { (name, items) ->
            VideoFolderGroup(
                name = name,
                videos = MediaListSorter.sort(items, settings.sortField, settings.sortAscending),
                latestAddedAt = items.maxOfOrNull { it.addedAt } ?: 0L,
                lastPlayedAt = items.maxOfOrNull { it.lastPlayedAt } ?: 0L,
                totalSize = items.sumOf { it.sizeBytes },
                unplayedCount = items.count { it.lastPlayedAt == 0L },
            )
        }.filter { group ->
            query.isEmpty() ||
                group.name.contains(query, ignoreCase = true) ||
                group.videos.any { it.title.contains(query, ignoreCase = true) }
        }
        val ordered = when (settings.sortField) {
            MediaSortField.DATE -> groups.sortedBy { it.latestAddedAt }
            MediaSortField.PLAYED_TIME -> groups.sortedBy { it.lastPlayedAt }
            MediaSortField.SIZE -> groups.sortedBy { it.totalSize }
            MediaSortField.LENGTH -> groups.sortedBy { g -> g.videos.sumOf { it.durationMs } }
            else -> groups.sortedBy { it.name.lowercase(Locale.US) }
        }
        if (settings.sortAscending) ordered else ordered.reversed()
    }

    val folderVideos = remember(selectedFolderName, visibleVideos, query, settings.sortField, settings.sortAscending) {
        val name = selectedFolderName ?: return@remember emptyList()
        val list = visibleVideos.filter {
            it.folderName.ifBlank { "Internal" } == name &&
                (query.isEmpty() || it.title.contains(query, ignoreCase = true) || it.containerExt.contains(query, ignoreCase = true))
        }
        MediaListSorter.sort(list, settings.sortField, settings.sortAscending)
    }

    val flatFiles = remember(sortedAllVideos, query) {
        if (query.isEmpty()) sortedAllVideos
        else sortedAllVideos.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.folderName.contains(query, ignoreCase = true) ||
                it.containerExt.contains(query, ignoreCase = true)
        }
    }

    val recentVideo = remember(lastPlayed, visibleVideos) {
        when {
            lastPlayed != null &&
                !lastPlayed.isPrivateVault &&
                lastPlayed.lastPlayedAt > 0L &&
                lastPlayed.mediaKind == MediaKind.VIDEO -> lastPlayed
            else -> visibleVideos
                .filter { it.lastPlayedAt > 0L && !it.isPrivateVault && it.mediaKind == MediaKind.VIDEO }
                .maxByOrNull { it.lastPlayedAt }
        }
    }
    val recentFolderName = remember(recentVideo, folderGroups) {
        recentVideo?.folderName?.ifBlank { "Internal" }
            ?: folderGroups.filter { it.lastPlayedAt > 0L }.maxByOrNull { it.lastPlayedAt }?.name
    }
    val fabResumeItem = if (selectedFolderName == null) recentVideo else null
    val fabTargetQueue = remember(fabResumeItem, sortedAllVideos) {
        if (fabResumeItem != null) {
            val targetFolder = fabResumeItem.folderName.ifBlank { "Internal" }
            sortedAllVideos.filter { it.folderName.ifBlank { "Internal" } == targetFolder }
                .ifEmpty { sortedAllVideos }
        } else {
            sortedAllVideos
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            if (selectedFolderName != null) {
                // Flow-style folder detail header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            selectedFolderName = null
                            if (searchOpen) {
                                searchOpen = false
                                onSearchChange("")
                            }
                        },
                        modifier = Modifier.testTag("folder_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to folders",
                        )
                    }
                    Text(
                        text = selectedFolderName.orEmpty(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            folderVideos.firstOrNull()?.let { onOpenVideo(it, folderVideos) }
                        },
                        enabled = folderVideos.isNotEmpty(),
                        modifier = Modifier.testTag("folder_play_first_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play folder")
                    }
                    IconButton(
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) onSearchChange("")
                        },
                        modifier = Modifier.testTag("folder_search_button"),
                    ) {
                        Icon(
                            if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search folder",
                        )
                    }
                    IconButton(
                        onClick = { onUpdateSettings { it.copy(gridView = !it.gridView) } },
                        modifier = Modifier.testTag("folder_layout_toggle"),
                    ) {
                        Icon(
                            if (settings.gridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = if (settings.gridView) "Switch to list view" else "Switch to grid view",
                        )
                    }
                }
            } else {
                // mpvRx-style Home header with strictly 3 controls: Search, Sort+Filter, 3-dot Menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val brandInteraction = remember { MutableInteractionSource() }
                    @OptIn(ExperimentalFoundationApi::class)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                interactionSource = brandInteraction,
                                indication = null,
                                onClick = {},
                                onDoubleClick = onOpenVault,
                            )
                            .testTag("home_player_icon_brand"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "VortexPlay",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = "VortexPlay",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // 1. Search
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
                    // 2. Sort + Filter (opens MX Player-style modal dialog)
                    IconButton(
                        onClick = { showSortDialog = true },
                        modifier = Modifier.testTag("videos_sort_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort and filter",
                        )
                    }
                    // 3. 3-dot overflow menu (Settings + extra actions live here)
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
                                leadingIcon = {
                                    Icon(Icons.Rounded.Settings, null, tint = MaterialTheme.colorScheme.primary)
                                },
                                text = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenSettings()
                                },
                                modifier = Modifier.testTag("home_menu_settings"),
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                text = { Text("Scan Storage") },
                                onClick = {
                                    overflowExpanded = false
                                    if (perms.hasAnyMediaAccess) {
                                        onScanStorage(null)
                                    } else {
                                        mediaPermissionLauncher.launch(MediaPermissionsHelper.requiredRuntimePermissions())
                                    }
                                },
                                modifier = Modifier.testTag("home_menu_scan"),
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.VideoLibrary, null) },
                                text = { Text("Add Video (Picker)") },
                                onClick = {
                                    overflowExpanded = false
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.VideoFile, null) },
                                text = { Text("Open MKV / AVI File") },
                                onClick = {
                                    overflowExpanded = false
                                    safVideoPicker.launch(arrayOf("video/*", "application/octet-stream"))
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                                text = { Text("Link Folder") },
                                onClick = {
                                    overflowExpanded = false
                                    folderPicker.launch(null)
                                },
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Memory, null) },
                                text = { Text("Engine & Codec Settings") },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenCodecSettings()
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.secondary)
                                },
                                text = { Text("Remove Missing Files", color = MaterialTheme.colorScheme.secondary) },
                                onClick = {
                                    overflowExpanded = false
                                    onCleanupMissing()
                                },
                            )
                        }
                    }
                }
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search folders, titles, mkv, mp4...") },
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

            if (isImporting || isScanning) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Permission banners on Home root
            if (selectedFolderName == null) {
                if (!perms.hasAnyMediaAccess) {
                    PermissionRequestBanner(
                        title = "Allow Storage Access",
                        subtitle = "Auto-scan all video & music folders on your device, including hidden and .nomedia folders.",
                        primaryLabel = "Grant Access",
                        secondaryLabel = "All Files",
                        onPrimary = {
                            mediaPermissionLauncher.launch(MediaPermissionsHelper.requiredRuntimePermissions())
                        },
                        onSecondary = {
                            MediaPermissionsHelper.openAllFilesAccessSettings(context)
                        },
                    )
                } else if (!perms.hasAllFilesAccess && !dismissedAllFilesHint &&
                    (settings.showHiddenFilesAndFolders || !settings.recognizeNoMedia)
                ) {
                    CompactAllFilesHint(
                        onEnable = { MediaPermissionsHelper.openAllFilesAccessSettings(context) },
                        onDismiss = { dismissedAllFilesHint = true },
                    )
                }
            }

            // Content body
            when {
                selectedFolderName != null -> {
                    VideoCollectionContent(
                        items = folderVideos,
                        settings = settings,
                        emptyTitle = "Folder is empty",
                        emptySubtitle = "No videos match your filter in this folder.",
                        onPlay = { item -> onOpenVideo(item, folderVideos) },
                        onPlayAsAudio = onPlayAsAudio,
                        onToggleFavorite = onToggleFavorite,
                        onMoveToVault = onMoveToVault,
                        onRename = { renameTarget = it },
                        onShowInfo = { infoTarget = it },
                        onDelete = onDelete,
                    )
                }

                settings.viewMode == LibraryViewMode.FILES -> {
                    VideoCollectionContent(
                        items = flatFiles,
                        settings = settings,
                        emptyTitle = "No videos found",
                        emptySubtitle = if (perms.hasAnyMediaAccess) {
                            "Tap Scan Storage in the ⋮ menu or add a video."
                        } else {
                            "Grant media access above to auto-scan your device."
                        },
                        onPlay = { item -> onOpenVideo(item, flatFiles) },
                        onPlayAsAudio = onPlayAsAudio,
                        onToggleFavorite = onToggleFavorite,
                        onMoveToVault = onMoveToVault,
                        onRename = { renameTarget = it },
                        onShowInfo = { infoTarget = it },
                        onDelete = onDelete,
                    )
                }

                folderGroups.isEmpty() -> {
                    FoldersEmptyState(
                        hasPermission = perms.hasAnyMediaAccess,
                        isScanning = isScanning,
                        onGrantPermission = {
                            mediaPermissionLauncher.launch(MediaPermissionsHelper.requiredRuntimePermissions())
                        },
                        onScan = { onScanStorage(null) },
                        onPickVideo = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                    )
                }

                settings.gridView -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(settings.gridColumns.coerceIn(2, 4)),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (settings.compactLibraryCards) 8.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (settings.compactLibraryCards) 8.dp else 12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(folderGroups, key = { it.name }) { folder ->
                            FolderGridCard(
                                folder = folder,
                                isRecentFolder = folder.name.equals(recentFolderName, ignoreCase = true),
                                onClick = { selectedFolderName = folder.name },
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 140.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(folderGroups, key = { it.name }) { folder ->
                            FolderListRow(
                                folder = folder,
                                isRecentFolder = folder.name.equals(recentFolderName, ignoreCase = true),
                                onClick = { selectedFolderName = folder.name },
                            )
                        }
                    }
                }
            }
        }

        // Squircle Play/Resume FAB bottom-right
        if (fabResumeItem != null) {
            FloatingActionButton(
                onClick = { onOpenVideo(fabResumeItem, fabTargetQueue.ifEmpty { listOf(fabResumeItem) }) },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .size(56.dp)
                    .testTag("home_play_fab"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Resume last video",
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }

    if (showSortDialog) {
        SortFilterDialog(
            initialSettings = settings,
            onDismiss = { showSortDialog = false },
            onApply = { updated, scanChanged ->
                onUpdateSettings { updated }
                showSortDialog = false
                if (scanChanged) {
                    onScanStorage(updated)
                }
            },
        )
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
private fun FolderListRow(
    folder: VideoFolderGroup,
    isRecentFolder: Boolean,
    onClick: () -> Unit,
) {
    val folderIconTint = if (isRecentFolder) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val badgeIconTint = if (isRecentFolder) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    }
    val titleColor = if (isRecentFolder) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag("folder_row_${folder.name}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(width = 64.dp, height = 54.dp)) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = folderIconTint,
                modifier = Modifier
                    .size(58.dp)
                    .align(Alignment.CenterStart),
            )
            if (folder.name.equals("Camera", ignoreCase = true)) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = badgeIconTint,
                    modifier = Modifier
                        .size(21.dp)
                        .align(Alignment.Center)
                        .offset(x = (-3).dp, y = 4.dp),
                )
            }
            if (folder.unplayedCount in 1..99 && folder.videos.size > 1 && folder.unplayedCount < folder.videos.size) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp),
                ) {
                    Text(
                        text = folder.unplayedCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isRecentFolder) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                val count = folder.videos.size
                Text(
                    text = "$count ${if (count == 1) "video" else "videos"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun FolderGridCard(
    folder: VideoFolderGroup,
    isRecentFolder: Boolean,
    onClick: () -> Unit,
) {
    val folderIconTint = if (isRecentFolder) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    val badgeIconTint = if (isRecentFolder) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    }
    val titleColor = if (isRecentFolder) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("folder_grid_${folder.name}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = folderIconTint,
                    modifier = Modifier.size(56.dp),
                )
                if (folder.name.equals("Camera", ignoreCase = true)) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = badgeIconTint,
                        modifier = Modifier
                            .size(20.dp)
                            .offset(y = 4.dp),
                    )
                }
            }
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isRecentFolder) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                val count = folder.videos.size
                Text(
                    text = "$count ${if (count == 1) "video" else "videos"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun VideoCollectionContent(
    items: List<MediaItemEntity>,
    settings: AppSettings,
    emptyTitle: String,
    emptySubtitle: String,
    onPlay: (MediaItemEntity) -> Unit,
    onPlayAsAudio: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onMoveToVault: (MediaItemEntity) -> Unit,
    onRename: (MediaItemEntity) -> Unit,
    onShowInfo: (MediaItemEntity) -> Unit,
    onDelete: (MediaItemEntity) -> Unit,
) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp),
                )
                Text(emptyTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    emptySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else if (settings.gridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(settings.gridColumns.coerceIn(2, 4)),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
            horizontalArrangement = Arrangement.spacedBy(if (settings.compactLibraryCards) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (settings.compactLibraryCards) 10.dp else 14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(items, key = { it.id }) { item ->
                FlowVideoGridCard(
                    item = item,
                    settings = settings,
                    onPlay = { onPlay(item) },
                    onPlayAsAudio = { onPlayAsAudio(item) },
                    onToggleFavorite = { onToggleFavorite(item) },
                    onMoveToVault = { onMoveToVault(item) },
                    onRename = { onRename(item) },
                    onShowInfo = { onShowInfo(item) },
                    onDelete = { onDelete(item) },
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(items, key = { it.id }) { item ->
                FlowVideoListRow(
                    item = item,
                    settings = settings,
                    onPlay = { onPlay(item) },
                    onPlayAsAudio = { onPlayAsAudio(item) },
                    onToggleFavorite = { onToggleFavorite(item) },
                    onMoveToVault = { onMoveToVault(item) },
                    onRename = { onRename(item) },
                    onShowInfo = { onShowInfo(item) },
                    onDelete = { onDelete(item) },
                )
            }
        }
    }
}

@Composable
private fun FlowVideoListRow(
    item: MediaItemEntity,
    settings: AppSettings,
    onPlay: () -> Unit,
    onPlayAsAudio: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToVault: () -> Unit,
    onRename: () -> Unit,
    onShowInfo: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val singleRowMeta = remember(item) { buildSingleRowVideoMeta(item) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay)
            .padding(vertical = if (settings.compactLibraryCards) 3.dp else 6.dp)
            .testTag("video_row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (settings.fieldThumbnail) {
            Box(
                modifier = Modifier
                    .width(if (settings.compactLibraryCards) 92.dp else 108.dp)
                    .height(if (settings.compactLibraryCards) 52.dp else 62.dp),
            ) {
                MediaThumbnail(item = item, aspectRatioValue = 16f / 9f, cornerRadius = 8.dp)
                if (settings.fieldLength && settings.displayLengthOverThumbnail && item.durationMs > 0L) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.80f),
                    ) {
                        Text(
                            text = formatDuration(item.durationMs),
                            style = TimecodeMonoStyle.copy(fontSize = 10.sp),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                if (item.progressFraction > 0f) {
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    lineHeight = 18.sp,
                ),
                color = if (item.lastPlayedAt > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (singleRowMeta.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = singleRowMeta,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.8.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.testTag("video_menu_${item.id}"),
            ) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "More actions",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowVideoGridCard(
    item: MediaItemEntity,
    settings: AppSettings,
    onPlay: () -> Unit,
    onPlayAsAudio: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToVault: () -> Unit,
    onRename: () -> Unit,
    onShowInfo: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val chips = remember(item, settings) { buildMetadataChips(item, settings).take(3) }

    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_card_${item.id}"),
    ) {
        Column {
            if (settings.fieldThumbnail) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    MediaThumbnail(item = item, aspectRatioValue = 16f / 9f, cornerRadius = 12.dp)
                    if (settings.fieldLength && settings.displayLengthOverThumbnail && item.durationMs > 0L) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp),
                            shape = RoundedCornerShape(5.dp),
                            color = Color.Black.copy(alpha = 0.8f),
                        ) {
                            Text(
                                formatDuration(item.durationMs),
                                style = TimecodeMonoStyle.copy(fontSize = 10.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    if (!item.subtitleUriString.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                            shape = RoundedCornerShape(5.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                        ) {
                            Icon(
                                Icons.Rounded.Subtitles,
                                contentDescription = "Has subtitle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(3.dp).size(13.dp),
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
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 0.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (item.lastPlayedAt > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (chips.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            chips.forEach { chip ->
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Text(
                                        chip,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", modifier = Modifier.size(18.dp))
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

private fun buildMetadataChips(item: MediaItemEntity, settings: AppSettings): List<String> = buildList {
    if (settings.fieldResolution && item.resolutionBadge.isNotBlank()) add(item.resolutionBadge)
    if (settings.fieldSize) {
        val sz = formatFileSize(item.sizeBytes)
        if (sz.isNotBlank()) add(sz)
    }
    if (settings.fieldDate && item.addedAt > 0L) {
        add(DateFormat.format("d MMM", Date(item.addedAt)).toString())
    }
    if (settings.fieldExtension && item.containerExt.isNotBlank()) {
        add(item.containerExt.uppercase(Locale.US))
    }
    if (settings.fieldLength && !settings.displayLengthOverThumbnail && item.durationMs > 0L) {
        add(formatDuration(item.durationMs))
    }
    if (settings.fieldPlayedTime && item.lastPlayedAt > 0L) {
        add("Played ${DateFormat.format("d MMM", Date(item.lastPlayedAt))}")
    }
    if (settings.fieldPath && item.folderName.isNotBlank()) {
        add(item.folderName)
    }
    if (settings.fieldFrameRate && item.videoCodec.isNotBlank()) {
        add(item.videoCodec)
    }
}

private fun buildSingleRowVideoMeta(item: MediaItemEntity): String = buildList {
    if (item.resolutionBadge.isNotBlank()) add(item.resolutionBadge)
    if (item.durationMs > 0L) add(formatDuration(item.durationMs))
    if (item.addedAt > 0L) add(DateFormat.format("d MMM", Date(item.addedAt)).toString())
    val sz = formatFileSize(item.sizeBytes)
    if (sz.isNotBlank()) add(sz)
    val codec = shortVideoCodecLabel(item)
    if (codec.isNotBlank()) add(codec)
}.joinToString(" • ")

private fun shortVideoCodecLabel(item: MediaItemEntity): String {
    val raw = item.videoCodec.trim()
    if (raw.isEmpty()) return item.containerExt.uppercase(Locale.US)
    val lower = raw.lowercase(Locale.US)
    return when {
        "hevc" in lower || "265" in lower -> "HEVC"
        "avc" in lower || "264" in lower -> "H.264"
        "av01" in lower || "av1" in lower -> "AV1"
        "vp9" in lower -> "VP9"
        "vp8" in lower -> "VP8"
        "mpeg" in lower -> "MPEG"
        else -> raw.substringBefore('/').substringBefore(' ').trim().uppercase(Locale.US)
    }
}

@Composable
private fun PermissionRequestBanner(
    title: String,
    subtitle: String,
    primaryLabel: String,
    secondaryLabel: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("media_permission_banner"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPrimary, modifier = Modifier.testTag("grant_media_permission_button")) {
                    Text(primaryLabel)
                }
                OutlinedButton(onClick = onSecondary, modifier = Modifier.testTag("grant_all_files_button")) {
                    Text(secondaryLabel)
                }
            }
        }
    }
}

@Composable
private fun CompactAllFilesHint(
    onEnable: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Enable All Files Access to scan hidden & .nomedia folders",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onEnable, modifier = Modifier.testTag("hint_all_files_button")) {
                Text("Enable")
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss hint", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun FoldersEmptyState(
    hasPermission: Boolean,
    isScanning: Boolean,
    onGrantPermission: () -> Unit,
    onScan: () -> Unit,
    onPickVideo: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = when {
                isScanning -> "Scanning device storage..."
                hasPermission -> "No video folders found"
                else -> "Ready to scan your device"
            },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasPermission) {
                "Tap Scan Now to refresh storage including hidden and .nomedia folders, or add a video directly."
            } else {
                "Grant storage access so VortexPlay can automatically find all video and audio folders."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasPermission) {
                Button(onClick = onScan, modifier = Modifier.testTag("empty_scan_button")) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan Now")
                }
            } else {
                Button(onClick = onGrantPermission, modifier = Modifier.testTag("empty_grant_button")) {
                    Text("Grant Access")
                }
            }
            OutlinedButton(onClick = onPickVideo) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Video")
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
