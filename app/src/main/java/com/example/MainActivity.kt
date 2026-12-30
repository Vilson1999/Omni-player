package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ThemeMode
import com.example.ui.VortexViewModel
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.FullAudioPlayerOverlay
import com.example.ui.screens.SettingsFolder
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.VortexPlayTheme
import kotlinx.coroutines.flow.emptyFlow

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val videosDest = NavDestination("videos", "Videos", Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_videos")
private val audioDest = NavDestination("audio", "Audio", Icons.Rounded.MusicNote, Icons.Outlined.MusicNote, "nav_audio")
private val vaultDest = NavDestination("vault", "Private", Icons.Rounded.Lock, Icons.Outlined.Lock, "nav_vault")
private val settingsDest = NavDestination("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")

class MainActivity : ComponentActivity() {
    private val viewModel: VortexViewModel by viewModels()
    private var isInPip by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val rootView = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, rootView)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }

            VortexPlayTheme(
                darkTheme = darkTheme,
                amoledBlack = settings.amoledBlack,
                colorPalette = settings.colorPalette,
                dynamicColor = settings.dynamicColor,
            ) {
                VortexPlayRoot(
                    viewModel = viewModel,
                    isInPipMode = isInPip,
                    onEnterPip = { enterPipSafely() },
                    onToggleSecureWindow = { secure ->
                        if (secure) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.handleExternalViewUri(uri, intent.type)
            }
        }
    }

    private fun enterPipSafely() {
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
    }

    override fun onStart() {
        super.onStart()
        viewModel.playback.setUiVisible(true)
    }

    override fun onStop() {
        super.onStop()
        viewModel.playback.setUiVisible(false)
        viewModel.saveStateOnExit()
    }
}

