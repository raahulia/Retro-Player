package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object ExploreRoute
@Serializable data object SearchRoute
@Serializable data object LibraryRoute
@Serializable data object SettingsRoute

@Serializable data object NowPlayingRoute
@Serializable data object QueueRoute
@Serializable data object EqualizerRoute
@Serializable data object DownloadsRoute
@Serializable data object OnlineProvidersRoute
@Serializable data object EmptyLibraryRoute

@Serializable data class AlbumDetailRoute(val albumId: String)
@Serializable data class ArtistDetailRoute(val artistId: String)
@Serializable data class PlaylistDetailRoute(val playlistId: String, val isOnlineCurated: Boolean = false)
