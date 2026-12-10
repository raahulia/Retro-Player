package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.Playlist
import com.example.core.model.Track
import com.example.core.model.formatDuration
import com.example.core.model.formatTotalHoursMinutes
import com.example.playback.PlaybackUiState
import com.example.ui.RetroMainViewModel
import com.example.ui.components.RetroArtwork
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroButtonVariant
import com.example.ui.components.RetroContextualTopBar
import com.example.ui.components.RetroIconButton
import com.example.ui.components.RetroPanel
import com.example.ui.components.RetroTrackRow
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle

@Composable
fun AlbumDetailScreen(
    albumId: String,
    localAlbums: List<Album>,
    onlineAlbums: List<Album>,
    localTracks: List<Track>,
    playback: PlaybackUiState,
    showArtwork: Boolean,
    viewModel: RetroMainViewModel,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val album = localAlbums.firstOrNull { it.id == albumId } ?: onlineAlbums.firstOrNull { it.id == albumId }
    var fetchedOnlineTracks by remember(albumId) { mutableStateOf<List<Track>>(emptyList()) }
    var isLoading by remember(albumId) { mutableStateOf(false) }

    val matchingLocal = remember(localTracks, albumId) {
        localTracks.filter { it.albumId == albumId }.sortedBy { it.trackNumber }
    }

    LaunchedEffect(albumId, matchingLocal.size) {
        if (matchingLocal.isEmpty() && albumId.startsWith("jamendo_")) {
            isLoading = true
            fetchedOnlineTracks = viewModel.fetchOnlineAlbumTracks(albumId)
            isLoading = false
        }
    }

    val tracks = if (matchingLocal.isNotEmpty()) matchingLocal else fetchedOnlineTracks

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = album?.title ?: "ALBUM",
            subtitle = album?.artist ?: "TAPE RELEASE",
            onBack = onBack,
            trailingAction = {
                if (album != null) {
                    RetroIconButton(
                        onClick = { viewModel.toggleSaveAlbum(album) },
                        contentDescription = if (album.isSaved) "Remove album from saved" else "Save album",
                        variant = if (album.isSaved) RetroButtonVariant.PrimaryAccent else RetroButtonVariant.Cream,
                    ) {
                        Icon(
                            if (album.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                RetroPanel(
                    backgroundColor = colors.slateDeck,
                    doubleBorder = true,
                    showScrews = true,
                    shadowOffset = 4.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showArtwork) {
                                RetroArtwork(
                                    artworkUri = album?.artworkUri ?: tracks.firstOrNull()?.artworkUri,
                                    contentDescription = album?.title ?: "Album artwork",
                                    modifier = Modifier.size(100.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = album?.title ?: tracks.firstOrNull()?.album ?: "Album",
                                    style = MaterialTheme.typography.headlineMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val artistName = album?.artist ?: tracks.firstOrNull()?.artist ?: "Unknown Artist"
                                val artistId = album?.artistId ?: tracks.firstOrNull()?.artistId.orEmpty()
                                Text(
                                    text = artistName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText,
                                    modifier = Modifier.clickable(enabled = artistId.isNotBlank()) { onOpenArtist(artistId) },
                                )
                                Spacer(Modifier.height(6.dp))
                                val totalMs = tracks.sumOf { it.durationMs }.takeIf { it > 0 } ?: (album?.totalDurationMs ?: 0L)
                                Text(
                                    text = "${tracks.size} TRACKS · ${formatDuration(totalMs)}",
                                    style = TabularMonoLabelStyle,
                                    color = colors.primaryText.copy(alpha = 0.85f),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            RetroButton(
                                onClick = { onPlayTracks(tracks, 0, false) },
                                variant = RetroButtonVariant.PrimaryAccent,
                                enabled = tracks.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play Album", style = MaterialTheme.typography.labelLarge)
                            }
                            RetroButton(
                                onClick = { onPlayTracks(tracks, 0, true) },
                                variant = RetroButtonVariant.Cream,
                                enabled = tracks.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Shuffle", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accentOrange)
                    }
                }
            } else if (tracks.isEmpty()) {
                item {
                    RetroPanel(shadowOffset = 2.dp) {
                        Text("No tracks found for this album.", style = MaterialTheme.typography.bodyMedium, color = colors.mutedText)
                    }
                }
            } else {
                items(tracks, key = { it.id }) { track ->
                    RetroTrackRow(
                        track = track,
                        isActive = playback.currentTrack?.id == track.id,
                        showArtwork = showArtwork,
                        onClick = { onPlayTracks(tracks, tracks.indexOf(track).coerceAtLeast(0), false) },
                        onMoreClick = { onTrackMoreClick(track) },
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artistId: String,
    localArtists: List<Artist>,
    onlineArtists: List<Artist>,
    localAlbums: List<Album>,
    onlineAlbums: List<Album>,
    availableTracks: List<Track>,
    playback: PlaybackUiState,
    showArtwork: Boolean,
    onBack: () -> Unit,
    onToggleFollow: (Artist) -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onOpenAlbum: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val artist = localArtists.firstOrNull { it.id == artistId } ?: onlineArtists.firstOrNull { it.id == artistId }
    val artistTracks = remember(availableTracks, artistId) {
        availableTracks.filter { it.artistId == artistId }
    }
    val artistAlbums = remember(localAlbums, onlineAlbums, artistId) {
        (localAlbums + onlineAlbums).distinctBy { it.id }.filter { it.artistId == artistId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = artist?.name ?: "ARTIST",
            subtitle = artist?.genre?.ifBlank { "ARTIST PROFILE" } ?: "ARTIST PROFILE",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                RetroPanel(
                    backgroundColor = colors.slateDeck,
                    doubleBorder = true,
                    showScrews = true,
                    shadowOffset = 4.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showArtwork) {
                                RetroArtwork(
                                    artworkUri = artist?.artworkUri ?: artistTracks.firstOrNull()?.artworkUri,
                                    contentDescription = stringResource(R.string.cd_artist_photo),
                                    modifier = Modifier.size(84.dp),
                                    shape = CircleShape,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist?.name ?: "Artist", style = MaterialTheme.typography.headlineMedium, maxLines = 2)
                                Text(
                                    text = "${artistTracks.size} TRACKS · ${artistAlbums.size} ALBUMS",
                                    style = TabularMonoLabelStyle,
                                    color = colors.primaryText.copy(alpha = 0.85f),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RetroButton(
                                onClick = { onPlayTracks(artistTracks, 0, false) },
                                variant = RetroButtonVariant.PrimaryAccent,
                                enabled = artistTracks.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play All", style = MaterialTheme.typography.labelLarge)
                            }
                            if (artist != null) {
                                RetroButton(
                                    onClick = { onToggleFollow(artist) },
                                    variant = if (artist.isFollowed) RetroButtonVariant.DarkDeck else RetroButtonVariant.Cream,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (artist.isFollowed) "Following" else "Follow", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            if (artistAlbums.isNotEmpty()) {
                item {
                    Text("ALBUMS", style = TabularMonoLabelStyle, color = colors.mutedText)
                }
                items(artistAlbums, key = { it.id }) { album ->
                    RetroPanel(shadowOffset = 2.dp, onClick = { onOpenAlbum(album.id) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (showArtwork) {
                                RetroArtwork(album.artworkUri, album.title, Modifier.size(48.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text("${album.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                            }
                            RetroBadge(text = "ALBUM")
                        }
                    }
                }
            }

            item {
                Text("TRACKS", style = TabularMonoLabelStyle, color = colors.mutedText)
            }
            if (artistTracks.isEmpty()) {
                item {
                    RetroPanel(shadowOffset = 2.dp) {
                        Text("No tracks loaded for this artist yet.", style = MaterialTheme.typography.bodyMedium, color = colors.mutedText)
                    }
                }
            } else {
                items(artistTracks, key = { it.id }) { track ->
                    RetroTrackRow(
                        track = track,
                        isActive = playback.currentTrack?.id == track.id,
                        showArtwork = showArtwork,
                        onClick = { onPlayTracks(artistTracks, artistTracks.indexOf(track).coerceAtLeast(0), false) },
                        onMoreClick = { onTrackMoreClick(track) },
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    isOnlineCurated: Boolean,
    onlinePlaylists: List<Playlist>,
    allAvailableTracks: List<Track>,
    playback: PlaybackUiState,
    showArtwork: Boolean,
    viewModel: RetroMainViewModel,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val localPlaylist by viewModel.observePlaylist(playlistId).collectAsStateWithLifecycle(initialValue = null)
    val localTracks by viewModel.observePlaylistTracks(playlistId).collectAsStateWithLifecycle(initialValue = emptyList())
    var onlineTracks by remember(playlistId) { mutableStateOf<List<Track>>(emptyList()) }
    var isLoading by remember(playlistId) { mutableStateOf(false) }

    var showEditDialog by remember { mutableStateOf(false) }
    var showAddSongsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val onlinePlaylist = onlinePlaylists.firstOrNull { it.id == playlistId }
    val playlist = if (isOnlineCurated) onlinePlaylist else localPlaylist
    val tracks = if (isOnlineCurated) onlineTracks else localTracks

    LaunchedEffect(playlistId, isOnlineCurated) {
        if (isOnlineCurated) {
            isLoading = true
            onlineTracks = viewModel.fetchOnlinePlaylistTracks(playlistId)
            isLoading = false
        }
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null && localPlaylist != null) {
            viewModel.updatePlaylistDetails(
                playlistId = playlistId,
                name = localPlaylist!!.name,
                description = localPlaylist!!.description,
                coverUri = uri.toString(),
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = playlist?.name ?: "PLAYLIST",
            subtitle = if (isOnlineCurated) "CURATED STREAM" else "LOCAL PLAYLIST",
            onBack = onBack,
            trailingAction = {
                if (!isOnlineCurated && playlist != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RetroIconButton(
                            onClick = { showEditDialog = true },
                            contentDescription = "Edit playlist details",
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        RetroIconButton(
                            onClick = { showDeleteConfirm = true },
                            contentDescription = "Delete playlist",
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                RetroPanel(
                    backgroundColor = colors.slateDeck,
                    doubleBorder = true,
                    showScrews = true,
                    shadowOffset = 4.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box {
                                RetroArtwork(
                                    artworkUri = playlist?.coverUri ?: tracks.firstOrNull()?.artworkUri,
                                    contentDescription = stringResource(R.string.cd_playlist_cover),
                                    modifier = Modifier.size(92.dp),
                                )
                                if (!isOnlineCurated) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(32.dp)
                                            .background(colors.creamPanel, CircleShape)
                                            .border(2.dp, colors.borderCharcoal, CircleShape)
                                            .clickable {
                                                coverPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.PhotoLibrary,
                                            contentDescription = stringResource(R.string.cd_edit_playlist_cover),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist?.name ?: "Playlist", style = MaterialTheme.typography.headlineMedium, maxLines = 2)
                                if (!playlist?.description.isNullOrBlank()) {
                                    Text(playlist!!.description, style = MaterialTheme.typography.bodySmall, color = colors.primaryText.copy(alpha = 0.85f), maxLines = 2)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${tracks.size} TRACKS · ${formatTotalHoursMinutes(tracks.sumOf { it.durationMs })}",
                                    style = TabularMonoLabelStyle,
                                    color = colors.primaryText,
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RetroButton(
                                onClick = { onPlayTracks(tracks, 0, false) },
                                variant = RetroButtonVariant.PrimaryAccent,
                                enabled = tracks.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play", style = MaterialTheme.typography.labelLarge)
                            }
                            RetroButton(
                                onClick = { onPlayTracks(tracks, 0, true) },
                                variant = RetroButtonVariant.Cream,
                                enabled = tracks.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Shuffle", style = MaterialTheme.typography.labelLarge)
                            }
                            if (!isOnlineCurated) {
                                RetroButton(
                                    onClick = { showAddSongsDialog = true },
                                    variant = RetroButtonVariant.DarkDeck,
                                    modifier = Modifier.testTag("playlist_add_songs_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add songs", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accentOrange)
                    }
                }
            } else if (tracks.isEmpty()) {
                item {
                    RetroPanel(shadowOffset = 2.dp) {
                        Text(
                            text = if (isOnlineCurated) "No tracks returned by provider for this playlist." else "This playlist is empty. Tap + to add tracks from your library.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText,
                        )
                    }
                }
            } else {
                itemsIndexed(tracks, key = { idx, t -> "${idx}_${t.id}" }) { index, track ->
                    if (isOnlineCurated) {
                        RetroTrackRow(
                            track = track,
                            isActive = playback.currentTrack?.id == track.id,
                            showArtwork = showArtwork,
                            onClick = { onPlayTracks(tracks, index, false) },
                            onMoreClick = { onTrackMoreClick(track) },
                        )
                    } else {
                        RetroPanel(
                            backgroundColor = if (playback.currentTrack?.id == track.id) colors.slateDeck else colors.creamPanel,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            onClick = { onPlayTracks(tracks, index, false) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (showArtwork) {
                                    RetroArtwork(track.artworkUri, track.title, Modifier.size(44.dp), shape = RoundedCornerShape(6.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${track.artist} · ${formatDuration(track.durationMs)}", style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 1)
                                }
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val mutable = tracks.map { it.id }.toMutableList()
                                            val moved = mutable.removeAt(index)
                                            mutable.add(index - 1, moved)
                                            viewModel.reorderPlaylistTracks(playlistId, mutable)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move track up")
                                }
                                IconButton(
                                    onClick = {
                                        if (index < tracks.lastIndex) {
                                            val mutable = tracks.map { it.id }.toMutableList()
                                            val moved = mutable.removeAt(index)
                                            mutable.add(index + 1, moved)
                                            viewModel.reorderPlaylistTracks(playlistId, mutable)
                                        }
                                    },
                                    enabled = index < tracks.lastIndex,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move track down")
                                }
                                IconButton(
                                    onClick = { viewModel.removeTrackFromPlaylist(playlistId, track.id) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove from playlist")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && localPlaylist != null) {
        var name by remember(localPlaylist) { mutableStateOf(localPlaylist!!.name) }
        var desc by remember(localPlaylist) { mutableStateOf(localPlaylist!!.description) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = colors.chassisBackground,
            title = { Text("Edit Playlist", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updatePlaylistDetails(playlistId, name, desc, localPlaylist!!.coverUri)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } },
        )
    }

    if (showAddSongsDialog) {
        val existingIds = tracks.map { it.id }.toSet()
        val candidates = allAvailableTracks.filter { it.id !in existingIds }
        AlertDialog(
            onDismissRequest = { showAddSongsDialog = false },
            containerColor = colors.chassisBackground,
            title = { Text("Add Songs to Playlist", style = MaterialTheme.typography.headlineSmall) },
            text = {
                if (candidates.isEmpty()) {
                    Text("All indexed tracks are already in this playlist.")
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(candidates, key = { it.id }) { candidate ->
                            RetroPanel(
                                shadowOffset = 1.dp,
                                contentPadding = PaddingValues(10.dp),
                                onClick = {
                                    viewModel.addTrackToPlaylist(playlistId, candidate)
                                    showAddSongsDialog = false
                                },
                            ) {
                                Column {
                                    Text(candidate.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(candidate.artist, style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddSongsDialog = false }) { Text("Done") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.chassisBackground,
            title = { Text("Delete Playlist?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("Delete \"${playlist?.name ?: "this playlist"}\"? Your audio files will remain untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlaylist(playlistId)
                    showDeleteConfirm = false
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun EmptyLibraryScreen(
    hasAudioPermission: Boolean,
    onBack: () -> Unit,
    onRequestScan: () -> Unit,
    onImportFiles: () -> Unit,
    onBrowseFolder: () -> Unit,
    onExploreOnline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = "LIBRARY SETUP",
            subtitle = "LOCAL & AUTHORIZED SOURCES",
            onBack = onBack,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            EmptyDeckOnboardingCard(
                hasAudioPermission = hasAudioPermission,
                onRequestScan = onRequestScan,
                onImportFiles = onImportFiles,
                onBrowseFolder = onBrowseFolder,
                onExploreOnline = onExploreOnline,
            )
        }
    }
}