@Composable
private fun VortexPlayRoot(
    viewModel: VortexViewModel,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onToggleSecureWindow: (Boolean) -> Unit,
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "videos"

    val settings by viewModel.settings.collectAsState()
    val videos by viewModel.videos.collectAsState()
    val audioTracks by viewModel.audioTracks.collectAsState()
    val vaultItems by viewModel.vaultItems.collectAsState()
    val lastPlayed by viewModel.lastPlayedPublic.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val playlistEntries by viewModel.allPlaylistEntries.collectAsState()
    val linkedFolders by viewModel.linkedFolders.collectAsState()
    val vaultSecurity by viewModel.vaultSecurity.collectAsState()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsState()
    val vaultCount by viewModel.vaultCount.collectAsState()
    val vaultBytes by viewModel.vaultBytes.collectAsState()
    val cacheBytes by viewModel.cacheBytes.collectAsState()
    val codecs by viewModel.codecDiagnostics.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val isVideoOpen by viewModel.isVideoPlayerOpen.collectAsState()
    val isAudioOpen by viewModel.isAudioSheetOpen.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isImporting by viewModel.isImporting.collectAsState()

    var activeSettingsFolder by remember { mutableStateOf<SettingsFolder?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toast.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Apply FLAG_SECURE automatically inside Private Space vault
    LaunchedEffect(currentRoute, settings.vaultFlagSecure, isVideoOpen, playbackState.currentItem?.isPrivateVault) {
        val inPrivateContext = (currentRoute == "vault") ||
            (isVideoOpen && playbackState.currentItem?.isPrivateVault == true)
        onToggleSecureWindow(inPrivateContext && settings.vaultFlagSecure)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isVideoOpen && !isAudioOpen) {
                    Column {
                        AnimatedVisibility(
                            visible = playbackState.currentItem != null && !playbackState.currentItem!!.isPrivateVault,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                        ) {
                            MiniAudioPlayerBar(
                                playbackState = playbackState,
                                onOpenFullPlayer = {
                                    if (playbackState.isAudioMode) {
                                        viewModel.setAudioSheetOpen(true)
                                    } else {
                                        playbackState.currentItem?.let { viewModel.openVideo(it) }
                                    }
                                },
                                onTogglePlay = { viewModel.playback.togglePlayPause() },
                                onSkipNext = { viewModel.playback.skipNext() },
                                liteMode = settings.isLiteMode,
                            )
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 0.dp,
                        ) {
                            val navItems = if (settings.musicTabFirst) {
                                listOf(audioDest, videosDest, vaultDest, settingsDest)
                            } else {
                                listOf(videosDest, audioDest, vaultDest, settingsDest)
                            }
                            navItems.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (dest.route == "settings" && currentRoute == "settings") {
                                            activeSettingsFolder = null
                                        }
                                        viewModel.updateSettings { it.copy(lastTabRoute = dest.route) }
                                        navController.navigate(dest.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = if (dest.route == "vault") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        selectedTextColor = if (dest.route == "vault") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        indicatorColor = if (dest.route == "vault") {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        },
                                    ),
                                    modifier = Modifier.testTag(dest.tag),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "videos",
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            ) {
                composable("videos") {
                    VideosScreen(
                        videos = videos,
                        linkedFolders = linkedFolders,
                        lastPlayed = lastPlayed,
                        settings = settings,
                        searchQuery = searchQuery,
                        isImporting = isImporting,
                        onSearchChange = viewModel::updateSearchQuery,
                        onImportVideos = viewModel::importVideos,
                        onLinkFolder = viewModel::linkFolder,
                        onRescanFolders = viewModel::rescanFolders,
                        onRemoveFolder = viewModel::removeLinkedFolder,
                        onPlayStream = viewModel::importStreamAndPlay,
                        onOpenVideo = { item, queue -> viewModel.openVideo(item, queue) },
                        onPlayAsAudio = { item -> viewModel.openAudio(item, videos) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onMoveToVault = viewModel::moveToVault,
                        onRename = viewModel::renameMedia,
                        onDelete = viewModel::deleteMedia,
                        onUpdateSettings = viewModel::updateSettings,
                        onTogglePerformanceMode = viewModel::togglePerformanceMode,
                        onOpenCodecSettings = {
                            activeSettingsFolder = SettingsFolder.VIDEO_DECODER
                            navController.navigate("settings") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        sortMedia = viewModel::sortMedia,
                    )
                }

                composable("audio") {
                    AudioLibraryScreen(
                        tracks = audioTracks,
                        playlists = playlists,
                        playlistEntries = playlistEntries,
                        playbackState = playbackState,
                        settings = settings,
                        onImportAudio = viewModel::importAudioFiles,
                        onPlayTrack = { track, queue -> viewModel.openAudio(track, queue) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onDeleteTrack = viewModel::deleteMedia,
                        onCreatePlaylist = viewModel::createPlaylist,
                        onDeletePlaylist = viewModel::deletePlaylist,
                        onAddToPlaylist = viewModel::addToPlaylist,
                        onUpdateSettings = viewModel::updateSettings,
                    )
                }

                composable("vault") {
                    VaultScreen(
                        vaultItems = vaultItems,
                        vaultBytes = vaultBytes,
                        securityState = vaultSecurity,
                        isUnlocked = vaultUnlocked,
                        isImporting = isImporting,
                        onSetupPin = { pin, hint -> viewModel.configureVaultPin(pin, hint) },
                        onAttemptUnlock = viewModel::unlockVault,
                        onLockNow = viewModel::lockVault,
                        onImportToVault = viewModel::importToVault,
                        onOpenVaultMedia = { item, queue -> viewModel.openVideo(item, queue) },
                        onRestoreToPublic = viewModel::restoreFromVault,
                        onExportItem = viewModel::exportVaultItem,
                        onDeletePermanently = viewModel::deleteMedia,
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        settings = settings,
                        ramProfile = viewModel.ramProfile,
                        vaultSecurity = vaultSecurity,
                        vaultCount = vaultCount,
                        vaultBytes = vaultBytes,
                        cacheBytes = cacheBytes,
                        codecDiagnostics = codecs,
                        activeFolder = activeSettingsFolder,
                        onSelectFolder = { activeSettingsFolder = it },
                        onSetPerformanceMode = viewModel::setPerformanceMode,
                        onUpdateSettings = viewModel::updateSettings,
                        onLoadCodecs = viewModel::loadCodecDiagnostics,
                        onClearCache = viewModel::clearThumbnailCache,
                        onClearHistory = viewModel::clearPublicHistory,
                        onRemoveVaultPin = viewModel::removeVaultPin,
                        onResetSettings = viewModel::resetSettings,
                    )
                }
            }
        }

        // Full-Screen Audio Player Overlay
        AnimatedVisibility(
            visible = isAudioOpen && playbackState.currentItem != null && !isVideoOpen,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            FullAudioPlayerOverlay(
                playbackState = playbackState,
                settings = settings,
                onClose = { viewModel.setAudioSheetOpen(false) },
                onTogglePlay = { viewModel.playback.togglePlayPause() },
                onSeekTo = { viewModel.playback.seekTo(it) },
                onSkipNext = { viewModel.playback.skipNext() },
                onSkipPrev = { viewModel.playback.skipPrevious() },
                onToggleShuffle = { viewModel.playback.toggleShuffle() },
                onCycleRepeat = { viewModel.playback.cycleRepeatMode() },
                onSetSpeedPitch = { s, p -> viewModel.playback.setSpeedAndPitch(s, p) },
                onSetSleepMinutes = { viewModel.playback.setSleepTimerMinutes(it) },
                onSetSleepEndOfTrack = { viewModel.playback.setSleepEndOfTrack() },
                onToggleFavorite = viewModel::toggleFavorite,
                onRemoveFromQueue = { viewModel.playback.updateQueueRemove(it) },
                onMoveQueueItem = { from, to -> viewModel.playback.updateQueueMove(from, to) },
                onJumpToQueueIndex = { item -> viewModel.openAudio(item, playbackState.queue) },
                onUpdateSettings = viewModel::updateSettings,
            )
        }

        // Full-Screen Cinema Video Player Overlay
        AnimatedVisibility(
            visible = isVideoOpen && playbackState.currentItem != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val activeId = playbackState.currentItem?.id
            val bookmarksFlow = remember(activeId) {
                if (activeId != null) viewModel.observeBookmarks(activeId) else emptyFlow()
            }
            VideoPlayerScreen(
                player = viewModel.playback.player,
                playbackState = playbackState,
                settings = settings,
                isInPipMode = isInPipMode,
                bookmarksFlow = bookmarksFlow,
                onClose = { keepAudio -> viewModel.closeVideoPlayer(keepAudio) },
                onEnterPip = onEnterPip,
                onTogglePlay = { viewModel.playback.togglePlayPause() },
                onSeekTo = { viewModel.playback.seekTo(it) },
                onSeekBy = { viewModel.playback.seekBy(it) },
                onStepFrame = { fwd -> viewModel.playback.stepFrame(fwd) },
                onSetTemporaryBoost = { active, spd -> viewModel.playback.setTemporaryBoostSpeed(active, spd) },
                onSkipNext = { viewModel.playback.skipNext() },
                onSkipPrev = { viewModel.playback.skipPrevious() },
                onCycleRepeat = { viewModel.playback.cycleRepeatMode() },
                onToggleMute = { viewModel.playback.toggleMute() },
                onSetVolumeBoostPercent = { pct -> viewModel.playback.setVolumeBoostPercent(pct) },
                onJumpToQueueItem = { item -> viewModel.openVideo(item, playbackState.queue) },
                onMoveQueueItem = { from, to -> viewModel.playback.updateQueueMove(from, to) },
                onSetSpeedPitch = { s, p -> viewModel.playback.setSpeedAndPitch(s, p) },
                onSetAbLoop = { viewModel.playback.setAbLoopPoint() },
                onClearAbLoop = { viewModel.playback.clearAbLoop() },
                onSetSleepMinutes = { mins -> viewModel.playback.setSleepTimerMinutes(mins) },
                onSelectAudioTrack = viewModel::selectAudioTrack,
                onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
                onAttachExternalSubtitle = viewModel::attachSubtitle,
                onUpdateSubtitleDelay = { ms -> viewModel.playback.updateSubtitleDelay(ms) },
                onUpdateAudioDelay = { ms -> viewModel.playback.updateAudioDelay(ms) },
                onAddBookmark = { pos, label ->
                    activeId?.let { viewModel.addBookmark(it, pos, label) }
                },
                onDeleteBookmark = viewModel::deleteBookmark,
                onUpdateSettings = viewModel::updateSettings,
            )
        }
    }
}
