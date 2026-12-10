package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audiofx.AudioFxState
import com.example.audiofx.RetroAudioEffectsEngine
import com.example.core.model.DownloadRecord
import com.example.core.model.DownloadStatus
import com.example.core.model.Track
import com.example.core.model.formatBytes
import com.example.downloads.StorageMetrics
import com.example.ui.components.RetroArtwork
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroButtonVariant
import com.example.ui.components.RetroContextualTopBar
import com.example.ui.components.RetroEqCurveCanvas
import com.example.ui.components.RetroFilterChip
import com.example.ui.components.RetroIconButton
import com.example.ui.components.RetroPanel
import com.example.ui.components.RetroRotaryKnob
import com.example.ui.components.RetroToggleSwitch
import com.example.ui.components.RetroVerticalFader
import com.example.ui.components.RetroVuMeter
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    audioFx: AudioFxState,
    playbackSpeed: Float,
    visualizerRequested: Boolean,
    onBack: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onBandLevelChange: (Int, Float) -> Unit,
    onResetEq: () -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onVirtualizerChange: (Float) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onToggleVisualizer: (Boolean) -> Unit,
    onRequestRecordPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    var presetMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = "EQUALIZER & FX",
            subtitle = if (audioFx.eqSupported) "SESSION ${audioFx.audioSessionId} · HARDWARE DSP" else "PREAMP / DSP",
            onBack = onBack,
            trailingAction = {
                RetroIconButton(
                    onClick = onResetEq,
                    contentDescription = "Reset equalizer to flat",
                    modifier = Modifier.testTag("eq_reset_button"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(20.dp))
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
            // Master Power & Preset Bar
            item {
                RetroPanel(
                    backgroundColor = colors.slateDeck,
                    doubleBorder = true,
                    showScrews = true,
                    shadowOffset = 4.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("ANALOG EQ ENGINE", style = TabularMonoLabelStyle, color = colors.primaryText)
                                Text(
                                    text = if (audioFx.eqEnabled) "Active on Playback" else "Bypassed (Flat Signal)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText,
                                )
                            }
                            RetroToggleSwitch(
                                checked = audioFx.eqEnabled,
                                onCheckedChange = onToggleEq,
                                label = "Equalizer power",
                                modifier = Modifier.testTag("eq_power_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                RetroButton(
                                    onClick = { presetMenuExpanded = true },
                                    variant = RetroButtonVariant.Cream,
                                    shadowOffset = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("eq_preset_dropdown"),
                                ) {
                                    Text(
                                        text = "PRESET: ${audioFx.selectedPreset.uppercase()}",
                                        style = TabularMonoLabelStyle,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                }
                                DropdownMenu(
                                    expanded = presetMenuExpanded,
                                    onDismissRequest = { presetMenuExpanded = false },
                                ) {
                                    RetroAudioEffectsEngine.BUILT_IN_PRESETS.forEach { preset ->
                                        DropdownMenuItem(
                                            text = { Text(preset.name) },
                                            onClick = {
                                                onSelectPreset(preset.name)
                                                presetMenuExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .background(colors.recessedBay, RoundedCornerShape(8.dp))
                                .border(2.dp, colors.borderCharcoal, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                        ) {
                            RetroEqCurveCanvas(
                                bandLevelsDb = audioFx.bandLevelsDb,
                                minDb = audioFx.minBandDb,
                                maxDb = audioFx.maxBandDb,
                                enabled = audioFx.eqEnabled,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }

            // 5-Band Mechanical Faders
            item {
                RetroPanel(shadowOffset = 3.dp, contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("5-BAND GRAPHIC EQUALIZER", style = TabularMonoLabelStyle, color = colors.mutedText)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            audioFx.bandLevelsDb.forEachIndexed { idx, db ->
                                val label = audioFx.bandFreqLabels.getOrElse(idx) { "B${idx + 1}" }
                                RetroVerticalFader(
                                    bandLabel = label,
                                    valueDb = db,
                                    minDb = audioFx.minBandDb,
                                    maxDb = audioFx.maxBandDb,
                                    onValueChange = { onBandLevelChange(idx, it) },
                                    enabled = audioFx.eqEnabled,
                                )
                            }
                        }
                        if (!audioFx.eqSupported) {
                            Text(
                                text = "Start playing a track to attach the Android hardware Equalizer to the active audio session.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                            )
                        }
                    }
                }
            }

            // Rotary Knobs: Bass Boost, Virtualizer, Channel Balance
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RetroRotaryKnob(
                        label = "BASS BOOST",
                        valueText = if (audioFx.bassBoostSupported || audioFx.audioSessionId == 0) {
                            "${(audioFx.bassBoostStrength * 100).roundToInt()}%"
                        } else {
                            "N/A"
                        },
                        fraction = audioFx.bassBoostStrength,
                        onFractionChange = onBassBoostChange,
                        enabled = audioFx.eqEnabled && (audioFx.bassBoostSupported || audioFx.audioSessionId == 0),
                        accentActive = audioFx.bassBoostStrength > 0.05f,
                        modifier = Modifier.weight(1f),
                    )
                    RetroRotaryKnob(
                        label = "SPATIAL",
                        valueText = if (audioFx.virtualizerSupported || audioFx.audioSessionId == 0) {
                            "${(audioFx.virtualizerStrength * 100).roundToInt()}%"
                        } else {
                            "N/A"
                        },
                        fraction = audioFx.virtualizerStrength,
                        onFractionChange = onVirtualizerChange,
                        enabled = audioFx.eqEnabled && (audioFx.virtualizerSupported || audioFx.audioSessionId == 0),
                        accentActive = audioFx.virtualizerStrength > 0.05f,
                        modifier = Modifier.weight(1f),
                    )
                    val balanceText = when {
                        audioFx.channelBalance < -0.05f -> "L ${(-audioFx.channelBalance * 100).roundToInt()}"
                        audioFx.channelBalance > 0.05f -> "R ${(audioFx.channelBalance * 100).roundToInt()}"
                        else -> "CENTER"
                    }
                    RetroRotaryKnob(
                        label = "BALANCE",
                        valueText = balanceText,
                        fraction = (audioFx.channelBalance + 1f) / 2f,
                        onFractionChange = { frac -> onBalanceChange((frac * 2f) - 1f) },
                        enabled = true,
                        accentActive = kotlin.math.abs(audioFx.channelBalance) > 0.05f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Playback Speed Control
            item {
                val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                RetroPanel(shadowOffset = 2.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TAPE SPEED / TEMPO", style = TabularMonoLabelStyle, color = colors.mutedText)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(speeds) { speed ->
                                RetroFilterChip(
                                    label = "${speed}x",
                                    selected = kotlin.math.abs(playbackSpeed - speed) < 0.05f,
                                    onClick = { onPlaybackSpeedChange(speed) },
                                )
                            }
                        }
                    }
                }
            }

            // Live Audio Spectrum (Real Android Visualizer gated by RECORD_AUDIO)
            item {
                RetroPanel(shadowOffset = 3.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("LIVE AUDIO SPECTRUM", style = TabularMonoLabelStyle, color = colors.mutedText)
                                Text(
                                    text = if (audioFx.hasRecordAudioPermission) "Hardware FFT Visualizer" else "Permission Required for Live FFT",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            if (audioFx.hasRecordAudioPermission) {
                                RetroToggleSwitch(
                                    checked = visualizerRequested,
                                    onCheckedChange = onToggleVisualizer,
                                    label = "Live spectrum visualizer",
                                )
                            } else {
                                RetroButton(
                                    onClick = onRequestRecordPermission,
                                    variant = RetroButtonVariant.Slate,
                                    shadowOffset = 2.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text("Enable Meter", style = TabularMonoLabelStyle)
                                }
                            }
                        }

                        RetroVuMeter(
                            levels = audioFx.vuLevels,
                            statusText = if (audioFx.visualizerActive) "FFT ACTIVE" else "VU MONITOR",
                            peakDbText = audioFx.peakDbText,
                        )
                    }
                }
            }

            // Output Device & Capabilities Diagnostics
            item {
                RetroPanel(shadowOffset = 2.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("OUTPUT SIGNAL DIAGNOSTICS", style = TabularMonoLabelStyle, color = colors.mutedText)
                        Text("Output Route: ${audioFx.outputInfo.deviceName} (${audioFx.outputInfo.sampleRateLabel})", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Hardware Support — EQ: ${boolLabel(audioFx.eqSupported)}, Bass: ${boolLabel(audioFx.bassBoostSupported)}, Spatial: ${boolLabel(audioFx.virtualizerSupported)}, Loudness: ${boolLabel(audioFx.loudnessSupported)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText,
                        )
                    }
                }
            }
        }
    }
}

private fun boolLabel(flag: Boolean): String = if (flag) "Yes" else "Pending/No"

@Composable
fun DownloadsScreen(
    downloads: List<DownloadRecord>,
    downloadedTracks: List<Track>,
    storageMetrics: StorageMetrics,
    wifiOnlyDownloads: Boolean,
    showArtwork: Boolean,
    onBack: () -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (DownloadRecord) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onPlayDownloadedTrack: (Track, List<Track>) -> Unit,
    onOpenExplore: () -> Unit,
    onRefreshStorage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val activeRecords = downloads.filter { it.status != DownloadStatus.COMPLETED }
    val completedRecords = downloads.filter { it.status == DownloadStatus.COMPLETED }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = "OFFLINE VAULT",
            subtitle = if (wifiOnlyDownloads) "WI-FI ONLY MODE" else "ANY NETWORK",
            onBack = onBack,
            trailingAction = {
                RetroIconButton(
                    onClick = onRefreshStorage,
                    contentDescription = "Refresh storage metrics",
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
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
            // Storage Gauge
            item {
                val total = storageMetrics.totalDeviceBytes.coerceAtLeast(1L)
                val usedFraction = ((total - storageMetrics.freeDeviceBytes).toFloat() / total.toFloat()).coerceIn(0f, 1f)
                RetroPanel(
                    backgroundColor = colors.slateDeck,
                    doubleBorder = true,
                    showScrews = true,
                    shadowOffset = 4.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("STORAGE TELEMETRY", style = TabularMonoLabelStyle, color = colors.primaryText)
                            Text("${formatBytes(storageMetrics.freeDeviceBytes)} FREE", style = TabularMonoLabelStyle, color = colors.primaryText)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.recessedBay)
                                .border(1.5.dp, colors.borderCharcoal, RoundedCornerShape(6.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(usedFraction)
                                    .fillMaxHeight()
                                    .background(colors.accentOrange),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("LOCAL: ${formatBytes(storageMetrics.localAudioBytes)}", style = TabularMonoLabelStyle)
                            Text("VAULT: ${formatBytes(storageMetrics.downloadedAudioBytes)}", style = TabularMonoLabelStyle)
                            Text("CACHE: ${formatBytes(storageMetrics.cacheBytes)}", style = TabularMonoLabelStyle)
                        }
                    }
                }
            }

            if (activeRecords.isNotEmpty()) {
                item { Text("ACTIVE & QUEUED DOWNLOADS", style = TabularMonoLabelStyle, color = colors.mutedText) }
                items(activeRecords, key = { it.trackId }) { record ->
                    RetroPanel(shadowOffset = 2.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (showArtwork) {
                                    RetroArtwork(record.artworkUri, record.title, Modifier.size(44.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(record.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        text = record.errorMessage ?: "${record.status.name} · ${formatBytes(record.bytesDownloaded)} / ${formatBytes(record.totalBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (record.status == DownloadStatus.FAILED) colors.error else colors.mutedText,
                                        maxLines = 2,
                                    )
                                }
                                if (record.status == DownloadStatus.DOWNLOADING || record.status == DownloadStatus.QUEUED) {
                                    IconButton(onClick = { onPauseDownload(record.trackId) }) {
                                        Icon(Icons.Rounded.Pause, contentDescription = "Pause download")
                                    }
                                } else {
                                    IconButton(onClick = { onResumeDownload(record) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume download")
                                    }
                                }
                                IconButton(onClick = { onRemoveDownload(record.trackId) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel download")
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(colors.recessedBay),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(record.progressFraction)
                                        .fillMaxHeight()
                                        .background(colors.accentOrange),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("DOWNLOADED OFFLINE TRACKS (${completedRecords.size})", style = TabularMonoLabelStyle, color = colors.mutedText)
            }

            if (completedRecords.isEmpty() && activeRecords.isEmpty()) {
                item {
                    RetroPanel(shadowOffset = 3.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Offline Vault Empty", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Authorized Creative Commons tracks from Jamendo can be downloaded here for offline playback. Local device audio files are always available in your Library.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                            )
                            RetroButton(onClick = onOpenExplore, variant = RetroButtonVariant.Slate) {
                                Text("Browse Downloadable Music", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                items(completedRecords, key = { "done_${it.trackId}" }) { record ->
                    val track = downloadedTracks.firstOrNull { it.id == record.trackId }
                    RetroPanel(
                        shadowOffset = 2.dp,
                        onClick = {
                            if (track != null) onPlayDownloadedTrack(track, downloadedTracks)
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (showArtwork) {
                                RetroArtwork(record.artworkUri, record.title, Modifier.size(48.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(record.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text("${record.artist} · ${formatBytes(record.totalBytes)}", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                            }
                            RetroBadge(text = "OFFLINE", backgroundColor = colors.success, textColor = colors.inverseText)
                            IconButton(onClick = { onRemoveDownload(record.trackId) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete downloaded file")
                            }
                        }
                    }
                }
            }
        }
    }
}
