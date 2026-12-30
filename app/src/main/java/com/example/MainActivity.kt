package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.BottomBarConfig
import com.example.data.GlobalMotionStyle
import com.example.data.MediaPermissionsHelper
import com.example.data.ThemeMode
import com.example.playback.MediaNotificationHelper
import com.example.playback.MediaNotificationStatus
import com.example.ui.VortexViewModel
import com.example.ui.components.FrostedGlassBackdrop
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.components.vortexGlassColor
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.MusicPlayerScreen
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

class MainActivity : FragmentActivity() {
    private val viewModel: VortexViewModel by viewModels()
    private var isInPip by mutableStateOf(false)

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF && viewModel.settings.value.vaultAutoLockOnExit) {
                viewModel.lockVault()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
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
                material3Expressive = settings.material3Expressive,
                uiBlurEnabled = settings.uiBlurEnabled && !settings.isLiteMode,
                cornerRadiusPreset = settings.cornerRadiusPreset,
                fontScalePreset = settings.fontScalePreset,
                highContrastBorders = settings.highContrastBorders,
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
        if (intent?.getBooleanExtra(MediaNotificationHelper.EXTRA_OPEN_MUSIC_PLAYER, false) == true) {
            if (viewModel.playbackState.value.currentItem != null) {
                viewModel.setAudioSheetOpen(true)
            }
            return
        }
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

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        super.onDestroy()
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
    val isScanning by viewModel.isScanning.collectAsState()

    var activeSettingsFolder by remember { mutableStateOf<SettingsFolder?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notifStatus by remember { mutableStateOf(MediaNotificationHelper.getStatus(context)) }
    var showNotifPermissionDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context, settings.rescanOnResume) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifStatus = MediaNotificationHelper.getStatus(context)
                if (settings.rescanOnResume && MediaPermissionsHelper.inspect(context).hasAnyMediaAccess) {
                    viewModel.scanAllDeviceMedia(silent = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        notifStatus = MediaNotificationHelper.getStatus(context)
    }

    LaunchedEffect(playbackState.currentItem?.id, notifStatus, settings.notificationPromptShown) {
        if (playbackState.currentItem != null &&
            notifStatus == MediaNotificationStatus.NEEDS_PERMISSION &&
            !settings.notificationPromptShown &&
            !isInPipMode
        ) {
            showNotifPermissionDialog = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toast.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(isAudioOpen, isVideoOpen, playbackState.currentItem?.id) {
        val activeRoute = navController.currentDestination?.route
        if (isAudioOpen && !isVideoOpen && playbackState.currentItem != null && activeRoute != "music_player") {
            navController.navigate("music_player") {
                launchSingleTop = true
            }
        } else if (!isAudioOpen && activeRoute == "music_player") {
            navController.popBackStack("music_player", inclusive = true)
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
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isVideoOpen && currentRoute != "music_player") {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        val reducedMotion = settings.isLiteMode || settings.globalMotionStyle == GlobalMotionStyle.REDUCED
                        AnimatedVisibility(
                            visible = settings.showMiniPlayerOnHome &&
                                playbackState.isAudioMode &&
                                playbackState.currentItem?.isPrivateVault == false,
                            enter = if (reducedMotion) fadeIn() else slideInVertically { it } + fadeIn(),
                            exit = if (reducedMotion) fadeOut() else slideOutVertically { it } + fadeOut(),
                        ) {
                            MiniAudioPlayerBar(
                                playbackState = playbackState,
                                onOpenFullPlayer = { viewModel.setAudioSheetOpen(true) },
                                onTogglePlay = { viewModel.playback.togglePlayPause() },
                                onSkipNext = { viewModel.playback.skipNext() },
                                onSkipPrev = { viewModel.playback.skipPrevious() },
                                onClose = { viewModel.playback.stopAndClear() },
                                liteMode = settings.isLiteMode,
                            )
                        }
                        val allDests = remember {
                            mapOf(
                                BottomBarConfig.TAB_VIDEOS to videosDest,
                                BottomBarConfig.TAB_AUDIO to audioDest,
                                BottomBarConfig.TAB_VAULT to vaultDest,
                                BottomBarConfig.TAB_SETTINGS to settingsDest,
                            )
                        }
                        val navItems = remember(settings.bottomBarTabs) {
                            BottomBarConfig.sanitize(settings.bottomBarTabs).mapNotNull { allDests[it] }
                        }
                        val expressive = settings.material3Expressive
                        val blurEnabled = settings.uiBlurEnabled && !settings.isLiteMode
                        val barShape = RoundedCornerShape(if (expressive) 26.dp else 0.dp)
                        val barOuterMod = if (expressive) {
                            Modifier
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clip(barShape)
                        } else {
                            Modifier.fillMaxWidth()
                        }
                        Surface(
                            modifier = barOuterMod,
                            shape = barShape,
                            color = if (blurEnabled) Color.Transparent else vortexGlassColor(
                                MaterialTheme.colorScheme.surfaceContainerLow,
                                blurEnabled = false,
                                expressive = expressive,
                            ),
                            border = if (expressive || blurEnabled) {
                                BorderStroke(
                                    0.8.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (expressive) 0.30f else 0.16f),
                                )
                            } else null,
                            tonalElevation = if (expressive && !blurEnabled) 4.dp else 0.dp,
                        ) {
                            FrostedGlassBackdrop(
                                enabled = blurEnabled,
                                tintPrimary = MaterialTheme.colorScheme.primary,
                                tintSecondary = MaterialTheme.colorScheme.secondary,
                                surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                blurRadius = settings.uiBlurStrengthDp.coerceIn(6, 36).dp,
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (!expressive && !blurEnabled) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        navItems.forEach { dest ->
                                            val selected = currentRoute == dest.route
                                            val allowIconAnim = settings.animateBottomNavIcons &&
                                                !settings.isLiteMode &&
                                                settings.globalMotionStyle != GlobalMotionStyle.REDUCED
                                            val iconScale by animateFloatAsState(
                                                targetValue = if (allowIconAnim && selected && (expressive || settings.globalMotionStyle == GlobalMotionStyle.EXPRESSIVE)) 1.14f else 1.0f,
                                                animationSpec = spring(
                                                    dampingRatio = if (settings.globalMotionStyle == GlobalMotionStyle.SNAPPY) Spring.DampingRatioNoBouncy else Spring.DampingRatioMediumBouncy,
                                                    stiffness = if (settings.globalMotionStyle == GlobalMotionStyle.SNAPPY) Spring.StiffnessHigh else Spring.StiffnessMedium,
                                                ),
                                                label = "nav_icon_scale",
                                            )
                                            val selectedColor = if (dest.route == "vault") {
                                                MaterialTheme.colorScheme.tertiary
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                            val indicatorColor = if (dest.route == "vault") {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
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
                                                    }
                                                    .testTag(dest.tag),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(52.dp)
                                                        .height(32.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(if (selected) indicatorColor else Color.Transparent),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = dest.label,
                                                        tint = if (selected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp).scale(iconScale),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            val allowedStartTabs = remember(settings.bottomBarTabs) {
                BottomBarConfig.sanitize(settings.bottomBarTabs)
            }
            val startDestination = remember {
                settings.startTabRoute.takeIf { it in allowedStartTabs }
                    ?: allowedStartTabs.firstOrNull()
                    ?: "videos"
            }
            NavHost(
                navController = navController,
                startDestination = startDestination,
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
                        isScanning = isScanning,
                        onSearchChange = viewModel::updateSearchQuery,
                        onImportVideos = viewModel::importVideos,
                        onLinkFolder = viewModel::linkFolder,
                        onScanStorage = { override ->
                            viewModel.scanAllDeviceMedia(silent = false, overrideSettings = override)
                        },
                        onCleanupMissing = viewModel::cleanupMissingFiles,
                        onOpenVideo = { item, queue -> viewModel.openVideo(item, queue) },
                        onPlayAsAudio = { item -> viewModel.openAudio(item, videos) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onMoveToVault = viewModel::moveToVault,
                        onRename = viewModel::renameMedia,
                        onDelete = viewModel::deleteMedia,
                        onUpdateSettings = viewModel::updateSettings,
                        onTogglePerformanceMode = viewModel::togglePerformanceMode,
                        onOpenSettings = {
                            activeSettingsFolder = null
                            navController.navigate("settings") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenCodecSettings = {
                            activeSettingsFolder = SettingsFolder.ENGINE_CODEC
                            navController.navigate("settings") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenVault = {
                            navController.navigate("vault") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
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
                        onOpenSettings = {
                            activeSettingsFolder = null
                            navController.navigate("settings") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onScanStorage = { override ->
                            viewModel.scanAllDeviceMedia(silent = false, overrideSettings = override)
                        },
                    )
                }

                composable("vault") {
                    VaultScreen(
                        vaultItems = vaultItems,
                        vaultBytes = vaultBytes,
                        securityState = vaultSecurity,
                        isUnlocked = vaultUnlocked,
                        isImporting = isImporting,
                        biometricEnabled = settings.vaultBiometricEnabled,
                        onSetupPin = { pin, hint -> viewModel.configureVaultPin(pin, hint) },
                        onAttemptUnlock = viewModel::unlockVault,
                        onBiometricUnlock = viewModel::unlockVaultBiometric,
                        onLockNow = viewModel::lockVault,
                        onImportToVault = viewModel::importToVault,
                        onOpenVaultMedia = { item, queue ->
                            if (item.mediaKind == com.example.data.MediaKind.AUDIO) {
                                viewModel.openAudio(item, queue.filter { it.mediaKind == com.example.data.MediaKind.AUDIO }.ifEmpty { listOf(item) })
                            } else {
                                viewModel.openVideo(item, queue.filter { it.mediaKind != com.example.data.MediaKind.AUDIO }.ifEmpty { listOf(item) })
                            }
                        },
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
                        onCleanupMissing = viewModel::cleanupMissingFiles,
                        onClearHistory = viewModel::clearPublicHistory,
                        onRemoveVaultPin = viewModel::removeVaultPin,
                        onResetSettings = viewModel::resetSettings,
                        linkedFolders = linkedFolders,
                        onLinkFolder = viewModel::linkFolder,
                        onRescanFolders = viewModel::rescanFolders,
                        onRemoveLinkedFolder = viewModel::removeLinkedFolder,
                        onScanStorage = { override ->
                            viewModel.scanAllDeviceMedia(silent = false, overrideSettings = override)
                        },
                    )
                }

                composable("music_player") {
                    MusicPlayerScreen(
                        playbackState = playbackState,
                        settings = settings,
                        onBack = {
                            viewModel.setAudioSheetOpen(false)
                            if (navController.currentDestination?.route == "music_player") {
                                navController.popBackStack("music_player", inclusive = true)
                            }
                        },
                        onStopAndClose = {
                            viewModel.playback.stopAndClear()
                            viewModel.setAudioSheetOpen(false)
                            if (navController.currentDestination?.route == "music_player") {
                                navController.popBackStack("music_player", inclusive = true)
                            }
                        },
                        onTogglePlay = { viewModel.playback.togglePlayPause() },
                        onSeekTo = { viewModel.playback.seekTo(it) },
                        onSkipNext = { viewModel.playback.skipNext() },
                        onSkipPrev = { viewModel.playback.skipPrevious() },
                        onToggleShuffle = { viewModel.playback.toggleShuffle() },
                        onCycleRepeat = { viewModel.playback.cycleRepeatMode() },
                        onSetSleepMinutes = { viewModel.playback.setSleepTimerMinutes(it) },
                        onSetSleepEndOfTrack = { viewModel.playback.setSleepEndOfTrack() },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onRemoveFromQueue = { viewModel.playback.updateQueueRemove(it) },
                        onJumpToQueueItem = { item -> viewModel.openAudio(item, playbackState.queue) },
                        onUpdateSettings = viewModel::updateSettings,
                    )
                }
            }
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
                onJumpToQueueItem = { item ->
                    if (item.mediaKind == com.example.data.MediaKind.AUDIO) {
                        viewModel.openAudio(item, playbackState.queue.filter { it.mediaKind == com.example.data.MediaKind.AUDIO }.ifEmpty { listOf(item) })
                    } else {
                        viewModel.openVideo(item, playbackState.queue.filter { it.mediaKind != com.example.data.MediaKind.AUDIO }.ifEmpty { listOf(item) })
                    }
                },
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

        if (showNotifPermissionDialog) {
            AlertDialog(
                onDismissRequest = {
                    showNotifPermissionDialog = false
                    viewModel.updateSettings { it.copy(notificationPromptShown = true) }
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                title = { Text(stringResource(R.string.notif_permission_dialog_title)) },
                text = { Text(stringResource(R.string.notif_permission_dialog_body)) },
                confirmButton = {
                    Button(
                        onClick = {
                            showNotifPermissionDialog = false
                            viewModel.updateSettings { it.copy(notificationPromptShown = true) }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        modifier = Modifier.testTag("notif_dialog_allow_button"),
                    ) {
                        Text(stringResource(R.string.notif_permission_allow))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showNotifPermissionDialog = false
                            viewModel.updateSettings { it.copy(notificationPromptShown = true) }
                        },
                        modifier = Modifier.testTag("notif_dialog_not_now_button"),
                    ) {
                        Text(stringResource(R.string.notif_permission_not_now))
                    }
                },
            )
        }
    }
}
