package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audiofx.AudioFxState
import com.example.core.model.RepeatModeOption
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.core.model.formatDuration
import com.example.playback.PlaybackUiState
import com.example.ui.components.RetroArtwork
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroButtonVariant
import com.example.ui.components.RetroContextualTopBar
import com.example.ui.components.RetroIconButton
import com.example.ui.components.RetroPanel
import com.example.ui.components.RetroSeekBar
import com.example.ui.components.RetroVuMeter
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle

@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    audioFx: AudioFxState,
    showArtwork: Boolean,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSetVolumeFraction: (Float) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenTrackMenu: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onRequestRecordAudioPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val track = playback.currentTrack

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = "NOW PLAYING",
            subtitle = "DECK A · ${audioFx.outputInfo.sampleRateLabel}",
            onBack = onCollapse,
            trailingAction = {
                RetroIconButton(
                    onClick = onOpenQueue,
                    contentDescription = stringResource(R.string.cd_queue),
                    modifier = Modifier.testTag("now_playing_queue_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            },
        )

        if (track == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                RetroPanel(shadowOffset = 4.dp, showScrews = true) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Tape Deck Idle", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Select any local song or authorized online track to load Deck A.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText,
                        )
                        RetroButton(onClick = onCollapse, variant = RetroButtonVariant.PrimaryAccent) {
                            Text("Browse Music", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!playback.errorMessage.isNullOrBlank()) {
                RetroPanel(
                    backgroundColor = colors.error.copy(alpha = 0.14f),
                    shadowOffset = 2.dp,
                ) {
                    Text(
                        text = playback.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                    )
                }
            }

            // Slate-Blue Receiver Bay
            RetroPanel(
                backgroundColor = colors.slateDeck,
                doubleBorder = true,
                showScrews = true,
                shadowOffset = 4.dp,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RetroBadge(
                            text = track.sourceType.badgeLabel,
                            backgroundColor = colors.chassisBackground,
                            showLedDot = true,
                            ledColor = if (playback.isPlaying) colors.accentOrange else colors.steelTrack,
                        )
                        RetroBadge(
                            text = if (track.bitrateKbps > 0) "${track.formatLabel} · ${track.bitrateKbps} KBPS" else track.formatLabel,
                            backgroundColor = colors.darkDeck,
                            textColor = colors.inverseText,
                        )
                    }

                    if (showArtwork) {
                        RetroArtwork(
                            artworkUri = track.artworkUri,
                            contentDescription = stringResource(R.string.cd_album_art),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            shape = RoundedCornerShape(10.dp),
                            borderWidth = 2.5.dp,
                        )
                    }

                    RetroVuMeter(
                        levels = audioFx.vuLevels,
                        statusText = if (audioFx.visualizerActive) "LIVE SPECTRUM" else "VU METER · ${audioFx.peakDbText}",
                        peakDbText = audioFx.peakDbText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !audioFx.hasRecordAudioPermission) {
                                onRequestRecordAudioPermission()
                            },
                    )
                    if (!audioFx.hasRecordAudioPermission) {
                        Text(
                            text = "Tap VU meter to enable live frequency bars (microphone permission)",
                            style = TabularMonoLabelStyle,
                            color = colors.primaryText.copy(alpha = 0.8f),
                        )
                    }
                }
            }

            // Track Metadata & Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accessibleOrange,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { onOpenArtist(track.artistId) },
                        )
                        Text("·", style = MaterialTheme.typography.titleMedium, color = colors.mutedText)
                        Text(
                            text = track.album,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { onOpenAlbum(track.albumId) },
                        )
                    }
                }

                RetroIconButton(
                    onClick = { onToggleFavorite(track.id) },
                    contentDescription = stringResource(R.string.cd_favorite),
                    variant = if (track.isFavorite) RetroButtonVariant.PrimaryAccent else RetroButtonVariant.Cream,
                    modifier = Modifier.testTag("now_playing_favorite_button"),
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Seek Bar & Tabular Timestamps
            RetroPanel(shadowOffset = 2.dp, contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RetroSeekBar(
                        progress = playback.progressFraction,
                        onSeek = onSeekFraction,
                        contentDescription = "Track playback progress",
                        enabled = playback.durationMs > 0L,
                        modifier = Modifier.testTag("now_playing_seekbar"),
                    )
                    val remaining = (playback.durationMs - playback.positionMs).coerceAtLeast(0L)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(formatDuration(playback.positionMs), style = TabularMonoLabelStyle, color = colors.primaryText)
                        Text("-${formatDuration(remaining)}", style = TabularMonoLabelStyle, color = colors.mutedText)
                        Text(formatDuration(playback.durationMs), style = TabularMonoLabelStyle, color = colors.primaryText)
                    }
                }
            }

            // Primary Mechanical Transport Deck
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RetroIconButton(
                    onClick = onToggleShuffle,
                    contentDescription = stringResource(R.string.cd_shuffle),
                    variant = if (playback.shuffleEnabled) RetroButtonVariant.DarkDeck else RetroButtonVariant.Cream,
                    size = 46.dp,
                    modifier = Modifier.testTag("now_playing_shuffle"),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
                }

                RetroIconButton(
                    onClick = onPrevious,
                    contentDescription = stringResource(R.string.cd_previous_track),
                    variant = RetroButtonVariant.Cream,
                    size = 54.dp,
                    modifier = Modifier.testTag("now_playing_prev"),
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = null, modifier = Modifier.size(28.dp))
                }

                RetroIconButton(
                    onClick = onTogglePlayPause,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    variant = RetroButtonVariant.PrimaryAccent,
                    size = 68.dp,
                    shadowOffset = 4.dp,
                    modifier = Modifier.testTag("now_playing_play_pause"),
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                    )
                }

                RetroIconButton(
                    onClick = onNext,
                    contentDescription = stringResource(R.string.cd_next_track),
                    variant = RetroButtonVariant.Cream,
                    size = 54.dp,
                    modifier = Modifier.testTag("now_playing_next"),
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(28.dp))
                }

                RetroIconButton(
                    onClick = onCycleRepeat,
                    contentDescription = stringResource(R.string.cd_repeat),
                    variant = if (playback.repeatMode != RepeatModeOption.OFF) RetroButtonVariant.DarkDeck else RetroButtonVariant.Cream,
                    size = 46.dp,
                    modifier = Modifier.testTag("now_playing_repeat"),
                ) {
                    Icon(
                        imageVector = if (playback.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Bottom Hardware Strip: System Media Volume + Output + EQ + Playlist/Download
            RetroPanel(shadowOffset = 3.dp, contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Media volume",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp),
                        )
                        RetroSeekBar(
                            progress = audioFx.mediaVolumeFraction,
                            onSeek = onSetVolumeFraction,
                            contentDescription = "System media volume",
                            activeColor = colors.darkDeck,
                            showKnobCap = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("now_playing_volume"),
                        )
                        RetroBadge(
                            text = "${(audioFx.mediaVolumeFraction * 100).toInt()}%",
                            backgroundColor = colors.chassisBackground,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RetroBadge(
                            text = audioFx.outputInfo.deviceName.uppercase(),
                            backgroundColor = if (audioFx.outputInfo.isExternalDacOrHeadset) colors.slateDeck else colors.chassisBackground,
                        )
                        if (playback.playbackSpeed != 1.0f) {
                            RetroBadge(text = "${playback.playbackSpeed}X")
                        }
                        Spacer(Modifier.weight(1f))

                        RetroButton(
                            onClick = onOpenEqualizer,
                            variant = if (audioFx.eqEnabled) RetroButtonVariant.DarkDeck else RetroButtonVariant.Ivory,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("now_playing_eq_button"),
                        ) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (audioFx.eqEnabled) "EQ ON" else "EQ", style = TabularMonoLabelStyle)
                        }

                        if (track.isDownloadable && track.sourceType == SourceType.AUTH_STREAM) {
                            RetroIconButton(
                                onClick = { onDownloadTrack(track) },
                                contentDescription = "Download track for offline playback",
                                variant = RetroButtonVariant.Slate,
                                size = 38.dp,
                                shadowOffset = 2.dp,
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }

                        RetroIconButton(
                            onClick = { onOpenTrackMenu(track) },
                            contentDescription = "Track options and playlists",
                            variant = RetroButtonVariant.Cream,
                            size = 38.dp,
                            shadowOffset = 2.dp,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QueueScreen(
    playback: PlaybackUiState,
    showArtwork: Boolean,
    onBack: () -> Unit,
    onJumpToIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onShuffleQueue: () -> Unit,
    onClearUpNext: () -> Unit,
    onSaveQueueAsPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = "PLAYBACK QUEUE",
            subtitle = "${playback.queue.size} TRACKS",
            onBack = onBack,
            trailingAction = {
                RetroButton(
                    onClick = onClearUpNext,
                    variant = RetroButtonVariant.Cream,
                    shadowOffset = 2.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    enabled = playback.queue.size > 1,
                    modifier = Modifier.testTag("queue_clear_button"),
                ) {
                    Text("Clear", style = TabularMonoLabelStyle)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RetroButton(
                        onClick = onShuffleQueue,
                        variant = RetroButtonVariant.Slate,
                        enabled = playback.queue.size - playback.currentIndex > 2,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("queue_shuffle_button"),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle Queue", style = MaterialTheme.typography.labelLarge)
                    }
                    RetroButton(
                        onClick = { showSaveDialog = true },
                        variant = RetroButtonVariant.Cream,
                        enabled = playback.queue.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("queue_save_playlist_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Playlist", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            val currentTrack = playback.currentTrack
            if (currentTrack != null) {
                item {
                    Text("NOW PLAYING", style = TabularMonoLabelStyle, color = colors.mutedText)
                    Spacer(Modifier.height(6.dp))
                    RetroPanel(
                        backgroundColor = colors.slateDeck,
                        doubleBorder = true,
                        shadowOffset = 3.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (showArtwork) {
                                RetroArtwork(currentTrack.artworkUri, currentTrack.title, Modifier.size(48.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(currentTrack.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${currentTrack.artist} · ${formatDuration(currentTrack.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.primaryText.copy(alpha = 0.85f),
                                )
                            }
                            Icon(Icons.Rounded.GraphicEq, contentDescription = "Currently playing", tint = colors.accentOrange)
                        }
                    }
                }
            }

            val upNextItems = playback.queue.mapIndexed { idx, t -> idx to t }.filter { it.first > playback.currentIndex }
            item {
                Text(
                    text = "UP NEXT (${upNextItems.size})",
                    style = TabularMonoLabelStyle,
                    color = colors.mutedText,
                )
            }

            if (upNextItems.isEmpty()) {
                item {
                    RetroPanel(shadowOffset = 2.dp) {
                        Text(
                            text = "No upcoming tracks queued. Add songs from your Library or Explore.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText,
                        )
                    }
                }
            } else {
                itemsIndexed(upNextItems, key = { _, pair -> "${pair.first}_${pair.second.id}" }) { listPos, (queueIdx, track) ->
                    RetroPanel(
                        shadowOffset = 2.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        onClick = { onJumpToIndex(queueIdx) },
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
                                Text(
                                    text = "${track.artist} · ${formatDuration(track.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedText,
                                    maxLines = 1,
                                )
                            }
                            IconButton(
                                onClick = { if (listPos > 0) onMoveItem(queueIdx, queueIdx - 1) },
                                enabled = listPos > 0,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                            }
                            IconButton(
                                onClick = { if (queueIdx < playback.queue.lastIndex) onMoveItem(queueIdx, queueIdx + 1) },
                                enabled = queueIdx < playback.queue.lastIndex,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                            }
                            IconButton(
                                onClick = { onRemoveItem(queueIdx) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_remove_item))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = colors.chassisBackground,
            title = { Text("Save Queue as Playlist", style = MaterialTheme.typography.headlineSmall) },
            text = {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            onSaveQueueAsPlaylist(playlistName)
                            playlistName = ""
                            showSaveDialog = false
                        }
                    },
                    enabled = playlistName.isNotBlank(),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }
}
