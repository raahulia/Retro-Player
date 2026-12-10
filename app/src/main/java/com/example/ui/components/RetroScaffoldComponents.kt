package com.example.ui.components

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.Playlist
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.core.model.formatBytes
import com.example.core.model.formatDuration
import com.example.playback.PlaybackUiState
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle

enum class MainNavDestination(
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String,
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, "nav_home"),
    EXPLORE(R.string.nav_explore, Icons.Rounded.Explore, "nav_explore"),
    SEARCH(R.string.nav_search, Icons.Rounded.Search, "nav_search"),
    LIBRARY(R.string.nav_library, Icons.Rounded.LibraryMusic, "nav_library"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, "nav_settings"),
}

@Composable
fun RetroMainTopBar(
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    offlineMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.chassisBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(colors.accentOrange, CircleShape)
                        .border(1.5.dp, colors.borderCharcoal, CircleShape),
                )
                Text(
                    text = stringResource(R.string.brand_header),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.primaryText,
                )
                if (offlineMode) {
                    RetroBadge(
                        text = "OFFLINE",
                        backgroundColor = colors.slateDeck,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroIconButton(
                    onClick = onOpenDownloads,
                    contentDescription = stringResource(R.string.cd_downloads),
                    modifier = Modifier.testTag("topbar_downloads_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OfflinePin,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
                RetroIconButton(
                    onClick = onOpenSettings,
                    contentDescription = stringResource(R.string.cd_settings),
                    modifier = Modifier.testTag("topbar_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 2.dp, color = colors.borderCharcoal)
    }
}

@Composable
fun RetroContextualTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: @Composable (() -> Unit)? = null,
) {
    val colors = LocalRetroColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.chassisBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RetroIconButton(
                onClick = onBack,
                contentDescription = stringResource(R.string.cd_back),
                modifier = Modifier.testTag("back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TabularMonoLabelStyle,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (trailingAction != null) {
                trailingAction()
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }
        HorizontalDivider(thickness = 2.dp, color = colors.borderCharcoal)
    }
}

@Composable
fun RetroMiniPlayer(
    playback: PlaybackUiState,
    showArtwork: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playback.currentTrack ?: return
    val colors = LocalRetroColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.darkDeck)
            .border(width = 2.dp, color = colors.borderCharcoal),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(colors.recessedBay),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(playback.progressFraction)
                    .fillMaxHeight()
                    .background(colors.accentOrange),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenNowPlaying)
                .testTag("mini_player_bar")
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showArtwork) {
                RetroArtwork(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(6.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inverseText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.artist} · ${if (playback.isBuffering) "Buffering..." else track.sourceType.badgeLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.steelTrack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            RetroIconButton(
                onClick = onTogglePlayPause,
                contentDescription = stringResource(R.string.cd_play_pause),
                variant = RetroButtonVariant.PrimaryAccent,
                size = 40.dp,
                modifier = Modifier.testTag("mini_player_play_pause"),
            ) {
                Icon(
                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }

            RetroIconButton(
                onClick = onNext,
                contentDescription = stringResource(R.string.cd_next_track),
                variant = RetroButtonVariant.Cream,
                size = 40.dp,
                modifier = Modifier.testTag("mini_player_next"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun RetroBottomNavBar(
    currentDestination: MainNavDestination,
    onSelect: (MainNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.creamPanel)
            .border(width = 2.dp, color = colors.borderCharcoal)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MainNavDestination.entries.forEach { dest ->
            val selected = dest == currentDestination
            val bg = if (selected) colors.darkDeck else colors.chassisBackground
            val fg = if (selected) colors.inverseText else colors.primaryText
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(dest) }
                    .testTag(dest.tag),
                shape = RoundedCornerShape(8.dp),
                color = bg,
                contentColor = fg,
                border = BorderStroke(2.dp, colors.borderCharcoal),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = stringResource(dest.labelRes),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(dest.labelRes),
                        style = TabularMonoLabelStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun RetroSideNavRail(
    currentDestination: MainNavDestination,
    onSelect: (MainNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    Column(
        modifier = modifier
            .width(96.dp)
            .fillMaxHeight()
            .background(colors.creamPanel)
            .border(width = 2.dp, color = colors.borderCharcoal)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MainNavDestination.entries.forEach { dest ->
            val selected = dest == currentDestination
            val bg = if (selected) colors.darkDeck else colors.chassisBackground
            val fg = if (selected) colors.inverseText else colors.primaryText
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(dest) }
                    .testTag("${dest.tag}_rail"),
                shape = RoundedCornerShape(8.dp),
                color = bg,
                contentColor = fg,
                border = BorderStroke(2.dp, colors.borderCharcoal),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = stringResource(dest.labelRes),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(dest.labelRes),
                        style = TabularMonoLabelStyle,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun RetroTrackRow(
    track: Track,
    isActive: Boolean,
    showArtwork: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    RetroPanel(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = if (isActive) colors.slateDeck else colors.creamPanel,
        shadowOffset = if (isActive) 3.dp else 2.dp,
        cornerRadius = 10.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showArtwork) {
                RetroArtwork(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(6.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.artist} · ${formatDuration(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isActive) colors.primaryText.copy(alpha = 0.85f) else colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            RetroBadge(
                text = track.sourceType.badgeLabel,
                backgroundColor = when (track.sourceType) {
                    SourceType.LOCAL -> colors.chassisBackground
                    SourceType.DOWNLOADED -> colors.success
                    SourceType.AUTH_STREAM -> colors.slateDeck
                },
                textColor = if (track.sourceType == SourceType.DOWNLOADED) colors.inverseText else colors.primaryText,
            )

            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = colors.primaryText,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: Track,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onCreatePlaylistWithTrack: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onDownloadTrack: () -> Unit,
    onShowDetails: () -> Unit,
) {
    val colors = LocalRetroColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.chassisBackground,
        contentColor = colors.primaryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                RetroArtwork(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    modifier = Modifier.size(52.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${track.artist} · ${track.album}", style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 1)
                }
            }

            HorizontalDivider(color = colors.borderCharcoal)

            SheetOptionRow(Icons.Rounded.QueuePlayNext, "Play Next") { onPlayNext(); onDismiss() }
            SheetOptionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to Queue") { onAddToQueue(); onDismiss() }
            SheetOptionRow(
                if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
            ) { onToggleFavorite(); onDismiss() }
            SheetOptionRow(Icons.Rounded.Album, "Go to Album") { onGoToAlbum(); onDismiss() }
            SheetOptionRow(Icons.Rounded.Person, "Go to Artist") { onGoToArtist(); onDismiss() }
            if (track.isDownloadable && track.sourceType == SourceType.AUTH_STREAM) {
                SheetOptionRow(Icons.Rounded.Download, "Download for Offline") { onDownloadTrack(); onDismiss() }
            }
            SheetOptionRow(Icons.Rounded.Info, "Audio File Details") { onShowDetails(); onDismiss() }

            HorizontalDivider(color = colors.borderCharcoal, modifier = Modifier.padding(vertical = 4.dp))
            Text("ADD TO PLAYLIST", style = TabularMonoLabelStyle, color = colors.mutedText)
            SheetOptionRow(Icons.Rounded.Add, "Create New Playlist") { onCreatePlaylistWithTrack(); onDismiss() }
            playlists.take(5).forEach { pl ->
                SheetOptionRow(Icons.Rounded.PlaylistAdd, pl.name) {
                    onAddToPlaylist(pl.id)
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
fun SongDetailsDialog(
    track: Track,
    onDismiss: () -> Unit,
) {
    val colors = LocalRetroColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.chassisBackground,
        titleContentColor = colors.primaryText,
        textContentColor = colors.primaryText,
        title = { Text("Track Technical Info", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailLine("Title", track.title)
                DetailLine("Artist", track.artist)
                DetailLine("Album", track.album)
                DetailLine("Source", track.sourceType.badgeLabel)
                DetailLine("Format", track.formatLabel)
                DetailLine("Duration", formatDuration(track.durationMs))
                if (track.bitrateKbps > 0) DetailLine("Bitrate", "${track.bitrateKbps} kbps")
                if (track.sizeBytes > 0L) DetailLine("File Size", formatBytes(track.sizeBytes))
                if (track.folderPath.isNotBlank()) DetailLine("Folder", track.folderPath)
                if (!track.licenseInfo.isNullOrBlank()) DetailLine("License", track.licenseInfo)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    val colors = LocalRetroColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label.uppercase(), style = TabularMonoLabelStyle, color = colors.mutedText)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
