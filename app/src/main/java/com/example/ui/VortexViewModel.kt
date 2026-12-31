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
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class VortexViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VortexApp
    val repository = app.repository
    val settingsStore = app.settingsStore
    val playback = app.playbackController

    private val settingsMutex = Mutex()
    @Volatile
    private var isSettingsLoaded = false
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val vaultSecurity: StateFlow<VaultSecurityState> = settingsStore.vaultSecurityFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, VaultSecurityState())

    private val _videos = MutableStateFlow<List<MediaItemEntity>>(emptyList())
    val videos: StateFlow<List<MediaItemEntity>> = _videos.asStateFlow()

    private val _audioTracks = MutableStateFlow<List<MediaItemEntity>>(emptyList())
    val audioTracks: StateFlow<List<MediaItemEntity>> = _audioTracks.asStateFlow()

    val vaultItems: StateFlow<List<MediaItemEntity>> = repository.vaultItems
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val lastPlayedPublic: StateFlow<MediaItemEntity?> = repository.lastPlayedPublic
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allPlaylistEntries: StateFlow<List<PlaylistEntryEntity>> = repository.allPlaylistEntries
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val linkedFolders: StateFlow<List<LinkedFolderEntity>> = repository.linkedFolders
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val vaultCount: StateFlow<Int> = repository.vaultCount
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val vaultBytes: StateFlow<Long> = repository.vaultBytes
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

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
        // Warm UI instantly from disk cache before Room emits
        viewModelScope.launch(Dispatchers.IO) {
            val cachedVideos = repository.loadCachedVideos()
            if (_videos.value.isEmpty() && cachedVideos.isNotEmpty()) {
                _videos.value = cachedVideos
            }
            val cachedAudio = repository.loadCachedAudio()
            if (_audioTracks.value.isEmpty() && cachedAudio.isNotEmpty()) {
                _audioTracks.value = cachedAudio
            }
        }
        viewModelScope.launch {
            repository.publicVideos.collect { list ->
                _videos.value = list
                if (list.isNotEmpty()) {
                    app.appScope.launch { repository.saveCachedVideos(list) }
                }
            }
        }
        viewModelScope.launch {
            repository.publicAudio.collect { list ->
                _audioTracks.value = list
                if (list.isNotEmpty()) {
                    app.appScope.launch { repository.saveCachedAudio(list) }
                }
            }
        }
        // Collect directly from DataStore so initial default AppSettings() never overwrites saved settings
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { s ->
                val effective = if (!isSettingsLoaded) {
                    isSettingsLoaded = true
                    if (!s.performanceModeAutoApplied) {
                        val next = s.copy(
                            performanceMode = if (ramProfile.recommendedLite) PerformanceMode.LITE else PerformanceMode.NORMAL,
                            performanceModeAutoApplied = true,
                            gridView = if (ramProfile.recommendedLite) false else s.gridView,
                            asyncCodecQueueing = !ramProfile.recommendedLite,
                        )
                        app.appScope.launch {
                            settingsMutex.withLock { settingsStore.saveSettings(next) }
                        }
                        if (ramProfile.recommendedLite) {
                            _toast.emit("Lite Mode enabled (${ramProfile.label} detected)")
                        }
                        next
                    } else {
                        s
                    }
                } else {
                    s
                }
                _settings.value = effective
                playback.applySettings(effective)
                if (!didAutoScan && MediaPermissionsHelper.inspect(app).hasAnyMediaAccess) {
                    didAutoScan = true
                    scanAllDeviceMedia(silent = true, overrideSettings = effective)
                }
            }
        }
        refreshStorageInfo()
    }

    fun scanAllDeviceMedia(silent: Boolean = false, overrideSettings: AppSettings? = null) {
        if (_isScanning.value) return
        val s = overrideSettings ?: settings.value
        viewModelScope.launch {
            val showIndicator = !silent || (_videos.value.isEmpty() && _audioTracks.value.isEmpty())
            if (showIndicator) _isScanning.value = true
            val summary = runCatching {
                app.mediaScanner.scanAll(
                    showHidden = s.showHiddenFilesAndFolders,
                    recognizeNoMedia = s.recognizeNoMedia,
                )
            }.getOrDefault(ScanSummary())
            _lastScanSummary.value = summary
            if (showIndicator) _isScanning.value = false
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
        val next = transform(_settings.value)
        _settings.value = next
        playback.applySettings(next)
        app.appScope.launch {
            settingsMutex.withLock {
                settingsStore.saveSettings(next)
            }
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsStore.resetSettingsPreservingPin()
            }
            _toast.emit("Settings reset to defaults")
        }
    }

    fun saveStateOnExit() {
        playback.saveCurrentPositionNow()
        if (isSettingsLoaded) {
            val snapshot = _settings.value
            runBlocking(Dispatchers.IO) {
                withTimeoutOrNull(450L) {
                    settingsMutex.withLock {
                        settingsStore.saveSettings(snapshot)
                    }
                }
            }
        }
        if (_settings.value.vaultAutoLockOnExit) {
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
        if (item.mediaKind == MediaKind.AUDIO) {
            val audioQueue = queue.filter { it.mediaKind == MediaKind.AUDIO }.ifEmpty { listOf(item) }
            openAudio(item, audioQueue)
            return
        }
        if (!item.isPrivateVault) {
            updateSettings { it.copy(lastVideoId = item.id) }
        }
        val videoQueue = queue.filter { it.mediaKind != MediaKind.AUDIO }.ifEmpty { listOf(item) }
        playback.playMedia(item, queue = videoQueue, asAudioOnly = false, startFromBeginning = startFromBeginning)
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
            playback.stopAndClear()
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

    // Private Space / Vault (in-place rename only — files stay in their original folder)
    fun importToVault(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            var successCount = 0
            var needsAllFiles = false
            var lastError: String? = null
            uris.forEach { uri ->
                when (val result = repository.importIntoPrivateVault(uri)) {
                    is com.example.data.VaultOperationResult.Success -> successCount++
                    com.example.data.VaultOperationResult.NeedsAllFilesAccess -> needsAllFiles = true
                    is com.example.data.VaultOperationResult.Failed -> lastError = result.reason
                }
            }
            _isImporting.value = false
            when {
                successCount > 0 && needsAllFiles -> _toast.emit(
                    "Hidden $successCount item${if (successCount == 1) "" else "s"}; grant All Files Access for remaining files",
                )
                successCount > 0 -> _toast.emit(
                    "Hidden $successCount item${if (successCount == 1) "" else "s"} in place",
                )
                needsAllFiles -> _toast.emit(
                    "Grant All Files Access to rename files in place",
                )
                else -> _toast.emit(lastError ?: "Could not rename file in place")
            }
        }
    }

    fun moveToVault(item: MediaItemEntity) {
        viewModelScope.launch {
            _isImporting.value = true
            val result = repository.moveExistingToPrivateVault(item)
            _isImporting.value = false
            when (result) {
                is com.example.data.VaultOperationResult.Success -> _toast.emit("Hidden in Private Space")
                com.example.data.VaultOperationResult.NeedsAllFilesAccess -> _toast.emit(
                    "Grant All Files Access to rename files in place",
                )
                is com.example.data.VaultOperationResult.Failed -> _toast.emit(result.reason)
            }
        }
    }

    fun restoreFromVault(item: MediaItemEntity) {
        viewModelScope.launch {
            when (val result = repository.restoreVaultItemToPublic(item)) {
                is com.example.data.VaultOperationResult.Success -> _toast.emit("Restored original filename")
                com.example.data.VaultOperationResult.NeedsAllFilesAccess -> _toast.emit(
                    "Grant All Files Access to restore filename",
                )
                is com.example.data.VaultOperationResult.Failed -> _toast.emit(result.reason)
            }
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
