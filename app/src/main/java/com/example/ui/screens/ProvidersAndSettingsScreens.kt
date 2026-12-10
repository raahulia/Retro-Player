package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.audiofx.AudioFxState
import com.example.core.model.ThemeModeOption
import com.example.data.UserPreferences
import com.example.onlineproviders.ProviderConnectionState
import com.example.onlineproviders.ProviderStatus
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroButtonVariant
import com.example.ui.components.RetroContextualTopBar
import com.example.ui.components.RetroFilterChip
import com.example.ui.components.RetroPanel
import com.example.ui.components.RetroSeekBar
import com.example.ui.components.RetroToggleSwitch
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle
import kotlin.math.roundToInt

@Composable
fun OnlineProvidersScreen(
    preferences: UserPreferences,
    statuses: List<ProviderStatus>,
    onBack: () -> Unit,
    onSaveJamendoClientId: (String) -> Unit,
    onSaveSpotifyClientId: (String) -> Unit,
    onSaveAppleMusicToken: (String) -> Unit,
    onDisconnectProvider: (String) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    var jamendoInput by remember(preferences.jamendoClientId) { mutableStateOf(preferences.jamendoClientId) }
    var spotifyInput by remember(preferences.spotifyClientId) { mutableStateOf(preferences.spotifyClientId) }
    var appleInput by remember(preferences.appleMusicToken) { mutableStateOf(preferences.appleMusicToken) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.chassisBackground)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroContextualTopBar(
            title = "ONLINE PROVIDERS",
            subtitle = "AUTHORIZED APIS ONLY",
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AUTHORIZED PROVIDER ARCHITECTURE", style = TabularMonoLabelStyle)
                        Text(
                            text = "Retro Player connects strictly to official licensed APIs using your own developer credentials. No third-party scraping or unauthorized streams are ever used.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            statuses.forEach { status ->
                item(key = status.providerId) {
                    val badgeColor = when (status.connectionState) {
                        ProviderConnectionState.CONNECTED -> colors.success
                        ProviderConnectionState.ERROR -> colors.error
                        ProviderConnectionState.CONNECTING -> colors.warning
                        ProviderConnectionState.NOT_CONFIGURED -> colors.chassisBackground
                    }
                    val badgeText = when (status.connectionState) {
                        ProviderConnectionState.CONNECTED -> "CONNECTED"
                        ProviderConnectionState.ERROR -> "ERROR"
                        ProviderConnectionState.CONNECTING -> "CHECKING"
                        ProviderConnectionState.NOT_CONFIGURED -> "NOT LINKED"
                    }

                    RetroPanel(shadowOffset = 3.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(status.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(status.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                                }
                                RetroBadge(
                                    text = badgeText,
                                    backgroundColor = badgeColor,
                                    textColor = if (status.connectionState == ProviderConnectionState.NOT_CONFIGURED) colors.primaryText else colors.inverseText,
                                )
                            }

                            Text(status.statusDetail, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "License: ${status.licenseSummary} · Downloads: ${if (status.capabilities.supportsDownloads) "Allowed" else "Stream/SDK only"}",
                                style = TabularMonoLabelStyle,
                                color = colors.mutedText,
                            )

                            when (status.providerId) {
                                "jamendo" -> {
                                    OutlinedTextField(
                                        value = jamendoInput,
                                        onValueChange = { jamendoInput = it },
                                        label = { Text("Jamendo API Client ID") },
                                        placeholder = { Text("Enter your Jamendo v3 client_id") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("jamendo_client_id_input"),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        RetroButton(
                                            onClick = { onSaveJamendoClientId(jamendoInput) },
                                            variant = RetroButtonVariant.PrimaryAccent,
                                            enabled = jamendoInput.isNotBlank(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("jamendo_connect_button"),
                                        ) {
                                            Text("Verify & Connect", style = MaterialTheme.typography.labelLarge)
                                        }
                                        if (preferences.jamendoClientId.isNotBlank()) {
                                            RetroButton(
                                                onClick = { onDisconnectProvider("jamendo") },
                                                variant = RetroButtonVariant.Cream,
                                            ) {
                                                Text("Disconnect", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }

                                "spotify" -> {
                                    OutlinedTextField(
                                        value = spotifyInput,
                                        onValueChange = { spotifyInput = it },
                                        label = { Text("Spotify Client ID (Optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        RetroButton(
                                            onClick = { onSaveSpotifyClientId(spotifyInput) },
                                            variant = RetroButtonVariant.Cream,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text("Save Client ID", style = MaterialTheme.typography.labelLarge)
                                        }
                                        if (preferences.spotifyClientId.isNotBlank()) {
                                            RetroButton(
                                                onClick = { onDisconnectProvider("spotify") },
                                                variant = RetroButtonVariant.Ivory,
                                            ) {
                                                Text("Clear", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }

                                "apple_music" -> {
                                    OutlinedTextField(
                                        value = appleInput,
                                        onValueChange = { appleInput = it },
                                        label = { Text("Apple MusicKit Token (Optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        RetroButton(
                                            onClick = { onSaveAppleMusicToken(appleInput) },
                                            variant = RetroButtonVariant.Cream,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text("Save Token", style = MaterialTheme.typography.labelLarge)
                                        }
                                        if (preferences.appleMusicToken.isNotBlank()) {
                                            RetroButton(
                                                onClick = { onDisconnectProvider("apple_music") },
                                                variant = RetroButtonVariant.Ivory,
                                            ) {
                                                Text("Clear", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                RetroButton(
                    onClick = onClearCache,
                    variant = RetroButtonVariant.Cream,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Clear Online Artwork & Metadata Cache", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    audioFx: AudioFxState,
    knownFolders: List<String>,
    playbackSpeed: Float,
    onGaplessChange: (Boolean) -> Unit,
    onCrossfadeChange: (Float) -> Unit,
    onResumeHeadsetChange: (Boolean) -> Unit,
    onVolumeNormalizationChange: (Boolean) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    onCompactLayoutChange: (Boolean) -> Unit,
    onShowArtworkChange: (Boolean) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onWifiOnlyDownloadsChange: (Boolean) -> Unit,
    onToggleExcludedFolder: (String) -> Unit,
    onRescanLibrary: () -> Unit,
    onImportFiles: () -> Unit,
    onBrowseFolder: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenDownloads: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    var showExcludedDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column {
                    Text("HARDWARE & SYSTEM", style = TabularMonoLabelStyle, color = colors.mutedText)
                    Text("Settings", style = MaterialTheme.typography.displaySmall, color = colors.primaryText)
                }
            }

            // Playback
            item {
                SettingsGroupPanel("PLAYBACK ENGINE") {
                    SettingsToggleRow(
                        title = "Gapless Playback",
                        subtitle = "Seamless transitions between consecutive album tracks",
                        checked = preferences.gaplessEnabled,
                        onCheckedChange = onGaplessChange,
                    )
                    HorizontalDivider(color = colors.borderCharcoal.copy(alpha = 0.3f))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Crossfade Duration", style = MaterialTheme.typography.titleSmall)
                            RetroBadge(text = if (preferences.crossfadeSeconds <= 0.1f) "OFF" else "${preferences.crossfadeSeconds.roundToInt()}S")
                        }
                        RetroSeekBar(
                            progress = (preferences.crossfadeSeconds / 12f).coerceIn(0f, 1f),
                            onSeek = { onCrossfadeChange((it * 12f).roundToInt().toFloat()) },
                            contentDescription = "Crossfade duration in seconds",
                            activeColor = colors.darkDeck,
                        )
                    }
                    HorizontalDivider(color = colors.borderCharcoal.copy(alpha = 0.3f))
                    SettingsToggleRow(
                        title = "Resume on Headset",
                        subtitle = "Automatically pause when unplugged & honor audio focus",
                        checked = preferences.resumeOnHeadset,
                        onCheckedChange = onResumeHeadsetChange,
                    )
                    HorizontalDivider(color = colors.borderCharcoal.copy(alpha = 0.3f))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Playback Speed", style = MaterialTheme.typography.titleSmall)
                            RetroBadge(text = "${playbackSpeed}X")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                                RetroFilterChip(
                                    label = "${spd}x",
                                    selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f,
                                    onClick = { onPlaybackSpeedChange(spd) },
                                )
                            }
                        }
                    }
                }
            }

            // Audio
            item {
                SettingsGroupPanel("AUDIO & DSP") {
                    RetroButton(
                        onClick = onOpenEqualizer,
                        variant = RetroButtonVariant.Slate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_eq"),
                    ) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Equalizer & Analog Controls", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Active Audio Output", style = MaterialTheme.typography.titleSmall)
                        RetroBadge(text = "${audioFx.outputInfo.deviceName} · ${audioFx.outputInfo.sampleRateLabel}")
                    }
                    SettingsToggleRow(
                        title = "Volume Normalization",
                        subtitle = "Apply gentle LoudnessEnhancer leveling across tracks",
                        checked = preferences.volumeNormalization,
                        onCheckedChange = onVolumeNormalizationChange,
                    )
                }
            }

            // Library
            item {
                SettingsGroupPanel("LOCAL MUSIC LIBRARY") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetroButton(
                            onClick = onRescanLibrary,
                            variant = RetroButtonVariant.PrimaryAccent,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rescan", style = MaterialTheme.typography.labelMedium)
                        }
                        RetroButton(
                            onClick = onImportFiles,
                            variant = RetroButtonVariant.Cream,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Files", style = MaterialTheme.typography.labelMedium)
                        }
                        RetroButton(
                            onClick = onBrowseFolder,
                            variant = RetroButtonVariant.Ivory,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Folder", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    RetroButton(
                        onClick = { showExcludedDialog = true },
                        variant = RetroButtonVariant.Cream,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Excluded Folders (${preferences.excludedFolders.size})", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Appearance
            item {
                SettingsGroupPanel("APPEARANCE & CHASSIS") {
                    Text("Chassis Theme", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThemeModeOption.entries.forEach { mode ->
                            RetroFilterChip(
                                label = mode.label,
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    SettingsToggleRow(
                        title = "Compact Layout",
                        subtitle = "Tighter vertical density for track lists",
                        checked = preferences.compactLayout,
                        onCheckedChange = onCompactLayoutChange,
                    )
                    SettingsToggleRow(
                        title = "Show Album Artwork",
                        subtitle = "Display embedded and provider cover art",
                        checked = preferences.showArtwork,
                        onCheckedChange = onShowArtworkChange,
                    )
                }
            }

            // Online Music & Storage
            item {
                SettingsGroupPanel("ONLINE MUSIC & STORAGE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetroButton(
                            onClick = onOpenProviders,
                            variant = RetroButtonVariant.Slate,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_providers_button"),
                        ) {
                            Icon(Icons.Rounded.Podcasts, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Providers", style = MaterialTheme.typography.labelLarge)
                        }
                        RetroButton(
                            onClick = onOpenDownloads,
                            variant = RetroButtonVariant.Cream,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_downloads_button"),
                        ) {
                            Icon(Icons.Rounded.OfflinePin, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Offline Vault", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    SettingsToggleRow(
                        title = "Offline Mode",
                        subtitle = "Show and play only local & downloaded tracks",
                        checked = preferences.offlineMode,
                        onCheckedChange = onOfflineModeChange,
                    )
                    SettingsToggleRow(
                        title = "Wi-Fi Only Downloads",
                        subtitle = "Prevent mobile data usage during offline downloads",
                        checked = preferences.wifiOnlyDownloads,
                        onCheckedChange = onWifiOnlyDownloadsChange,
                    )
                    RetroButton(
                        onClick = onClearCache,
                        variant = RetroButtonVariant.Ivory,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Clear Cache", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Privacy & About
            item {
                SettingsGroupPanel("PRIVACY & ABOUT") {
                    Text(
                        text = "Personal-use, local-first music player. Zero analytics, zero tracking, and zero external uploads of your library.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Version", style = MaterialTheme.typography.titleSmall)
                        RetroBadge(text = "v${BuildConfig.VERSION_NAME}")
                    }
                    RetroButton(
                        onClick = { showLicensesDialog = true },
                        variant = RetroButtonVariant.Cream,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Source & API Licenses", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showExcludedDialog) {
        val allFolders = (knownFolders + preferences.excludedFolders).distinct().sorted()
        AlertDialog(
            onDismissRequest = { showExcludedDialog = false },
            containerColor = colors.chassisBackground,
            title = { Text("Excluded Music Folders", style = MaterialTheme.typography.headlineSmall) },
            text = {
                if (allFolders.isEmpty()) {
                    Text("No indexed folders yet. Scan device music first to manage folder exclusions.")
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allFolders.size) { idx ->
                            val folder = allFolders[idx]
                            val isExcluded = folder in preferences.excludedFolders
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(folder, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                RetroToggleSwitch(
                                    checked = isExcluded,
                                    onCheckedChange = { onToggleExcludedFolder(folder) },
                                    label = "Exclude $folder",
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showExcludedDialog = false }) { Text("Done") } },
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = colors.chassisBackground,
            title = { Text("Privacy & Licenses", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    text = "Built with Jetpack Compose, AndroidX Media3 ExoPlayer, Room, DataStore, OkHttp, Retrofit, Moshi, and Coil. Authorized online discovery uses official Jamendo v3, Spotify, or Apple MusicKit configurations supplied by the user.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = { TextButton(onClick = { showLicensesDialog = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun SettingsGroupPanel(
    header: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalRetroColors.current
    RetroPanel(shadowOffset = 3.dp, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(header, style = TabularMonoLabelStyle, color = colors.mutedText)
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalRetroColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
        }
        RetroToggleSwitch(checked = checked, onCheckedChange = onCheckedChange, label = title)
    }
}
