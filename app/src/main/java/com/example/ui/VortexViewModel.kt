package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VortexApp
import com.example.data.AppSettings
import com.example.data.BookmarkEntity
import com.example.data.CodecDiagnostic
import com.example.data.CodecInspector
import com.example.data.LinkedFolderEntity
import com.example.data.MediaItemEntity
import com.example.data.MediaKind
import com.example.data.MediaPermissionsHelper
import com.example.data.PerformanceMode
import com.example.data.PlaylistEntity
import com.example.data.PlaylistEntryEntity
import com.example.data.RamDetector
import com.example.data.DeviceRamProfile
import com.example.data.ScanSummary
import com.example.data.SortOrder
import com.example.data.TrackInfo
import com.example.data.VaultSecurityState
import com.example.playback.PlaybackUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VortexViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VortexApp
    val repository = app.repository
    val settingsStore = app.settingsStore
    val playback = app.playbackController

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val vaultSecurity: StateFlow<VaultSecurityState> = settingsStore.vaultSecurityFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, VaultSecurityState())

    val videos: StateFlow<List<MediaItemEntity>> = repository.publicVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val audioTracks: StateFlow<List<MediaItemEntity>> = repository.publicAudio
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val vaultItems: StateFlow<List<MediaItemEntity>> = repository.vaultItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lastPlayedPublic: StateFlow<MediaItemEntity?> = repository.lastPlayedPublic
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allPlaylistEntries: StateFlow<List<PlaylistEntryEntity>> = repository.allPlaylistEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val linkedFolders: StateFlow<List<LinkedFolderEntity>> = repository.linkedFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val vaultCount: StateFlow<Int> = repository.vaultCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val vaultBytes: StateFlow<Long> = repository.vaultBytes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val playbackState: StateFlow<PlaybackUiState> = playback.state

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _isVideoPlayerOpen = MutableStateFlow(false)
    val isVideoPlayerOpen: StateFlow<Boolean> = _isVideoPlayerOpen.asStateFlow()

    private val _isAudioSheetOpen = MutableStateFlow(false)
    val isAudioSheetOpen: StateFlow<Boolean> = _isAudioSheetOpen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _lastScanSummary = MutableStateFlow<ScanSummary?>(null)
    val lastScanSummary: StateFlow<ScanSummary?> = _lastScanSummary.asStateFlow()

    private var didAutoScan = false

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    private val _codecDiagnostics = MutableStateFlow<List<CodecDiagnostic>>(emptyList())
    val codecDiagnostics: StateFlow<List<CodecDiagnostic>> = _codecDiagnostics.asStateFlow()

    val ramProfile: DeviceRamProfile = RamDetector.inspect(application)

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toast = _toast.asSharedFlow()

    init {
        viewModelScope.launch {
            settings.collect { s ->
                playback.applySettings(s)
                if (!s.performanceModeAutoApplied && ramProfile.recommendedLite) {
                    settingsStore.saveSettings(
                        s.copy(
                            performanceMode = PerformanceMode.LITE,
                            performanceModeAutoApplied = true,
                            gridView = false,
                        )
                    )
                    _toast.emit("Lite Mode enabled (${ramProfile.label} detected)")
                } else if (!s.performanceModeAutoApplied) {
                    settingsStore.saveSettings(s.copy(performanceModeAutoApplied = true))
                }
                if (!didAutoScan && s.autoScanOnLaunch && MediaPermissionsHelper.inspect(app).hasAnyMediaAccess) {
                    didAutoScan = true
                    scanAllDeviceMedia(silent = true)
                }
            }
        }
        refreshStorageInfo()
    }

    fun scanAllDeviceMedia(silent: Boolean = false, overrideSettings: AppSettings? = null) {
        if (_isScanning.value) return
        val s = overrideSettings ?: settings.value
        viewModelScope.launch {
            _isScanning.value = true
            val summary = runCatching {
                app.mediaScanner.scanAll(
                    showHidden = s.showHiddenFilesAndFolders,
                    recognizeNoMedia = s.recognizeNoMedia,
                )
            }.getOrDefault(ScanSummary())
            _lastScanSummary.value = summary
            _isScanning.value = false
            if (!silent) {
                val msg = if (summary.totalFound == 0) {
                    if (MediaPermissionsHelper.inspect(app).hasAnyMediaAccess) {
                        "No local media found on storage"
                    } else {
                        "Grant media permissions to scan folders"
                    }
                } else {
                    "Found ${summary.videosFound} videos & ${summary.audioFound} songs in ${summary.foldersCount} folders"
                }
                _toast.emit(msg)
            }
        }
    }

    fun togglePerformanceMode() {
        val next = if (settings.value.isLiteMode) PerformanceMode.NORMAL else PerformanceMode.LITE
        setPerformanceMode(next)
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        updateSettings {
            it.copy(
                performanceMode = mode,
                performanceModeAutoApplied = true,
                gridView = if (mode == PerformanceMode.LITE) false else true,
                asyncCodecQueueing = mode == PerformanceMode.NORMAL,
            )
        }
        viewModelScope.launch {
            val label = if (mode == PerformanceMode.LITE) {
                "Lite Mode active (Low-RAM 2–3GB profile)"
            } else {
                "Normal Mode active (Full 3GB+ profile)"
            }
            _toast.emit(label)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(settings.value)
        viewModelScope.launch {
            settingsStore.saveSettings(next)
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsStore.resetSettingsPreservingPin()
            _toast.emit("Settings reset to defaults")
        }
    }

    fun saveStateOnExit() {
        playback.saveCurrentPositionNow()
        viewModelScope.launch {
            settingsStore.saveSettings(settings.value)
        }
        if (settings.value.vaultAutoLockOnExit) {
            _vaultUnlocked.value = false
        }
    }

    fun refreshStorageInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            _cacheBytes.value = repository.getThumbnailCacheBytes()
        }
    }

    fun loadCodecDiagnostics() {
        viewModelScope.launch(Dispatchers.IO) {
            _codecDiagnostics.value = CodecInspector.scanDeviceDecoders()
        }
    }

    fun clearThumbnailCache() {
        viewModelScope.launch {
            repository.clearThumbnailCache()
            refreshStorageInfo()
            _toast.emit("Thumbnail cache cleared")
        }
    }

    fun clearPublicHistory() {
        viewModelScope.launch {
            repository.clearPublicHistory()
            _toast.emit("Playback history cleared")
        }
    }

    fun importVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            var count = 0
            uris.forEach { uri ->
                if (repository.importMediaUri(uri, forcedKind = MediaKind.VIDEO) != null) count++
            }
            _isImporting.value = false
            refreshStorageInfo()
            _toast.emit(if (count == 1) "Added 1 video" else "Added $count videos")
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            var count = 0
            uris.forEach { uri ->
                if (repository.importMediaUri(uri, forcedKind = MediaKind.AUDIO) != null) count++
            }
            _isImporting.value = false
            refreshStorageInfo()
            _toast.emit(if (count == 1) "Added 1 audio track" else "Added $count audio tracks")
        }
    }

    fun handleExternalViewUri(uri: Uri, mimeType: String?) {
        viewModelScope.launch {
            if (!com.example.playback.isLocalMediaUri(uri.toString())) {
                _toast.emit("Offline mode: only local files are supported")
                return@launch
            }
            val forced = if (mimeType?.startsWith("audio/") == true) MediaKind.AUDIO else null
            val item = repository.importMediaUri(uri, forcedKind = forced, folderName = "External")
            if (item != null) {
                if (item.mediaKind == MediaKind.AUDIO) {
                    openAudio(item, listOf(item))
                } else {
                    openVideo(item, listOf(item))
                }
            }
        }
    }

    fun linkFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isImporting.value = true
            val count = repository.linkAndScanFolder(treeUri)
            _isImporting.value = false
            refreshStorageInfo()
            _toast.emit("Linked folder ($count media files found)")
        }
    }

    fun rescanFolders() {
        viewModelScope.launch {
            _isImporting.value = true
            val count = repository.rescanLinkedFolders()
            _isImporting.value = false
            _toast.emit("Rescanned folders ($count files)")
        }
    }

    fun cleanupMissingFiles() {
        viewModelScope.launch {
            _isImporting.value = true
            val removed = repository.cleanupMissingFiles()
            _isImporting.value = false
            refreshStorageInfo()
            _toast.emit(
                if (removed == 0) "All library files are intact"
                else "Removed $removed missing file${if (removed == 1) "" else "s"}"
            )
        }
    }

    fun removeLinkedFolder(treeUri: String) {
        viewModelScope.launch {
            repository.removeLinkedFolder(treeUri)
            _toast.emit("Folder unlinked")
        }
    }

    fun openVideo(
        item: MediaItemEntity,
        queue: List<MediaItemEntity> = if (item.isPrivateVault) vaultItems.value else videos.value,
        startFromBeginning: Boolean = false,
    ) {
        if (!item.isPrivateVault) {
            updateSettings { it.copy(lastVideoId = item.id) }
        }
        playback.playMedia(item, queue = queue, asAudioOnly = false, startFromBeginning = startFromBeginning)
        _isVideoPlayerOpen.value = true
        _isAudioSheetOpen.value = false
    }

    fun openAudio(item: MediaItemEntity, queue: List<MediaItemEntity> = audioTracks.value) {
        if (!item.isPrivateVault) {
            updateSettings { it.copy(lastAudioId = item.id) }
        }
        playback.playMedia(item, queue = queue, asAudioOnly = true)
        _isAudioSheetOpen.value = true
        _isVideoPlayerOpen.value = false
    }

    fun closeVideoPlayer(keepAudioPlaying: Boolean = false) {
        playback.saveCurrentPositionNow()
        if (keepAudioPlaying) {
            playback.switchToAudioMode()
        } else {
            playback.player.pause()
        }
        _isVideoPlayerOpen.value = false
    }

    fun setAudioSheetOpen(open: Boolean) {
        _isAudioSheetOpen.value = open
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.setFavorite(item.id, !item.isFavorite)
        }
    }

    fun renameMedia(item: MediaItemEntity, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.renameMedia(item.id, newTitle)
            _toast.emit("Renamed")
        }
    }

    fun deleteMedia(item: MediaItemEntity) {
        viewModelScope.launch {
            if (playbackState.value.currentItem?.id == item.id) {
                playback.stopAndClear()
            }
            repository.deleteMedia(item)
            refreshStorageInfo()
            _toast.emit(if (item.isPrivateVault) "Deleted permanently from Vault" else "Removed from library")
        }
    }

    // Private Space / Vault
    fun importToVault(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            var count = 0
            uris.forEach { uri ->
                if (repository.importIntoPrivateVault(uri) != null) count++
            }
            _isImporting.value = false
            _toast.emit("Secured $count item${if (count == 1) "" else "s"} in Private Space")
        }
    }

    fun moveToVault(item: MediaItemEntity) {
        viewModelScope.launch {
            _isImporting.value = true
            val moved = repository.moveExistingToPrivateVault(item)
            _isImporting.value = false
            if (moved != null) {
                _toast.emit("Moved to Private Space")
            } else {
                _toast.emit("Could not copy file into Vault")
            }
        }
    }

    fun restoreFromVault(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.restoreVaultItemToPublic(item)
            _toast.emit("Restored to public library")
        }
    }

    fun exportVaultItem(item: MediaItemEntity, targetUri: Uri) {
        viewModelScope.launch {
            val ok = repository.exportVaultItemToUri(item, targetUri)
            _toast.emit(if (ok) "Exported copy successfully" else "Export failed")
        }
    }

    fun configureVaultPin(pin: String, hint: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            settingsStore.setVaultPin(pin, hint)
            _vaultUnlocked.value = true
            _toast.emit("4-digit Vault PIN saved")
            onDone()
        }
    }

    fun unlockVault(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = settingsStore.verifyVaultPin(pin)
            if (ok) _vaultUnlocked.value = true
            onResult(ok)
        }
    }

    fun unlockVaultBiometric() {
        _vaultUnlocked.value = true
    }

    fun lockVault() {
        _vaultUnlocked.value = false
    }

    fun removeVaultPin() {
        viewModelScope.launch {
            settingsStore.removeVaultPin()
            _vaultUnlocked.value = false
            _toast.emit("Vault PIN removed")
        }
    }

    // Playlists & Bookmarks
    fun createPlaylist(name: String) {
        viewModelScope.launch {
            repository.createPlaylist(name)
            _toast.emit("Playlist created")
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch {
            repository.deletePlaylist(id)
            _toast.emit("Playlist deleted")
        }
    }

    fun addToPlaylist(playlistId: String, mediaId: String) {
        viewModelScope.launch {
            repository.addToPlaylist(playlistId, mediaId)
            _toast.emit("Added to playlist")
        }
    }

    fun removeFromPlaylist(playlistId: String, mediaId: String) {
        viewModelScope.launch {
            repository.removeFromPlaylist(playlistId, mediaId)
        }
    }

    fun observeBookmarks(mediaId: String): Flow<List<BookmarkEntity>> = repository.observeBookmarks(mediaId)

    fun addBookmark(mediaId: String, positionMs: Long, label: String) {
        viewModelScope.launch {
            repository.addBookmark(mediaId, positionMs, label)
            _toast.emit("Bookmark saved")
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun sortMedia(list: List<MediaItemEntity>, order: SortOrder): List<MediaItemEntity> {
        return when (order) {
            SortOrder.RECENT -> list.sortedByDescending { it.addedAt }
            SortOrder.NAME_ASC -> list.sortedBy { it.title.lowercase() }
            SortOrder.DURATION_DESC -> list.sortedByDescending { it.durationMs }
            SortOrder.SIZE_DESC -> list.sortedByDescending { it.sizeBytes }
            SortOrder.LAST_PLAYED -> list.sortedByDescending { it.lastPlayedAt }
        }
    }

    fun attachSubtitle(uri: Uri) {
        playback.attachExternalSubtitle(uri)
        viewModelScope.launch { _toast.emit("Subtitle loaded") }
    }

    fun selectAudioTrack(track: TrackInfo) = playback.selectAudioTrack(track)
    fun selectSubtitleTrack(track: TrackInfo?) = playback.selectSubtitleTrack(track)
}
