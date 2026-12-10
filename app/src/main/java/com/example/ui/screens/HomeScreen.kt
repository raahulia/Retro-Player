package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.Playlist
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.core.model.formatDuration
import com.example.core.model.formatTotalHoursMinutes
import com.example.onlineproviders.ProviderConnectionState
import com.example.onlineproviders.ProviderStatus
import com.example.playback.PlaybackUiState
import com.example.ui.components.RetroArtwork
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroButtonVariant
import com.example.ui.components.RetroPanel
import com.example.ui.components.RetroTrackRow
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle
import java.util.Calendar

@Composable
fun HomeScreen(
    availableTracks: List<Track>,
    recentlyPlayed: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<Playlist>,
    playback: PlaybackUiState,
    eqEnabled: Boolean,
    showArtwork: Boolean,
    providerStatuses: List<ProviderStatus>,
    hasAudioPermission: Boolean,
    onRequestScanPermission: () -> Unit,
    onImportFiles: () -> Unit,
    onBrowseFolder: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayTracks: (List<Track>) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night Session"
        }
    }

    val localCount = remember(availableTracks) {
        availableTracks.count { it.sourceType == SourceType.LOCAL || it.sourceType == SourceType.DOWNLOADED }
    }
    val linkedProviders = remember(providerStatuses) {
        providerStatuses.count { it.connectionState == ProviderConnectionState.CONNECTED }
    }

    val featuredTrack = playback.currentTrack ?: recentlyPlayed.firstOrNull() ?: availableTracks.firstOrNull()
    val featuredAlbum = albums.firstOrNull { it.id == featuredTrack?.albumId } ?: albums.firstOrNull()

    val madeForYou = remember(availableTracks, recentlyPlayed) {
        val favGenres = availableTracks.filter { it.isFavorite || it.playCount > 0 }
            .mapNotNull { it.genre.takeIf(String::isNotBlank) }
            .toSet()
        val matched = if (favGenres.isNotEmpty()) {
            availableTracks.filter { it.genre in favGenres }
        } else {
            availableTracks.sortedByDescending { it.playCount + if (it.isFavorite) 5 else 0 }
        }
        matched.take(6)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (playback.isPlaying) "DECK 01 · ACTIVE" else "DECK 01 · READY",
                            style = TabularMonoLabelStyle,
                            color = colors.mutedText,
                        )
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    RetroButton(
                        onClick = onOpenEqualizer,
                        variant = if (eqEnabled) RetroButtonVariant.DarkDeck else RetroButtonVariant.Cream,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("home_eq_badge"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (eqEnabled) colors.accentOrange else colors.steelTrack,
                                    CircleShape,
                                ),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (eqEnabled) "EQ ON" else "EQ OFF",
                            style = TabularMonoLabelStyle,
                        )
                    }
                }
            }

            if (availableTracks.isEmpty()) {
                item {
                    EmptyDeckOnboardingCard(
                        hasAudioPermission = hasAudioPermission,
                        onRequestScan = onRequestScanPermission,
                        onImportFiles = onImportFiles,
                        onBrowseFolder = onBrowseFolder,
                        onExploreOnline = onOpenExplore,
                    )
                }
            } else {
                // Featured Slate-Blue Audio Deck Panel
                if (featuredTrack != null) {
                    item {
                        RetroPanel(
                            backgroundColor = colors.slateDeck,
                            doubleBorder = true,
                            showScrews = true,
                            shadowOffset = 4.dp,
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .background(colors.primaryText, CircleShape),
                                        )
                                        Text(
                                            text = if (playback.currentTrack != null) "ACTIVE DECK · TAPE A" else "FEATURED SESSION · TAPE A",
                                            style = TabularMonoLabelStyle,
                                            color = colors.primaryText,
                                        )
                                    }
                                    RetroBadge(
                                        text = featuredTrack.formatLabel,
                                        backgroundColor = colors.darkDeck,
                                        textColor = colors.inverseText,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (showArtwork) {
                                        RetroArtwork(
                                            artworkUri = featuredAlbum?.artworkUri ?: featuredTrack.artworkUri,
                                            contentDescription = featuredTrack.title,
                                            modifier = Modifier.size(96.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = featuredAlbum?.title ?: featuredTrack.title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = colors.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = featuredTrack.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val metaText = if (featuredAlbum != null && featuredAlbum.trackCount > 1) {
                                            "${featuredAlbum.trackCount} TRACKS · ${formatDuration(featuredAlbum.totalDurationMs)}"
                                        } else {
                                            "${featuredTrack.sourceType.badgeLabel} · ${formatDuration(featuredTrack.durationMs)}"
                                        }
                                        Text(
                                            text = metaText,
                                            style = TabularMonoLabelStyle,
                                            color = colors.primaryText.copy(alpha = 0.85f),
                                            modifier = Modifier.padding(top = 4.dp),
                                        )

                                        Row(
                                            modifier = Modifier.padding(top = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            RetroButton(
                                                onClick = {
                                                    if (playback.currentTrack != null) {
                                                        onOpenNowPlaying()
                                                    } else {
                                                        onPlayTrack(featuredTrack, availableTracks)
                                                    }
                                                },
                                                variant = RetroButtonVariant.PrimaryAccent,
                                                shadowOffset = 2.dp,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("home_featured_play"),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (playback.currentTrack != null) "Open Deck" else "Play",
                                                    style = MaterialTheme.typography.labelLarge,
                                                )
                                            }

                                            if (featuredAlbum != null) {
                                                RetroButton(
                                                    onClick = { onOpenAlbum(featuredAlbum.id) },
                                                    variant = RetroButtonVariant.Cream,
                                                    shadowOffset = 2.dp,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier.testTag("home_featured_inspect"),
                                                ) {
                                                    Text("Inspect", style = MaterialTheme.typography.labelLarge)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Shortcuts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RetroPanel(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_local"),
                        shadowOffset = 3.dp,
                        onClick = onOpenLibrary,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(colors.darkDeck, RoundedCornerShape(8.dp))
                                    .border(2.dp, colors.borderCharcoal, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.SdStorage, contentDescription = null, tint = colors.inverseText)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Local Files", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(
                                    text = "$localCount TRACKS",
                                    style = TabularMonoLabelStyle,
                                    color = colors.mutedText,
                                )
                            }
                        }
                    }

                    RetroPanel(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shortcut_providers"),
                        shadowOffset = 3.dp,
                        onClick = onOpenProviders,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(colors.slateDeck, RoundedCornerShape(8.dp))
                                    .border(2.dp, colors.borderCharcoal, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Podcasts, contentDescription = null, tint = colors.primaryText)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Providers", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(
                                    text = "$linkedProviders LINKED",
                                    style = TabularMonoLabelStyle,
                                    color = colors.mutedText,
                                )
                            }
                        }
                    }
                }
            }

            // Continue Listening / Albums
            if (albums.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Continue Listening",
                        actionLabel = "VIEW ALL",
                        onAction = onOpenLibrary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        albums.take(2).forEach { album ->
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
                                    Text(
                                        text = album.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = album.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    RetroBadge(
                                        text = "${album.trackCount} TRACKS",
                                        backgroundColor = colors.chassisBackground,
                                    )
                                }
                            }
                        }
                        if (albums.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Recently Played
            if (recentlyPlayed.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recently Played",
                        trailingBadge = "HISTORY",
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentlyPlayed.take(4).forEach { track ->
                            RetroTrackRow(
                                track = track,
                                isActive = playback.currentTrack?.id == track.id,
                                showArtwork = showArtwork,
                                onClick = { onPlayTrack(track, recentlyPlayed) },
                                onMoreClick = { onTrackMoreClick(track) },
                            )
                        }
                    }
                }
            }

            // Made for You
            if (madeForYou.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Made for You",
                        actionLabel = "PLAY MIX",
                        onAction = { onPlayTracks(madeForYou) },
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        madeForYou.take(4).forEach { track ->
                            RetroTrackRow(
                                track = track,
                                isActive = playback.currentTrack?.id == track.id,
                                showArtwork = showArtwork,
                                onClick = { onPlayTrack(track, madeForYou) },
                                onMoreClick = { onTrackMoreClick(track) },
                            )
                        }
                    }
                }
            }

            // Favorite Playlists
            if (playlists.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Your Playlists",
                        actionLabel = "LIBRARY",
                        onAction = onOpenLibrary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        playlists.take(2).forEachIndexed { idx, playlist ->
                            val isDarkCard = idx == 0
                            RetroPanel(
                                modifier = Modifier.weight(1f),
                                backgroundColor = if (isDarkCard) colors.darkDeck else colors.creamPanel,
                                shadowOffset = 3.dp,
                                onClick = { onOpenPlaylist(playlist.id) },
                            ) {
                                Column {
                                    Text(
                                        text = "${playlist.trackCount} TRACKS",
                                        style = TabularMonoLabelStyle,
                                        color = if (isDarkCard) colors.steelTrack else colors.mutedText,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isDarkCard) colors.inverseText else colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${formatTotalHoursMinutes(playlist.totalDurationMs)} · Offline",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDarkCard) colors.steelTrack else colors.mutedText,
                                    )
                                }
                            }
                        }
                        if (playlists.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Recommended Artists
            if (artists.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Artists in Library",
                        actionLabel = "EXPLORE",
                        onAction = onOpenExplore,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        artists.take(2).forEach { artist ->
                            RetroPanel(
                                modifier = Modifier.weight(1f),
                                shadowOffset = 2.dp,
                                contentPadding = PaddingValues(10.dp),
                                onClick = { onOpenArtist(artist.id) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    RetroArtwork(
                                        artworkUri = artist.artworkUri,
                                        contentDescription = artist.name,
                                        modifier = Modifier.size(44.dp),
                                        shape = CircleShape,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artist.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${artist.trackCount} tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedText,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        if (artists.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Recently Added
            if (availableTracks.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recently Added",
                        trailingBadge = "${availableTracks.size} TOTAL",
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableTracks.take(5).forEach { track ->
                            RetroTrackRow(
                                track = track,
                                isActive = playback.currentTrack?.id == track.id,
                                showArtwork = showArtwork,
                                onClick = { onPlayTrack(track, availableTracks) },
                                onMoreClick = { onTrackMoreClick(track) },
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun EmptyDeckOnboardingCard(
    hasAudioPermission: Boolean,
    onRequestScan: () -> Unit,
    onImportFiles: () -> Unit,
    onBrowseFolder: () -> Unit,
    onExploreOnline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    RetroPanel(
        modifier = modifier.fillMaxWidth(),
        shadowOffset = 4.dp,
        cornerRadius = 14.dp,
        showScrews = true,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.chassisBackground)
                    .border(2.dp, colors.borderCharcoal, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vintage_cassette_deck),
                    contentDescription = "Vintage analog cassette deck",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.height(14.dp))
            RetroBadge(
                text = stringResource(R.string.empty_deck_badge),
                backgroundColor = colors.slateDeck,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.empty_deck_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primaryText,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_deck_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText,
            )
            Spacer(Modifier.height(16.dp))

            RetroButton(
                onClick = onRequestScan,
                variant = RetroButtonVariant.PrimaryAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_scan_device_button"),
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (hasAudioPermission) "Rescan Device Music" else stringResource(R.string.action_scan_device),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RetroButton(
                    onClick = onImportFiles,
                    variant = RetroButtonVariant.Ivory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_import_files_button"),
                ) {
                    Text(stringResource(R.string.action_import_files), style = MaterialTheme.typography.labelMedium)
                }
                RetroButton(
                    onClick = onBrowseFolder,
                    variant = RetroButtonVariant.Cream,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_browse_folder_button"),
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Folder", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(Modifier.height(8.dp))
            RetroButton(
                onClick = onExploreOnline,
                variant = RetroButtonVariant.Slate,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_explore_online_button"),
            ) {
                Icon(Icons.Rounded.Podcasts, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_explore_online), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    trailingBadge: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalRetroColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.primaryText,
        )
        when {
            actionLabel != null && onAction != null -> {
                RetroButton(
                    onClick = onAction,
                    variant = RetroButtonVariant.Cream,
                    shadowOffset = 2.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(actionLabel, style = TabularMonoLabelStyle)
                }
            }
            trailingBadge != null -> {
                Text(
                    text = trailingBadge,
                    style = TabularMonoLabelStyle,
                    color = colors.mutedText,
                )
            }
        }
    }
}
