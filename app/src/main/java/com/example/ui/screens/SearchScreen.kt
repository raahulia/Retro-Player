package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.Artist
import com.example.core.model.Track
import com.example.playback.PlaybackUiState
import com.example.ui.SearchFilterCategory
import com.example.ui.SearchUiState
import com.example.ui.components.RetroArtwork
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroButtonVariant
import com.example.ui.components.RetroFilterChip
import com.example.ui.components.RetroPanel
import com.example.ui.components.RetroTrackRow
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    searchState: SearchUiState,
    searchHistory: List<String>,
    libraryArtists: List<Artist>,
    playback: PlaybackUiState,
    showArtwork: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onSelectCategory: (SearchFilterCategory) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val hasQuery = searchState.query.isNotBlank()
    val hasAnyResults = searchState.songs.isNotEmpty() ||
        searchState.albums.isNotEmpty() ||
        searchState.artists.isNotEmpty() ||
        searchState.playlists.isNotEmpty()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.primaryText,
                )
            }

            item {
                OutlinedTextField(
                    value = searchState.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input_field"),
                    placeholder = { Text("Songs, albums, artists, playlists...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (hasQuery) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("search_clear_button"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(searchState.query) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.creamPanel,
                        unfocusedContainerColor = colors.creamPanel,
                        focusedBorderColor = colors.accentOrange,
                        unfocusedBorderColor = colors.borderCharcoal,
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText,
                    ),
                )
            }

            if (!hasQuery) {
                if (searchHistory.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("RECENT SEARCHES", style = TabularMonoLabelStyle, color = colors.mutedText)
                            RetroButton(
                                onClick = onClearHistory,
                                variant = RetroButtonVariant.Cream,
                                shadowOffset = 2.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("CLEAR", style = TabularMonoLabelStyle, color = colors.accessibleOrange)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            searchHistory.forEach { term ->
                                RetroButton(
                                    onClick = { onSubmitQuery(term) },
                                    variant = RetroButtonVariant.Cream,
                                    shadowOffset = 2.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(term, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                if (libraryArtists.isNotEmpty()) {
                    item {
                        Text("FROM YOUR LIBRARY", style = TabularMonoLabelStyle, color = colors.mutedText)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            libraryArtists.take(8).forEach { artist ->
                                RetroButton(
                                    onClick = { onSubmitQuery(artist.name) },
                                    variant = RetroButtonVariant.Ivory,
                                    shadowOffset = 2.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(artist.name, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        RetroPanel(shadowOffset = 2.dp) {
                            Text(
                                text = "Search across your local library and any connected online music providers.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                            )
                        }
                    }
                }
            } else {
                // Filter chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SearchFilterCategory.entries) { cat ->
                            RetroFilterChip(
                                label = cat.label,
                                selected = searchState.category == cat,
                                onClick = { onSelectCategory(cat) },
                            )
                        }
                    }
                }

                if (searchState.isLoading) {
                    item {
                        RetroPanel(modifier = Modifier.fillMaxWidth(), shadowOffset = 2.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accentOrange)
                                Spacer(Modifier.width(10.dp))
                                Text("Searching tracks, albums & artists...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                } else if (!hasAnyResults) {
                    item {
                        RetroPanel(modifier = Modifier.fillMaxWidth(), shadowOffset = 3.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.SearchOff, contentDescription = null, modifier = Modifier.size(36.dp), tint = colors.mutedText)
                                Text("No matches for \"${searchState.query}\"", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Try another title, artist name, or connect an online provider in Settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedText,
                                )
                            }
                        }
                    }
                } else {
                    val cat = searchState.category

                    if ((cat == SearchFilterCategory.ALL || cat == SearchFilterCategory.SONGS) && searchState.songs.isNotEmpty()) {
                        item {
                            Text("SONGS (${searchState.songs.size})", style = TabularMonoLabelStyle, color = colors.mutedText)
                        }
                        items(searchState.songs.take(25), key = { "song_${it.id}" }) { track ->
                            RetroTrackRow(
                                track = track,
                                isActive = playback.currentTrack?.id == track.id,
                                showArtwork = showArtwork,
                                onClick = { onPlayTrack(track, searchState.songs) },
                                onMoreClick = { onTrackMoreClick(track) },
                            )
                        }
                    }

                    if ((cat == SearchFilterCategory.ALL || cat == SearchFilterCategory.ALBUMS) && searchState.albums.isNotEmpty()) {
                        item {
                            Text("ALBUMS (${searchState.albums.size})", style = TabularMonoLabelStyle, color = colors.mutedText)
                        }
                        items(searchState.albums.take(10), key = { "album_${it.id}" }) { album ->
                            RetroPanel(
                                shadowOffset = 2.dp,
                                contentPadding = PaddingValues(10.dp),
                                onClick = { onOpenAlbum(album.id) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (showArtwork) {
                                        RetroArtwork(album.artworkUri, album.title, Modifier.size(52.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(album.artist, style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 1)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                                }
                            }
                        }
                    }

                    if ((cat == SearchFilterCategory.ALL || cat == SearchFilterCategory.ARTISTS) && searchState.artists.isNotEmpty()) {
                        item {
                            Text("ARTISTS (${searchState.artists.size})", style = TabularMonoLabelStyle, color = colors.mutedText)
                        }
                        items(searchState.artists.take(10), key = { "artist_${it.id}" }) { artist ->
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
                                    RetroArtwork(artist.artworkUri, artist.name, Modifier.size(46.dp), shape = CircleShape)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("ARTIST", style = TabularMonoLabelStyle, color = colors.mutedText)
                                        Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                                }
                            }
                        }
                    }

                    if ((cat == SearchFilterCategory.ALL || cat == SearchFilterCategory.PLAYLISTS) && searchState.playlists.isNotEmpty()) {
                        item {
                            Text("PLAYLISTS (${searchState.playlists.size})", style = TabularMonoLabelStyle, color = colors.mutedText)
                        }
                        items(searchState.playlists, key = { "pl_${it.id}" }) { pl ->
                            RetroPanel(
                                backgroundColor = colors.slateDeck,
                                shadowOffset = 2.dp,
                                contentPadding = PaddingValues(12.dp),
                                onClick = { onOpenPlaylist(pl.id) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("PLAYLIST · ${pl.trackCount} TRACKS", style = TabularMonoLabelStyle)
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
