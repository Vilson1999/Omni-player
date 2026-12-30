package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.LyricLine
import com.example.data.LyricsParser
import com.example.data.MediaItemEntity
import com.example.data.MediaListSorter
import com.example.data.PlaylistEntity
import com.example.data.PlaylistEntryEntity
import com.example.data.formatDuration
import kotlinx.coroutines.launch
import com.example.playback.PlaybackUiState
import com.example.ui.components.AnimatedAudioWaveBars
import com.example.ui.components.CodecBadge
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.SortFilterDialog
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle
import java.io.File
import java.util.Locale

private val MUSIC_TABS = listOf("Songs", "Albums", "Artists", "Playlists", "Folders")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioLibraryScreen(
    tracks: List<MediaItemEntity>,
    playlists: List<PlaylistEntity>,
    playlistEntries: List<PlaylistEntryEntity>,
    playbackState: PlaybackUiState,
    settings: AppSettings,
    onImportAudio: (List<android.net.Uri>) -> Unit,
    onPlayTrack: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onDeleteTrack: (MediaItemEntity) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddToPlaylist: (String, String) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenSettings: () -> Unit = {},
    onScanStorage: (AppSettings?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(settings.musicStartTab.index.coerceIn(0, MUSIC_TABS.lastIndex)) }
    var selectedFolderFilter by remember { mutableStateOf<String?>(null) }
    var folderMenuOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSortDialog by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var trackActionTarget by remember { mutableStateOf<MediaItemEntity?>(null) }
    var playlistPickerTarget by remember { mutableStateOf<MediaItemEntity?>(null) }

    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var activeAlbumName by remember { mutableStateOf<String?>(null) }
    var activeArtistName by remember { mutableStateOf<String?>(null) }
    var activeDrillFolder by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> if (uris.isNotEmpty()) onImportAudio(uris) }

    val visibleTracks = remember(tracks, settings.excludedFolderNames, settings.minAudioDurationSec) {
        val excluded = settings.excludedFolderNames.map { it.trim().lowercase(Locale.US) }.toSet()
        val minMs = settings.minAudioDurationSec.coerceAtLeast(0) * 1000L
        tracks.filter { t ->
            val folder = t.folderName.ifBlank { "Internal" }.trim().lowercase(Locale.US)
            val excludedMatch = excluded.isNotEmpty() && folder in excluded
            val tooShort = minMs > 0L && t.durationMs in 1L until minMs
            !excludedMatch && !tooShort
        }
    }

    val allFolders = remember(visibleTracks) {
        visibleTracks.map { it.folderName.ifBlank { "Internal" } }.distinct().sortedBy { it.lowercase(Locale.US) }
    }

    val filteredTracks = remember(visibleTracks, selectedFolderFilter, searchQuery, settings.sortField, settings.sortAscending) {
        val q = searchQuery.trim()
        val base = visibleTracks.filter { t ->
            val matchesFolder = selectedFolderFilter == null || t.folderName.ifBlank { "Internal" } == selectedFolderFilter
            val matchesQuery = q.isEmpty() ||
                t.title.contains(q, ignoreCase = true) ||
                t.artist.contains(q, ignoreCase = true) ||
                t.album.contains(q, ignoreCase = true) ||
                t.folderName.contains(q, ignoreCase = true)
            matchesFolder && matchesQuery
        }
        MediaListSorter.sort(base, settings.sortField, settings.sortAscending)
    }

    val albums = remember(filteredTracks) {
        filteredTracks.groupBy { it.album.ifBlank { "Unknown Album" } }
            .entries
            .sortedBy { it.key.lowercase(Locale.US) }
    }

    val artists = remember(filteredTracks) {
        filteredTracks.groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .entries
            .sortedBy { it.key.lowercase(Locale.US) }
    }

    val folderGroups = remember(filteredTracks) {
        filteredTracks.groupBy { it.folderName.ifBlank { "Internal" } }
            .entries
            .sortedBy { it.key.lowercase(Locale.US) }
    }

    val hasDetailDrill = activePlaylistId != null || activeAlbumName != null || activeArtistName != null || activeDrillFolder != null
    if (hasDetailDrill) {
        BackHandler {
            activePlaylistId = null
            activeAlbumName = null
            activeArtistName = null
            activeDrillFolder = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // mpvRx-style Music Header: Title + Folder Filter Pill + Search + Sort + Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Music",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    Surface(
                        onClick = { folderMenuOpen = true },
                        shape = RoundedCornerShape(50),
                        color = if (selectedFolderFilter != null) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        } else {
                            Color.Transparent
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selectedFolderFilter != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("music_folder_filter_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = "Filter by music folder",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = folderMenuOpen,
                        onDismissRequest = { folderMenuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("All folders (${visibleTracks.size})") },
                            trailingIcon = {
                                if (selectedFolderFilter == null) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                selectedFolderFilter = null
                                folderMenuOpen = false
                            },
                        )
                        if (allFolders.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                        allFolders.forEach { folder ->
                            val count = visibleTracks.count { it.folderName.ifBlank { "Internal" } == folder }
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(18.dp)) },
                                text = { Text("$folder ($count)") },
                                trailingIcon = {
                                    if (selectedFolderFilter == folder) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    selectedFolderFilter = folder
                                    folderMenuOpen = false
                                },
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(18.dp)) },
                            text = { Text("Equalizer") },
                            onClick = {
                                folderMenuOpen = false
                                showEqualizer = true
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp)) },
                            text = { Text("Import Audio Files") },
                            onClick = {
                                folderMenuOpen = false
                                audioPicker.launch(arrayOf("*/*"))
                            },
                        )
                    }
                }
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier.testTag("music_search_button"),
                ) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search music",
                    )
                }
                IconButton(
                    onClick = { showSortDialog = true },
                    modifier = Modifier.testTag("music_sort_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort music",
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("music_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Open settings",
                    )
                }
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search songs, artists, albums...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("music_search_input"),
                )
            }

            // Scrollable underline tabs: Songs | Albums | Artists | Playlists | Folders
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                edgePadding = 12.dp,
                divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) },
            ) {
                MUSIC_TABS.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            selectedTab = idx
                            activePlaylistId = null
                            activeAlbumName = null
                            activeArtistName = null
                            activeDrillFolder = null
                        },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selectedTab == idx) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        modifier = Modifier.testTag("music_tab_${label.lowercase(Locale.US)}"),
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    if (filteredTracks.isEmpty()) {
                        AudioEmptyState(onImport = { audioPicker.launch(arrayOf("*/*")) })
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(top = 6.dp, bottom = 160.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredTracks, key = { it.id }) { track ->
                                val isCurrent = playbackState.currentItem?.id == track.id
                                AudioTrackRow(
                                    track = track,
                                    isCurrent = isCurrent,
                                    isPlaying = isCurrent && playbackState.isPlaying,
                                    onClick = { onPlayTrack(track, filteredTracks) },
                                    onLongClick = { trackActionTarget = track },
                                )
                            }
                        }
                    }
                }

                1 -> {
                    val albumDrill = activeAlbumName
                    if (albumDrill != null) {
                        val songs = filteredTracks.filter { it.album.ifBlank { "Unknown Album" } == albumDrill }
                        DrillDownSongsList(
                            title = albumDrill,
                            songs = songs,
                            playbackState = playbackState,
                            onBack = { activeAlbumName = null },
                            onPlayTrack = onPlayTrack,
                            onLongClick = { trackActionTarget = it },
                        )
                    } else if (albums.isEmpty()) {
                        AudioEmptyState(onImport = { audioPicker.launch(arrayOf("*/*")) })
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(albums, key = { it.key }) { (albumName, songs) ->
                                GroupSummaryRow(
                                    icon = Icons.Rounded.Album,
                                    title = albumName,
                                    subtitle = "${songs.firstOrNull()?.artist?.ifBlank { "Unknown Artist" } ?: "Unknown Artist"} • ${songs.size} ${if (songs.size == 1) "song" else "songs"}",
                                    onClick = { activeAlbumName = albumName },
                                )
                            }
                            item { Spacer(Modifier.height(140.dp)) }
                        }
                    }
                }

                2 -> {
                    val artistDrill = activeArtistName
                    if (artistDrill != null) {
                        val songs = filteredTracks.filter { it.artist.ifBlank { "Unknown Artist" } == artistDrill }
                        DrillDownSongsList(
                            title = artistDrill,
                            songs = songs,
                            playbackState = playbackState,
                            onBack = { activeArtistName = null },
                            onPlayTrack = onPlayTrack,
                            onLongClick = { trackActionTarget = it },
                        )
                    } else if (artists.isEmpty()) {
                        AudioEmptyState(onImport = { audioPicker.launch(arrayOf("*/*")) })
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(artists, key = { it.key }) { (artistName, songs) ->
                                val albumCount = songs.map { it.album.ifBlank { "Unknown Album" } }.distinct().size
                                GroupSummaryRow(
                                    icon = Icons.Rounded.Person,
                                    title = artistName,
                                    subtitle = "$albumCount ${if (albumCount == 1) "album" else "albums"} • ${songs.size} ${if (songs.size == 1) "song" else "songs"}",
                                    onClick = { activeArtistName = artistName },
                                )
                            }
                            item { Spacer(Modifier.height(140.dp)) }
                        }
                    }
                }

                3 -> {
                    val selectedPlaylist = playlists.find { it.id == activePlaylistId }
                    if (selectedPlaylist != null) {
                        val memberIds = playlistEntries.filter { it.playlistId == selectedPlaylist.id }.map { it.mediaId }.toSet()
                        val members = tracks.filter { it.id in memberIds }
                        DrillDownSongsList(
                            title = selectedPlaylist.name,
                            songs = members,
                            playbackState = playbackState,
                            emptyHint = "Long-press any song to add it to this playlist.",
                            onBack = { activePlaylistId = null },
                            onPlayTrack = onPlayTrack,
                            onLongClick = { trackActionTarget = it },
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 160.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item {
                                Button(
                                    onClick = { showCreatePlaylist = true },
                                    modifier = Modifier.fillMaxWidth().testTag("create_playlist_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("New Playlist")
                                }
                            }
                            items(playlists, key = { it.id }) { pl ->
                                val count = playlistEntries.count { it.playlistId == pl.id }
                                Surface(
                                    onClick = { activePlaylistId = pl.id },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.QueueMusic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                            Text("$count ${if (count == 1) "song" else "songs"}", style = TechMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    val folderDrill = activeDrillFolder
                    if (folderDrill != null) {
                        val songs = filteredTracks.filter { it.folderName.ifBlank { "Internal" } == folderDrill }
                        DrillDownSongsList(
                            title = folderDrill,
                            songs = songs,
                            playbackState = playbackState,
                            onBack = { activeDrillFolder = null },
                            onPlayTrack = onPlayTrack,
                            onLongClick = { trackActionTarget = it },
                        )
                    } else if (folderGroups.isEmpty()) {
                        AudioEmptyState(onImport = { audioPicker.launch(arrayOf("*/*")) })
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(folderGroups, key = { it.key }) { (folder, list) ->
                                GroupSummaryRow(
                                    icon = Icons.Rounded.Folder,
                                    title = folder,
                                    subtitle = "${list.size} ${if (list.size == 1) "song" else "songs"}",
                                    onClick = { activeDrillFolder = folder },
                                )
                            }
                            item { Spacer(Modifier.height(140.dp)) }
                        }
                    }
                }
            }
        }

        // Squircle Play/Resume FAB above bottom bar
        val fabTarget = playbackState.currentItem?.takeIf { !it.isPrivateVault } ?: filteredTracks.firstOrNull()
        if (fabTarget != null) {
            FloatingActionButton(
                onClick = { onPlayTrack(fabTarget, filteredTracks.ifEmpty { listOf(fabTarget) }) },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .size(56.dp)
                    .testTag("music_play_fab"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play music",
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
                if (scanChanged) onScanStorage(updated)
            },
        )
    }

    if (showEqualizer) {
        EqualizerBottomSheet(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showEqualizer = false },
        )
    }

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePlaylist(name)
                        showCreatePlaylist = false
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") } },
        )
    }

    trackActionTarget?.let { track ->
        ModalBottomSheet(onDismissRequest = { trackActionTarget = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildSubtitleLine(track),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SheetActionRow(Icons.Rounded.PlayArrow, "Play Now") {
                    trackActionTarget = null
                    onPlayTrack(track, filteredTracks)
                }
                SheetActionRow(
                    if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
                ) {
                    trackActionTarget = null
                    onToggleFavorite(track)
                }
                SheetActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist") {
                    trackActionTarget = null
                    playlistPickerTarget = track
                }
                SheetActionRow(Icons.Rounded.GraphicEq, "Equalizer") {
                    trackActionTarget = null
                    showEqualizer = true
                }
                SheetActionRow(Icons.Rounded.DeleteOutline, "Remove from Library", tint = MaterialTheme.colorScheme.error) {
                    trackActionTarget = null
                    onDeleteTrack(track)
                }
            }
        }
    }

    playlistPickerTarget?.let { track ->
        AlertDialog(
            onDismissRequest = { playlistPickerTarget = null },
            title = { Text("Add to Playlist") },
            text = {
                if (playlists.isEmpty()) {
                    Text("No playlists yet. Create one in the Playlists tab first.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        playlists.forEach { pl ->
                            Surface(
                                onClick = {
                                    onAddToPlaylist(pl.id, track.id)
                                    playlistPickerTarget = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(pl.name, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { playlistPickerTarget = null }) { Text("Close") } },
        )
    }
}

@Composable
private fun DrillDownSongsList(
    title: String,
    songs: List<MediaItemEntity>,
    playbackState: PlaybackUiState,
    emptyHint: String = "No songs here yet.",
    onBack: () -> Unit,
    onPlayTrack: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onLongClick: (MediaItemEntity) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 6.dp, bottom = 160.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (songs.isNotEmpty()) {
                    IconButton(onClick = { onPlayTrack(songs.first(), songs) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play all", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (songs.isEmpty()) {
            item {
                Text(
                    emptyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp),
                )
            }
        } else {
            items(songs, key = { it.id }) { track ->
                val isCurrent = playbackState.currentItem?.id == track.id
                AudioTrackRow(
                    track = track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    onClick = { onPlayTrack(track, songs) },
                    onLongClick = { onLongClick(track) },
                )
            }
        }
    }
}

@Composable
private fun GroupSummaryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

private fun buildSubtitleLine(track: MediaItemEntity): String {
    val artist = track.artist.ifBlank { "Unknown Artist" }
    val album = track.album.ifBlank { "Unknown Album" }
    return "$artist • $album"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AudioTrackRow(
    track: MediaItemEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                else Color.Transparent,
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 9.dp)
            .testTag("music_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (track.thumbnailPath != null) {
                MediaThumbnail(item = track, modifier = Modifier.fillMaxSize(), cornerRadius = 12.dp)
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildSubtitleLine(track),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        if (track.durationMs > 0L) {
            Text(
                text = formatDurationPadded(track.durationMs),
                style = TimecodeMonoStyle.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatDurationPadded(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

@Composable
private fun AudioEmptyState(onImport: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_audio_artwork) else null
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val context = LocalContext.current
        val imageLoader = remember(context) { com.example.VortexApp.getImageLoader(context) }
        AsyncImage(
            model = R.drawable.img_audio_artwork,
            contentDescription = "Music Library",
            imageLoader = imageLoader,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(28.dp)),
        )
        Spacer(Modifier.height(18.dp))
        Text("No music found", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            "Grant storage access on Home to auto-scan all audio folders, or import files manually.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onImport, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(48.dp)) {
            Icon(Icons.Rounded.Add, null)
            Spacer(Modifier.width(8.dp))
            Text("Import Audio Files")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FullAudioPlayerOverlay(
    playbackState: PlaybackUiState,
    settings: AppSettings,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSpeedPitch: (Float, Float) -> Unit,
    onSetSleepMinutes: (Int?) -> Unit,
    onSetSleepEndOfTrack: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onJumpToQueueIndex: (MediaItemEntity) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val item = playbackState.currentItem ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEq by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var fullScreenLyrics by remember { mutableStateOf(false) }
    var lyricsLines by remember(item.id) { mutableStateOf<List<LyricLine>>(emptyList()) }
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }

    val lyricsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = LyricsParser.loadFromUri(context, uri)
                lyricsLines = parsed
                if (parsed.isNotEmpty()) showLyrics = true
            }
        }
    }

    val activeLyricIndex = remember(lyricsLines, playbackState.positionMs) {
        if (lyricsLines.isEmpty()) -1
        else {
            val pos = playbackState.positionMs
            lyricsLines.indexOfLast { it.timestampMs <= pos }.coerceAtLeast(0)
        }
    }
    val lyricsListState = rememberLazyListState()
    LaunchedEffect(activeLyricIndex, showLyrics, fullScreenLyrics) {
        if ((showLyrics || fullScreenLyrics) && activeLyricIndex >= 0) {
            if (settings.isLiteMode) {
                lyricsListState.scrollToItem((activeLyricIndex - 1).coerceAtLeast(0))
            } else {
                lyricsListState.animateScrollToItem((activeLyricIndex - 1).coerceAtLeast(0))
            }
        }
    }

    BackHandler(onBack = {
        if (fullScreenLyrics) fullScreenLyrics = false else onClose()
    })

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val displayPos = if (dragging) dragPos.toLong() else playbackState.positionMs.coerceIn(0L, durationMs)
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_audio_artwork) else null
    val thumbFile = item.thumbnailPath?.let { File(it) }?.takeIf { it.exists() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("audio_player_close")) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize", modifier = Modifier.size(30.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("NOW PLAYING", style = TechMonoStyle, color = MaterialTheme.colorScheme.secondary)
                    val d = playbackState.diagnostics
                    Text(
                        listOfNotNull(
                            d.audioCodec.takeIf { it != "—" },
                            d.audioSampleRate.takeIf { it != "—" },
                            d.audioBitrate.takeIf { it != "—" },
                        ).joinToString(" • ").ifBlank { item.containerExt.uppercase(Locale.US) },
                        style = TechMonoStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onToggleFavorite(item) }) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (item.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (fullScreenLyrics) {
                // Full-screen synced lyrics mode
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 8.dp),
                ) {
                    SyncedLyricsPanel(
                        lines = lyricsLines,
                        activeIndex = activeLyricIndex,
                        listState = lyricsListState,
                        isFullScreen = true,
                        onToggleFullScreen = { fullScreenLyrics = false },
                        onLoadLyrics = { lyricsPicker.launch(arrayOf("*/*")) },
                        onClearLyrics = { lyricsLines = emptyList(); fullScreenLyrics = false; showLyrics = false },
                        onSeekTo = onSeekTo,
                    )
                }
            } else {
                Spacer(Modifier.weight(0.6f))

                // Artwork Card or Inline Synced Lyrics
                if (showLyrics) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        shadowElevation = if (settings.isLiteMode) 0.dp else 12.dp,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .aspectRatio(1f),
                    ) {
                        SyncedLyricsPanel(
                            lines = lyricsLines,
                            activeIndex = activeLyricIndex,
                            listState = lyricsListState,
                            isFullScreen = false,
                            onToggleFullScreen = { fullScreenLyrics = true },
                            onLoadLyrics = { lyricsPicker.launch(arrayOf("*/*")) },
                            onClearLyrics = { lyricsLines = emptyList(); showLyrics = false },
                            onSeekTo = onSeekTo,
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        shadowElevation = if (settings.isLiteMode) 0.dp else 18.dp,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f),
                    ) {
                        val artContext = androidx.compose.ui.platform.LocalContext.current
                        val artImageLoader = remember(artContext) { com.example.VortexApp.getImageLoader(artContext) }
                        AsyncImage(
                            model = thumbFile ?: R.drawable.img_audio_artwork,
                            contentDescription = item.title,
                            imageLoader = artImageLoader,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Live Waveform Bars (static low-CPU bars in Lite mode)
            AnimatedAudioWaveBars(
                isPlaying = playbackState.isPlaying,
                liteMode = settings.isLiteMode,
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(34.dp),
            )

            Spacer(Modifier.height(18.dp))

            Text(
                item.title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                item.artist.ifBlank { item.folderName },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )

            Spacer(Modifier.height(18.dp))

            // Seek Slider
            Slider(
                value = displayPos.toFloat(),
                onValueChange = {
                    dragging = true
                    dragPos = it
                },
                onValueChangeFinished = {
                    dragging = false
                    onSeekTo(dragPos.toLong())
                },
                valueRange = 0f..durationMs.toFloat(),
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatDuration(displayPos), style = TimecodeMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatDuration(durationMs), style = TimecodeMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(14.dp))

            // Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onSkipPrev, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(34.dp))
                }
                FilledIconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(72.dp).testTag("full_audio_play_pause"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(38.dp),
                    )
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode",
                        tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.weight(0.5f))

            // Bottom Tool Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ToolChip(
                    icon = Icons.Rounded.Lyrics,
                    label = if (lyricsLines.isNotEmpty()) "Lyrics" else "LRC",
                    active = showLyrics || fullScreenLyrics || lyricsLines.isNotEmpty(),
                    onClick = {
                        if (fullScreenLyrics) {
                            fullScreenLyrics = false
                        } else {
                            showLyrics = !showLyrics
                        }
                    },
                )
                ToolChip(
                    icon = Icons.Rounded.GraphicEq,
                    label = if (settings.eqEnabled) "EQ On" else "EQ",
                    active = settings.eqEnabled,
                    onClick = { showEq = true },
                )
                ToolChip(
                    icon = Icons.Rounded.Speed,
                    label = String.format(Locale.US, "%.2g×", playbackState.speed),
                    active = playbackState.speed != 1.0f || playbackState.pitch != 1.0f,
                    onClick = { showSpeed = true },
                )
                ToolChip(
                    icon = Icons.Rounded.Bedtime,
                    label = when {
                        playbackState.sleepTimerEndOfTrack -> "End"
                        playbackState.sleepTimerRemainingMs != null -> "${(playbackState.sleepTimerRemainingMs / 60_000L) + 1}m"
                        else -> "Sleep"
                    },
                    active = playbackState.sleepTimerEndOfTrack || playbackState.sleepTimerRemainingMs != null,
                    onClick = { showSleep = true },
                )
                ToolChip(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    label = "Queue",
                    active = false,
                    onClick = { showQueue = true },
                )
            }
        }
    }

    if (showEq) {
        EqualizerBottomSheet(settings = settings, onUpdateSettings = onUpdateSettings, onDismiss = { showEq = false })
    }

    if (showSpeed) {
        ModalBottomSheet(onDismissRequest = { showSpeed = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Speed & Pitch", style = MaterialTheme.typography.headlineSmall)
                Text("Speed: ${String.format(Locale.US, "%.2f×", playbackState.speed)}", style = TechMonoStyle)
                Slider(
                    value = playbackState.speed,
                    onValueChange = { onSetSpeedPitch(it, playbackState.pitch) },
                    valueRange = 0.25f..3.0f,
                )
                Text("Pitch: ${String.format(Locale.US, "%.2f×", playbackState.pitch)}", style = TechMonoStyle)
                Slider(
                    value = playbackState.pitch,
                    onValueChange = { onSetSpeedPitch(playbackState.speed, it) },
                    valueRange = 0.5f..2.0f,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        FilterChip(
                            selected = kotlin.math.abs(playbackState.speed - spd) < 0.02f,
                            onClick = { onSetSpeedPitch(spd, 1.0f) },
                            label = { Text("${spd}×") },
                        )
                    }
                }
            }
        }
    }

    if (showSleep) {
        ModalBottomSheet(onDismissRequest = { showSleep = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Sleep Timer", style = MaterialTheme.typography.headlineSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = playbackState.sleepTimerRemainingMs == null && !playbackState.sleepTimerEndOfTrack,
                        onClick = { onSetSleepMinutes(null); showSleep = false },
                        label = { Text("Off") },
                    )
                    listOf(10, 15, 30, 45, 60, 90).forEach { mins ->
                        FilterChip(
                            selected = false,
                            onClick = { onSetSleepMinutes(mins); showSleep = false },
                            label = { Text("$mins min") },
                        )
                    }
                    FilterChip(
                        selected = playbackState.sleepTimerEndOfTrack,
                        onClick = { onSetSleepEndOfTrack(); showSleep = false },
                        label = { Text("End of Track") },
                    )
                }
            }
        }
    }

    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp)) {
                Text("Up Next (${playbackState.queue.size})", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(8.dp))
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(playbackState.queue) { idx, qItem ->
                        val active = idx == playbackState.queueIndex
                        Surface(
                            onClick = { onJumpToQueueIndex(qItem); showQueue = false },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(qItem.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                IconButton(
                                    onClick = { onMoveQueueItem(idx, idx - 1) },
                                    enabled = idx > 0,
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onMoveQueueItem(idx, idx + 1) },
                                    enabled = idx < playbackState.queue.lastIndex,
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onRemoveFromQueue(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsPanel(
    lines: List<LyricLine>,
    activeIndex: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    isFullScreen: Boolean,
    onToggleFullScreen: () -> Unit,
    onLoadLyrics: () -> Unit,
    onClearLyrics: () -> Unit,
    onSeekTo: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.Lyrics,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (lines.isEmpty()) "Synced Lyrics" else "Synced Lyrics (${lines.size})",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onLoadLyrics,
                modifier = Modifier.testTag("load_lyrics_button"),
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = "Load lyrics file", modifier = Modifier.size(20.dp))
            }
            if (lines.isNotEmpty()) {
                IconButton(
                    onClick = onToggleFullScreen,
                    modifier = Modifier.testTag("toggle_fullscreen_lyrics"),
                ) {
                    Icon(
                        if (isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullScreen) "Exit full screen lyrics" else "Full screen lyrics",
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onClearLyrics) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear lyrics", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (lines.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(40.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "No lyrics loaded yet",
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Load a synced .lrc, .srt, or .vtt file to follow along and tap any line to seek.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onLoadLyrics, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Load .LRC / .SRT / .VTT")
                }
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(lines) { idx, line ->
                    val isActive = idx == activeIndex
                    val isPast = idx < activeIndex
                    Surface(
                        onClick = { onSeekTo(line.timestampMs) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = line.text,
                                style = if (isFullScreen && isActive) {
                                    MaterialTheme.typography.titleLarge
                                } else if (isActive) {
                                    MaterialTheme.typography.titleMedium
                                } else {
                                    MaterialTheme.typography.bodyLarge
                                },
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isActive -> MaterialTheme.colorScheme.primary
                                    isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            if (isActive) {
                                Text(
                                    formatDuration(line.timestampMs),
                                    style = TimecodeMonoStyle,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
