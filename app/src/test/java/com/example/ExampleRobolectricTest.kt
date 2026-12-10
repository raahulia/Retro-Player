package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.SourceType
import com.example.core.model.Track
import com.example.playback.PlaybackUiState
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.RetroPlayerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appNameMatchesRetroPlayer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Retro Player", appName)
    }

    @Test
    fun homeScreenShowsEmptyDeckOnboardingAndFiresScanAction() {
        var scanRequested = false
        composeRule.setContent {
            RetroPlayerTheme {
                HomeScreen(
                    availableTracks = emptyList(),
                    recentlyPlayed = emptyList(),
                    albums = emptyList(),
                    artists = emptyList(),
                    playlists = emptyList(),
                    playback = PlaybackUiState(),
                    eqEnabled = false,
                    showArtwork = true,
                    providerStatuses = emptyList(),
                    hasAudioPermission = false,
                    onRequestScanPermission = { scanRequested = true },
                    onImportFiles = {},
                    onBrowseFolder = {},
                    onOpenExplore = {},
                    onOpenEqualizer = {},
                    onOpenLibrary = {},
                    onOpenProviders = {},
                    onOpenNowPlaying = {},
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenPlaylist = {},
                    onPlayTrack = { _, _ -> },
                    onPlayTracks = {},
                    onTrackMoreClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your Tape Deck is Empty").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_scan_device_button").performScrollTo().performClick()
        assertEquals(true, scanRequested)
    }

    @Test
    fun homeScreenDisplaysRealIndexedTracksWhenPresent() {
        val sample = Track(
            id = "local_101",
            title = "Analog Sunset",
            artist = "Tape Quintet",
            artistId = "art_1",
            album = "Warm Circuits",
            albumId = "alb_1",
            durationMs = 215_000L,
            playbackUri = "content://media/external/audio/media/101",
            sourceType = SourceType.LOCAL,
        )
        composeRule.setContent {
            RetroPlayerTheme {
                HomeScreen(
                    availableTracks = listOf(sample),
                    recentlyPlayed = listOf(sample),
                    albums = emptyList(),
                    artists = emptyList(),
                    playlists = emptyList(),
                    playback = PlaybackUiState(),
                    eqEnabled = true,
                    showArtwork = true,
                    providerStatuses = emptyList(),
                    hasAudioPermission = true,
                    onRequestScanPermission = {},
                    onImportFiles = {},
                    onBrowseFolder = {},
                    onOpenExplore = {},
                    onOpenEqualizer = {},
                    onOpenLibrary = {},
                    onOpenProviders = {},
                    onOpenNowPlaying = {},
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenPlaylist = {},
                    onPlayTrack = { _, _ -> },
                    onPlayTracks = {},
                    onTrackMoreClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("EQ ON").assertIsDisplayed()
        composeRule.onNodeWithText("1 TRACKS").assertIsDisplayed()
        composeRule.onNodeWithTag("home_featured_play").assertIsDisplayed()
    }
}
