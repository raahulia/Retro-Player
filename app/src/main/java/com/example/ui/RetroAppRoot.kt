package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.core.model.Track
import com.example.musiclibrary.LocalMusicScanner
import com.example.ui.components.MainNavDestination
import com.example.ui.components.RetroBottomNavBar
import com.example.ui.components.RetroMainTopBar
import com.example.ui.components.RetroMiniPlayer
import com.example.ui.components.RetroSideNavRail
import com.example.ui.components.SongDetailsDialog
import com.example.ui.components.TrackOptionsBottomSheet
import com.example.ui.navigation.AlbumDetailRoute
import com.example.ui.navigation.ArtistDetailRoute
import com.example.ui.navigation.DownloadsRoute
import com.example.ui.navigation.EmptyLibraryRoute
import com.example.ui.navigation.EqualizerRoute
import com.example.ui.navigation.ExploreRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.NowPlayingRoute
import com.example.ui.navigation.OnlineProvidersRoute
import com.example.ui.navigation.PlaylistDetailRoute
import com.example.ui.navigation.QueueRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.CreatePlaylistDialog
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.EmptyLibraryScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.OnlineProvidersScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalRetroColors

@Composable
fun RetroAppRoot(
    viewModel: RetroMainViewModel,
) {
    val context = LocalContext.current
    val colors = LocalRetroColors.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val availableTracks by viewModel.availableTracks.collectAsStateWithLifecycle()
    val sortedTracks by viewModel.sortedLibraryTracks.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val audioFx by viewModel.audioFxState.collectAsStateWithLifecycle()
    val onlineCatalog by viewModel.onlineCatalogState.collectAsStateWithLifecycle()
    val storageMetrics by viewModel.storageMetrics.collectAsStateWithLifecycle()
    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()

    var selectedTrackForMenu by remember { mutableStateOf<Track?>(null) }
    var selectedTrackForDetails by remember { mutableStateOf<Track?>(null) }
    var trackForNewPlaylist by remember { mutableStateOf<Track?>(null) }
    var showAudioRationaleDialog by remember { mutableStateOf(false) }
    var showRecordRationaleDialog by remember { mutableStateOf(false) }
    var notificationAsked by remember { mutableStateOf(false) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onAudioPermissionResult(granted)
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onRecordAudioPermissionResult(granted)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    val importFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        viewModel.importAudioFiles(uris)
    }

    val browseFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        viewModel.importMusicFolder(treeUri)
    }

    fun requestAudioScan() {
        if (hasAudioPermission) {
            viewModel.rescanLocalLibrary(silent = false)
        } else {
            showAudioRationaleDialog = true
        }
    }

    fun maybeAskNotificationPermission() {
        if (notificationAsked || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationAsked = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun playTrackWithNotificationCheck(track: Track, queue: List<Track>) {
        maybeAskNotificationPermission()
        viewModel.playTrack(track, queue)
    }

    fun playTracksWithNotificationCheck(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        maybeAskNotificationPermission()
        viewModel.playTracks(tracks, startIndex, shuffle)
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val currentMainDest: MainNavDestination? = when {
        destination == null -> MainNavDestination.HOME
        destination.hasRoute<HomeRoute>() -> MainNavDestination.HOME
        destination.hasRoute<ExploreRoute>() -> MainNavDestination.EXPLORE
        destination.hasRoute<SearchRoute>() -> MainNavDestination.SEARCH
        destination.hasRoute<LibraryRoute>() -> MainNavDestination.LIBRARY
        destination.hasRoute<SettingsRoute>() -> MainNavDestination.SETTINGS
        else -> null
    }
    val isMainShellVisible = currentMainDest != null

    fun navigateToMain(dest: MainNavDestination) {
        val route: Any = when (dest) {
            MainNavDestination.HOME -> HomeRoute
            MainNavDestination.EXPLORE -> ExploreRoute
            MainNavDestination.SEARCH -> SearchRoute
            MainNavDestination.LIBRARY -> LibraryRoute
            MainNavDestination.SETTINGS -> SettingsRoute
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val downloadedTracks = remember(availableTracks) {
        availableTracks.filter { it.sourceType == com.example.core.model.SourceType.DOWNLOADED }
    }
    val knownFolders = remember(availableTracks) {
        availableTracks.mapNotNull { it.folderPath.takeIf(String::isNotBlank) }.distinct().sorted()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.chassisBackground),
    ) {
        val useSideRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.chassisBackground,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = colors.darkDeck,
                        contentColor = colors.inverseText,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                if (isMainShellVisible && useSideRail) {
                    RetroSideNavRail(
                        currentDestination = currentMainDest ?: MainNavDestination.HOME,
                        onSelect = ::navigateToMain,
                    )
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isMainShellVisible) {
                        RetroMainTopBar(
                            onOpenDownloads = { navController.navigate(DownloadsRoute) },
                            onOpenSettings = { navigateToMain(MainNavDestination.SETTINGS) },
                            offlineMode = prefs.offlineMode,
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = HomeRoute,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable<HomeRoute> {
                                HomeScreen(
                                    availableTracks = availableTracks,
                                    recentlyPlayed = recentlyPlayed,
                                    albums = albums,
                                    artists = artists,
                                    playlists = playlists,
                                    playback = playback,
                                    eqEnabled = audioFx.eqEnabled,
                                    showArtwork = prefs.showArtwork,
                                    providerStatuses = onlineCatalog.providerStatuses,
                                    hasAudioPermission = hasAudioPermission,
                                    onRequestScanPermission = ::requestAudioScan,
                                    onImportFiles = { importFilesLauncher.launch(arrayOf("audio/*")) },
                                    onBrowseFolder = { browseFolderLauncher.launch(null) },
                                    onOpenExplore = { navigateToMain(MainNavDestination.EXPLORE) },
                                    onOpenEqualizer = { navController.navigate(EqualizerRoute) },
                                    onOpenLibrary = { navigateToMain(MainNavDestination.LIBRARY) },
                                    onOpenProviders = { navController.navigate(OnlineProvidersRoute) },
                                    onOpenNowPlaying = { navController.navigate(NowPlayingRoute) },
                                    onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                    onOpenArtist = { id -> navController.navigate(ArtistDetailRoute(id)) },
                                    onOpenPlaylist = { id -> navController.navigate(PlaylistDetailRoute(id, false)) },
                                    onPlayTrack = ::playTrackWithNotificationCheck,
                                    onPlayTracks = { list -> playTracksWithNotificationCheck(list) },
                                    onTrackMoreClick = { selectedTrackForMenu = it },
                                )
                            }

                            composable<ExploreRoute> {
                                ExploreScreen(
                                    catalogState = onlineCatalog,
                                    playback = playback,
                                    showArtwork = prefs.showArtwork,
                                    offlineMode = prefs.offlineMode,
                                    onRefreshExplore = viewModel::refreshExplore,
                                    onOpenProviders = { navController.navigate(OnlineProvidersRoute) },
                                    onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                    onOpenArtist = { id -> navController.navigate(ArtistDetailRoute(id)) },
                                    onOpenOnlinePlaylist = { id -> navController.navigate(PlaylistDetailRoute(id, true)) },
                                    onPlayTrack = ::playTrackWithNotificationCheck,
                                    onTrackMoreClick = { selectedTrackForMenu = it },
                                )
                            }

                            composable<SearchRoute> {
                                SearchScreen(
                                    searchState = searchState,
                                    searchHistory = searchHistory,
                                    libraryArtists = artists,
                                    playback = playback,
                                    showArtwork = prefs.showArtwork,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSubmitQuery = viewModel::submitSearch,
                                    onSelectCategory = viewModel::setSearchCategory,
                                    onClearHistory = viewModel::clearSearchHistory,
                                    onPlayTrack = ::playTrackWithNotificationCheck,
                                    onTrackMoreClick = { selectedTrackForMenu = it },
                                    onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                    onOpenArtist = { id -> navController.navigate(ArtistDetailRoute(id)) },
                                    onOpenPlaylist = { id -> navController.navigate(PlaylistDetailRoute(id, false)) },
                                )
                            }

                            composable<LibraryRoute> {
                                LibraryScreen(
                                    tracks = sortedTracks,
                                    favorites = favoriteTracks,
                                    albums = albums,
                                    artists = artists,
                                    playlists = playlists,
                                    playback = playback,
                                    sortOrder = prefs.sortOrder,
                                    gridView = prefs.gridLibraryView,
                                    showArtwork = prefs.showArtwork,
                                    isScanning = isScanning,
                                    onChangeSortOrder = viewModel::setSortOrder,
                                    onToggleGridView = viewModel::setGridLibraryView,
                                    onRescan = ::requestAudioScan,
                                    onImportFiles = { importFilesLauncher.launch(arrayOf("audio/*")) },
                                    onBrowseFolder = { browseFolderLauncher.launch(null) },
                                    onOpenDownloads = { navController.navigate(DownloadsRoute) },
                                    onPlayTrack = ::playTrackWithNotificationCheck,
                                    onPlayTracks = { list -> playTracksWithNotificationCheck(list) },
                                    onTrackMoreClick = { selectedTrackForMenu = it },
                                    onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                    onOpenArtist = { id -> navController.navigate(ArtistDetailRoute(id)) },
                                    onOpenPlaylist = { id -> navController.navigate(PlaylistDetailRoute(id, false)) },
                                    onCreatePlaylist = { name, desc -> viewModel.createPlaylist(name, desc) },
                                )
                            }

                            composable<SettingsRoute> {
                                SettingsScreen(
                                    preferences = prefs,
                                    audioFx = audioFx,
                                    knownFolders = knownFolders,
                                    playbackSpeed = playback.playbackSpeed,
                                    onGaplessChange = viewModel::setGaplessEnabled,
                                    onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                    onResumeHeadsetChange = viewModel::setResumeOnHeadset,
                                    onVolumeNormalizationChange = viewModel::setVolumeNormalization,
                                    onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onCompactLayoutChange = viewModel::setCompactLayout,
                                    onShowArtworkChange = viewModel::setShowArtwork,
                                    onOfflineModeChange = viewModel::setOfflineMode,
                                    onWifiOnlyDownloadsChange = viewModel::setWifiOnlyDownloads,
                                    onToggleExcludedFolder = viewModel::toggleExcludedFolder,
                                    onRescanLibrary = ::requestAudioScan,
                                    onImportFiles = { importFilesLauncher.launch(arrayOf("audio/*")) },
                                    onBrowseFolder = { browseFolderLauncher.launch(null) },
                                    onOpenEqualizer = { navController.navigate(EqualizerRoute) },
                                    onOpenProviders = { navController.navigate(OnlineProvidersRoute) },
                                    onOpenDownloads = { navController.navigate(DownloadsRoute) },
                                    onClearCache = viewModel::clearCache,
                                )
                            }

                            composable<NowPlayingRoute> {
                                NowPlayingScreen(
                                    playback = playback,
                                    audioFx = audioFx,
                                    showArtwork = prefs.showArtwork,
                                    onCollapse = { navController.popBackStack() },
                                    onOpenQueue = { navController.navigate(QueueRoute) },
                                    onOpenEqualizer = { navController.navigate(EqualizerRoute) },
                                    onTogglePlayPause = {
                                        maybeAskNotificationPermission()
                                        viewModel.togglePlayPause()
                                    },
                                    onPrevious = viewModel::previousTrack,
                                    onNext = viewModel::nextTrack,
                                    onSeekFraction = viewModel::seekToFraction,
                                    onToggleShuffle = viewModel::toggleShuffle,
                                    onCycleRepeat = viewModel::cycleRepeatMode,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onSetVolumeFraction = viewModel::setMediaVolumeFraction,
                                    onOpenArtist = { id -> navController.navigate(ArtistDetailRoute(id)) },
                                    onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                    onOpenTrackMenu = { selectedTrackForMenu = it },
                                    onDownloadTrack = viewModel::enqueueDownload,
                                    onRequestRecordAudioPermission = { showRecordRationaleDialog = true },
                                )
                            }

                            composable<QueueRoute> {
                                QueueScreen(
                                    playback = playback,
                                    showArtwork = prefs.showArtwork,
                                    onBack = { navController.popBackStack() },
                                    onJumpToIndex = viewModel::jumpToQueueIndex,
                                    onMoveItem = viewModel::moveQueueItem,
                                    onRemoveItem = viewModel::removeQueueItem,
                                    onShuffleQueue = viewModel::shuffleUpNext,
                                    onClearUpNext = viewModel::clearUpNext,
                                    onSaveQueueAsPlaylist = viewModel::saveQueueAsPlaylist,
                                )
                            }

                            composable<EqualizerRoute> {
                                EqualizerScreen(
                                    audioFx = audioFx,
                                    playbackSpeed = playback.playbackSpeed,
                                    visualizerRequested = prefs.visualizerEnabled,
                                    onBack = { navController.popBackStack() },
                                    onToggleEq = viewModel::setEqEnabled,
                                    onSelectPreset = viewModel::selectEqPreset,
                                    onBandLevelChange = viewModel::setEqBandLevel,
                                    onResetEq = viewModel::resetEqualizer,
                                    onBassBoostChange = viewModel::setBassBoost,
                                    onVirtualizerChange = viewModel::setVirtualizer,
                                    onBalanceChange = viewModel::setChannelBalance,
                                    onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
                                    onToggleVisualizer = viewModel::toggleVisualizer,
                                    onRequestRecordPermission = { showRecordRationaleDialog = true },
                                )
                            }

                            composable<DownloadsRoute> {
                                DownloadsScreen(
                                    downloads = downloads,
                                    downloadedTracks = downloadedTracks,
                                    storageMetrics = storageMetrics,
                                    wifiOnlyDownloads = prefs.wifiOnlyDownloads,
                                    showArtwork = prefs.showArtwork,
                                    onBack = { navController.popBackStack() },
                                    onPauseDownload = viewModel::pauseDownload,
                                    onResumeDownload = viewModel::resumeDownload,
                                    onRemoveDownload = viewModel::removeDownload,
                                    onPlayDownloadedTrack = ::playTrackWithNotificationCheck,
                                    onOpenExplore = { navigateToMain(MainNavDestination.EXPLORE) },
                                    onRefreshStorage = viewModel::refreshStorageMetrics,
                                )
                            }

                            composable<OnlineProvidersRoute> {
                                OnlineProvidersScreen(
                                    preferences = prefs,
                                    statuses = onlineCatalog.providerStatuses,
                                    onBack = { navController.popBackStack() },
                                    onSaveJamendoClientId = viewModel::saveJamendoClientId,
                                    onSaveSpotifyClientId = viewModel::saveSpotifyClientId,
                                    onSaveAppleMusicToken = viewModel::saveAppleMusicToken,
                                    onDisconnectProvider = viewModel::disconnectProvider,
                                    onClearCache = viewModel::clearCache,
                                )
                            }

                            composable<EmptyLibraryRoute> {
                                EmptyLibraryScreen(
                                    hasAudioPermission = hasAudioPermission,
                                    onBack = { navController.popBackStack() },
                                    onRequestScan = ::requestAudioScan,
                                    onImportFiles = { importFilesLauncher.launch(arrayOf("audio/*")) },
                                    onBrowseFolder = { browseFolderLauncher.launch(null) },
                                    onExploreOnline = { navigateToMain(MainNavDestination.EXPLORE) },
                                )
                            }

                            composable<AlbumDetailRoute> { entry ->
                                val route = entry.toRoute<AlbumDetailRoute>()
                                AlbumDetailScreen(
                                    albumId = route.albumId,
                                    localAlbums = albums,
                                    onlineAlbums = onlineCatalog.featuredAlbums + searchState.albums,
                                    localTracks = availableTracks,
                                    playback = playback,
                                    showArtwork = prefs.showArtwork,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onPlayTracks = ::playTracksWithNotificationCheck,
                                    onTrackMoreClick = { selectedTrackForMenu = it },
                                    onOpenArtist = { id -> navController.navigate(ArtistDetailRoute(id)) },
                                )
                            }

                            composable<ArtistDetailRoute> { entry ->
                                val route = entry.toRoute<ArtistDetailRoute>()
                                ArtistDetailScreen(
                                    artistId = route.artistId,
                                    localArtists = artists,
                                    onlineArtists = onlineCatalog.popularArtists + searchState.artists,
                                    localAlbums = albums,
                                    onlineAlbums = onlineCatalog.featuredAlbums + searchState.albums,
                                    availableTracks = (availableTracks + onlineCatalog.recommendedTracks + searchState.songs).distinctBy { it.id },
                                    playback = playback,
                                    showArtwork = prefs.showArtwork,
                                    onBack = { navController.popBackStack() },
                                    onToggleFollow = viewModel::toggleFollowArtist,
                                    onPlayTracks = ::playTracksWithNotificationCheck,
                                    onTrackMoreClick = { selectedTrackForMenu = it },
                                    onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                )
                            }

                            composable<PlaylistDetailRoute> { entry ->
                                val route = entry.toRoute<PlaylistDetailRoute>()
                                PlaylistDetailScreen(
                                    playlistId = route.playlistId,
                                    isOnlineCurated = route.isOnlineCurated,
                                    onlinePlaylists = onlineCatalog.curatedPlaylists,
                                    allAvailableTracks = availableTracks,
                                    playback = playback,
                                    showArtwork = prefs.showArtwork,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onPlayTracks = ::playTracksWithNotificationCheck,
                                    onTrackMoreClick = { selectedTrackForMenu = it },
                                )
                            }
                        }
                    }

                    if (isMainShellVisible) {
                        RetroMiniPlayer(
                            playback = playback,
                            showArtwork = prefs.showArtwork,
                            onOpenNowPlaying = { navController.navigate(NowPlayingRoute) },
                            onTogglePlayPause = {
                                maybeAskNotificationPermission()
                                viewModel.togglePlayPause()
                            },
                            onNext = viewModel::nextTrack,
                        )
                        if (!useSideRail) {
                            RetroBottomNavBar(
                                currentDestination = currentMainDest ?: MainNavDestination.HOME,
                                onSelect = ::navigateToMain,
                            )
                        }
                    }
                }
            }
        }
    }

    selectedTrackForMenu?.let { track ->
        TrackOptionsBottomSheet(
            track = track,
            playlists = playlists,
            onDismiss = { selectedTrackForMenu = null },
            onPlayNext = { viewModel.addToQueueNext(track) },
            onAddToQueue = { viewModel.addToQueueEnd(track) },
            onToggleFavorite = { viewModel.toggleFavorite(track.id) },
            onAddToPlaylist = { playlistId -> viewModel.addTrackToPlaylist(playlistId, track) },
            onCreatePlaylistWithTrack = { trackForNewPlaylist = track },
            onGoToAlbum = { navController.navigate(AlbumDetailRoute(track.albumId)) },
            onGoToArtist = { navController.navigate(ArtistDetailRoute(track.artistId)) },
            onDownloadTrack = { viewModel.enqueueDownload(track) },
            onShowDetails = { selectedTrackForDetails = track },
        )
    }

    selectedTrackForDetails?.let { track ->
        SongDetailsDialog(track = track, onDismiss = { selectedTrackForDetails = null })
    }

    trackForNewPlaylist?.let { track ->
        CreatePlaylistDialog(
            onDismiss = { trackForNewPlaylist = null },
            onConfirm = { name, desc ->
                viewModel.createPlaylist(name, desc, listOf(track.id))
                trackForNewPlaylist = null
            },
        )
    }

    if (showAudioRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showAudioRationaleDialog = false },
            containerColor = colors.chassisBackground,
            title = { Text("Scan Local Music", style = MaterialTheme.typography.headlineSmall) },
            text = { Text(stringResource(R.string.permission_audio_rationale)) },
            confirmButton = {
                TextButton(onClick = {
                    showAudioRationaleDialog = false
                    audioPermissionLauncher.launch(LocalMusicScanner.requiredAudioPermission())
                }) { Text("Allow Scan") }
            },
            dismissButton = {
                TextButton(onClick = { showAudioRationaleDialog = false }) { Text("Not Now") }
            },
        )
    }

    if (showRecordRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showRecordRationaleDialog = false },
            containerColor = colors.chassisBackground,
            title = { Text(stringResource(R.string.permission_record_audio_title), style = MaterialTheme.typography.headlineSmall) },
            text = { Text(stringResource(R.string.permission_record_audio_rationale)) },
            confirmButton = {
                TextButton(onClick = {
                    showRecordRationaleDialog = false
                    recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text("Allow Spectrum") }
            },
            dismissButton = {
                TextButton(onClick = { showRecordRationaleDialog = false }) { Text("Cancel") }
            },
        )
    }
}
