package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.Playlist
import com.example.core.model.SortOrder
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.core.model.formatTotalHoursMinutes
import com.example.playback.PlaybackUiState
import com.example.ui.components.RetroArtwork
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroButtonVariant
import com.example.ui.components.RetroFilterChip
import com.example.ui.components.RetroIconButton
import com.example.ui.components.RetroPanel
import com.example.ui.components.RetroTrackRow
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle

private enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites"),
    FOLDERS("Folders"),
}

@Composable
fun LibraryScreen(
    tracks: List<Track>,
    favorites: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<Playlist>,
    playback: PlaybackUiState,
    sortOrder: SortOrder,
    gridView: Boolean,
    showArtwork: Boolean,
    isScanning: Boolean,
    onChangeSortOrder: (SortOrder) -> Unit,
    onToggleGridView: (Boolean) -> Unit,
    onRescan: () -> Unit,
    onImportFiles: () -> Unit,
    onBrowseFolder: () -> Unit,
    onOpenDownloads: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayTracks: (List<Track>) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    var selectedTab by remember { mutableStateOf(LibraryTab.SONGS) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val localCount = remember(tracks) { tracks.count { it.sourceType == SourceType.LOCAL } }
    val authCount = remember(tracks) { tracks.count { it.sourceType != SourceType.LOCAL } }
    val foldersMap = remember(tracks) {
        tracks.filter { it.folderPath.isNotBlank() }.groupBy { it.folderPath }.toSortedMap()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$localCount LOCAL · $authCount AUTH",
                            style = TabularMonoLabelStyle,
                            color = colors.mutedText,
                        )
                        Text(
                            text = "Your Library",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.primaryText,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RetroIconButton(
                            onClick = onRescan,
                            contentDescription = "Rescan local music",
                            enabled = !isScanning,
                            modifier = Modifier.testTag("library_rescan_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                        RetroIconButton(
                            onClick = onImportFiles,
                            contentDescription = "Import audio files",
                            modifier = Modifier.testTag("library_import_button"),
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                        RetroIconButton(
                            onClick = onOpenDownloads,
                            contentDescription = "Open offline downloads",
                            variant = RetroButtonVariant.Slate,
                            modifier = Modifier.testTag("library_downloads_button"),
                        ) {
                            Icon(Icons.Rounded.OfflinePin, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Library Tabs
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryTab.entries) { tab ->
                        RetroFilterChip(
                            label = tab.label,
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}"),
                        )
                    }
                }
            }

            // Sort & View Controls
            item {
                RetroPanel(
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            RetroButton(
                                onClick = { sortMenuExpanded = true },
                                variant = RetroButtonVariant.Ivory,
                                shadowOffset = 1.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(sortOrder.label, style = TabularMonoLabelStyle)
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                            ) {
                                SortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = { Text(order.label, style = TabularMonoLabelStyle) },
                                        onClick = {
                                            onChangeSortOrder(order)
                                            sortMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RetroIconButton(
                                onClick = { onToggleGridView(false) },
                                contentDescription = "List view",
                                variant = if (!gridView) RetroButtonVariant.DarkDeck else RetroButtonVariant.Ivory,
                                size = 36.dp,
                                shadowOffset = 1.dp,
                            ) {
                                Icon(Icons.Rounded.ViewList, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            RetroIconButton(
                                onClick = { onToggleGridView(true) },
                                contentDescription = "Grid view",
                                variant = if (gridView) RetroButtonVariant.DarkDeck else RetroButtonVariant.Ivory,
                                size = 36.dp,
                                shadowOffset = 1.dp,
                            ) {
                                Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                LibraryTab.SONGS -> {
                    if (tracks.isEmpty()) {
                        item { LibraryEmptyPrompt("No songs indexed yet.", onRescan, onBrowseFolder) }
                    } else if (gridView) {
                        items(tracks.chunked(2)) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { track ->
                                    TrackGridTile(
                                        track = track,
                                        showArtwork = showArtwork,
                                        onClick = { onPlayTrack(track, tracks) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(tracks, key = { it.id }) { track ->
                            RetroTrackRow(
                                track = track,
                                isActive = playback.currentTrack?.id == track.id,
                                showArtwork = showArtwork,
                                onClick = { onPlayTrack(track, tracks) },
                                onMoreClick = { onTrackMoreClick(track) },
                            )
                        }
                    }
                }

                LibraryTab.ALBUMS -> {
                    if (albums.isEmpty()) {
                        item { LibraryEmptyPrompt("No albums found yet.", onRescan, onBrowseFolder) }
                    } else {
                        items(albums.chunked(2)) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { album ->
                                    RetroPanel(
                                        modifier = Modifier.weight(1f),
                                        shadowOffset = 3.dp,
                                        contentPadding = PaddingValues(10.dp),
                                        onClick = { onOpenAlbum(album.id) },
                                    ) {
                                        Column {
                                            if (showArtwork) {
                                                RetroArtwork(
                                                    artworkUri = album.artworkUri,
                                                    contentDescription = album.title,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(1f),
                                                )
                                                Spacer(Modifier.height(8.dp))
                                            }
                                            Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(album.artist, style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 1)
                                            Spacer(Modifier.height(4.dp))
                                            RetroBadge(text = "${album.trackCount} TRACKS")
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                LibraryTab.ARTISTS -> {
                    if (artists.isEmpty()) {
                        item { LibraryEmptyPrompt("No artists indexed yet.", onRescan, onBrowseFolder) }
                    } else {
                        items(artists, key = { it.id }) { artist ->
                            RetroPanel(
                                shadowOffset = 2.dp,
                                contentPadding = PaddingValues(10.dp),
                                onClick = { onOpenArtist(artist.id) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    RetroArtwork(artist.artworkUri, artist.name, Modifier.size(48.dp), shape = CircleShape)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text(
                                            text = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedText,
                                        )
                                    }
                                    if (artist.isFollowed) {
                                        RetroBadge(text = "FOLLOWING", backgroundColor = colors.slateDeck)
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.PLAYLISTS -> {
                    item {
                        RetroButton(
                            onClick = { showCreatePlaylistDialog = true },
                            variant = RetroButtonVariant.PrimaryAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_playlist_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create New Playlist", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (playlists.isEmpty()) {
                        item {
                            RetroPanel(shadowOffset = 2.dp) {
                                Text(
                                    text = "No playlists yet. Create a custom playlist to organize your local and downloaded songs.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.mutedText,
                                )
                            }
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            RetroPanel(
                                shadowOffset = 3.dp,
                                onClick = { onOpenPlaylist(pl.id) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    RetroArtwork(pl.coverUri, pl.name, Modifier.size(56.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text(
                                            text = "${pl.trackCount} tracks · ${formatTotalHoursMinutes(pl.totalDurationMs)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedText,
                                        )
                                    }
                                    RetroBadge(text = "PLAYLIST", backgroundColor = colors.slateDeck)
                                }
                            }
                        }
                    }
                }

                LibraryTab.FAVORITES -> {
                    if (favorites.isEmpty()) {
                        item {
                            RetroPanel(shadowOffset = 2.dp) {
                                Text(
                                    text = "No favorite songs yet. Tap the heart button on any track to save it here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.mutedText,
                                )
                            }
                        }
                    } else {
                        items(favorites, key = { "fav_${it.id}" }) { track ->
                            RetroTrackRow(
                                track = track,
                                isActive = playback.currentTrack?.id == track.id,
                                showArtwork = showArtwork,
                                onClick = { onPlayTrack(track, favorites) },
                                onMoreClick = { onTrackMoreClick(track) },
                            )
                        }
                    }
                }

                LibraryTab.FOLDERS -> {
                    item {
                        RetroButton(
                            onClick = onBrowseFolder,
                            variant = RetroButtonVariant.Slate,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add Music Folder (SAF)", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (foldersMap.isEmpty()) {
                        item { LibraryEmptyPrompt("No local folders indexed.", onRescan, onBrowseFolder) }
                    } else {
                        items(foldersMap.entries.toList(), key = { it.key }) { (folder, folderTracks) ->
                            RetroPanel(
                                shadowOffset = 2.dp,
                                onClick = { onPlayTracks(folderTracks) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(colors.darkDeck, RoundedCornerShape(8.dp))
                                            .border(2.dp, colors.borderCharcoal, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.inverseText)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folder, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${folderTracks.size} audio file(s)", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                                    }
                                    RetroBadge(text = "PLAY", backgroundColor = colors.chassisBackground)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreatePlaylistDialog = false
            },
        )
    }
}

@Composable
private fun TrackGridTile(
    track: Track,
    showArtwork: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    RetroPanel(
        modifier = modifier,
        shadowOffset = 3.dp,
        contentPadding = PaddingValues(10.dp),
        onClick = onClick,
    ) {
        Column {
            if (showArtwork) {
                RetroArtwork(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            RetroBadge(text = track.sourceType.badgeLabel)
        }
    }
}

@Composable
private fun LibraryEmptyPrompt(
    message: String,
    onRescan: () -> Unit,
    onBrowseFolder: () -> Unit,
) {
    val colors = LocalRetroColors.current
    RetroPanel(shadowOffset = 3.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(message, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Scan your device audio library or choose a folder with MP3, FLAC, WAV, OGG, or M4A files.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroButton(onClick = onRescan, variant = RetroButtonVariant.PrimaryAccent, modifier = Modifier.weight(1f)) {
                    Text("Scan Device", style = MaterialTheme.typography.labelLarge)
                }
                RetroButton(onClick = onBrowseFolder, variant = RetroButtonVariant.Cream, modifier = Modifier.weight(1f)) {
                    Text("Pick Folder", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    val colors = LocalRetroColors.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.chassisBackground,
        titleContentColor = colors.primaryText,
        textContentColor = colors.primaryText,
        title = { Text("New Analog Playlist", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name, description) },
                enabled = name.isNotBlank(),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
