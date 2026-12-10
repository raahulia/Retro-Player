package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.Track
import com.example.onlineproviders.OnlineCatalogState
import com.example.playback.PlaybackUiState
import com.example.ui.components.RetroArtwork
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroButtonVariant
import com.example.ui.components.RetroFilterChip
import com.example.ui.components.RetroPanel
import com.example.ui.components.RetroTrackRow
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle

private val EXPLORE_GENRES = listOf("All", "Ambient", "Electronic", "Jazz", "Folk", "Rock", "Indie")

@Composable
fun ExploreScreen(
    catalogState: OnlineCatalogState,
    playback: PlaybackUiState,
    showArtwork: Boolean,
    offlineMode: Boolean,
    onRefreshExplore: (String) -> Unit,
    onOpenProviders: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenOnlinePlaylist: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current

    LaunchedEffect(offlineMode) {
        onRefreshExplore(catalogState.selectedGenre)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TUNER · AUTHORIZED CATALOG",
                            style = TabularMonoLabelStyle,
                            color = colors.mutedText,
                        )
                        Text(
                            text = "Explore Music",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.primaryText,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetroButton(
                            onClick = { onRefreshExplore(catalogState.selectedGenre) },
                            variant = RetroButtonVariant.Cream,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh catalog", modifier = Modifier.size(18.dp))
                        }
                        RetroButton(
                            onClick = onOpenProviders,
                            variant = RetroButtonVariant.Slate,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("explore_providers_button"),
                        ) {
                            Text("PROVIDERS", style = TabularMonoLabelStyle)
                        }
                    }
                }
            }

            // Source Legend
            item {
                RetroPanel(
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RetroBadge(text = "LOCAL", backgroundColor = colors.chassisBackground)
                        Text("On device", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                        Text("|", color = colors.steelTrack)
                        RetroBadge(text = "AUTH STREAM", backgroundColor = colors.slateDeck)
                        Text("Licensed provider", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                    }
                }
            }

            // Genre Filter Chips
            item {
                Text("Categories & Genres", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EXPLORE_GENRES) { genre ->
                        RetroFilterChip(
                            label = genre,
                            selected = catalogState.selectedGenre == genre,
                            onClick = { onRefreshExplore(genre) },
                        )
                    }
                }
            }

            if (catalogState.isLoading) {
                item {
                    RetroPanel(modifier = Modifier.fillMaxWidth(), shadowOffset = 3.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = colors.accentOrange)
                            Spacer(Modifier.width(12.dp))
                            Text("Tuning authorized music catalog...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (catalogState.requiresProviderSetup || offlineMode) {
                item {
                    RetroPanel(
                        backgroundColor = colors.slateDeck,
                        doubleBorder = true,
                        showScrews = true,
                        shadowOffset = 4.dp,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Podcasts, contentDescription = null, tint = colors.primaryText)
                                Text(
                                    text = if (offlineMode) "Offline Mode Active" else "Connect an Authorized Music Provider",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colors.primaryText,
                                )
                            }
                            Text(
                                text = if (offlineMode) {
                                    "Online streaming discovery is paused while Offline Mode is turned on. Disable Offline Mode in Settings to browse connected providers."
                                } else {
                                    "Retro Player never uses fabricated catalogs or unverified streams. Connect an official Jamendo Client ID for Creative Commons streaming & downloads, or configure Spotify / Apple Music adapters."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.primaryText,
                            )
                            RetroButton(
                                onClick = onOpenProviders,
                                variant = RetroButtonVariant.PrimaryAccent,
                                modifier = Modifier.testTag("explore_setup_providers_cta"),
                            ) {
                                Text("Configure Providers", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (!catalogState.errorMessage.isNullOrBlank()) {
                item {
                    RetroPanel(backgroundColor = colors.creamPanel, shadowOffset = 2.dp) {
                        Text(
                            text = catalogState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.error,
                        )
                    }
                }
            }

            // Featured Albums
            if (catalogState.featuredAlbums.isNotEmpty()) {
                item {
                    Text("Featured Albums", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(catalogState.featuredAlbums.take(10), key = { it.id }) { album ->
                            RetroPanel(
                                modifier = Modifier.width(164.dp),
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
                                    Text(album.artist, style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(6.dp))
                                    RetroBadge(text = "AUTH STREAM", backgroundColor = colors.slateDeck)
                                }
                            }
                        }
                    }
                }
            }

            // Curated Playlists
            if (catalogState.curatedPlaylists.isNotEmpty()) {
                item {
                    Text("Curated Playlists", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        catalogState.curatedPlaylists.take(4).forEach { pl ->
                            RetroPanel(
                                backgroundColor = colors.darkDeck,
                                shadowOffset = 3.dp,
                                onClick = { onOpenOnlinePlaylist(pl.id) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("CURATED · AUTH STREAM", style = TabularMonoLabelStyle, color = colors.steelTrack)
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, color = colors.inverseText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(pl.description, style = MaterialTheme.typography.bodySmall, color = colors.steelTrack, maxLines = 1)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.accentOrange)
                                }
                            }
                        }
                    }
                }
            }

            // Popular Artists
            if (catalogState.popularArtists.isNotEmpty()) {
                item {
                    Text("Popular Independent Artists", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(catalogState.popularArtists.take(10), key = { it.id }) { artist ->
                            RetroPanel(
                                modifier = Modifier.width(180.dp),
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
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recommended Tracks
            if (catalogState.recommendedTracks.isNotEmpty()) {
                item {
                    Text("Recommended Tracks", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                }
                items(catalogState.recommendedTracks, key = { it.id }) { track ->
                    RetroTrackRow(
                        track = track,
                        isActive = playback.currentTrack?.id == track.id,
                        showArtwork = showArtwork,
                        onClick = { onPlayTrack(track, catalogState.recommendedTracks) },
                        onMoreClick = { onTrackMoreClick(track) },
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
