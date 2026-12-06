package com.teja.ogplayer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

import androidx.core.content.ContextCompat

import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.ui.screens.home.HomeScreen
import com.teja.ogplayer.ui.screens.playlists.PlaylistScreen
import com.teja.ogplayer.ui.screens.playlists.PlaylistDetailsScreen
import com.teja.ogplayer.ui.screens.songs.AllSongsScreen
import com.teja.ogplayer.ui.screens.songs.FavoritesScreen
import com.teja.ogplayer.ui.theme.OGPlayerTheme


import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.CompositionLocalProvider

import androidx.lifecycle.lifecycleScope
import com.teja.ogplayer.data.music.LibraryStore
import com.teja.ogplayer.data.music.SongMetadataLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.compose.foundation.lazy.rememberLazyListState
import com.teja.ogplayer.ui.screens.albums.AlbumDetailsScreen
import com.teja.ogplayer.ui.screens.artists.ArtistDetailsScreen

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.teja.ogplayer.ui.screens.albums.AlbumsScreen
import com.teja.ogplayer.ui.screens.artists.ArtistsScreen
import com.teja.ogplayer.ui.screens.search.SearchScreen
import com.teja.ogplayer.ui.screens.folders.FoldersScreen

import androidx.compose.runtime.SideEffect
import com.teja.ogplayer.ui.components.PlayerNav
import com.teja.ogplayer.ui.screens.player.NowPlayingScreen
import com.teja.ogplayer.ui.screens.equalizer.EqualizerScreen

import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import com.teja.ogplayer.data.music.PlayerHolder
import com.teja.ogplayer.data.settings.AppSettings
import com.teja.ogplayer.ui.theme.OGColors
import com.teja.ogplayer.ui.screens.settings.SettingsScreen

import com.teja.ogplayer.data.update.UpdateManager
import com.teja.ogplayer.ui.components.UpdateDialog
import androidx.compose.runtime.LaunchedEffect

import com.teja.ogplayer.ui.components.SplashIntro
import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {

    private lateinit var musicPlayerManager: MusicPlayerManager

    private val audioPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { requestNotificationPermission() }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(applicationContext)

        musicPlayerManager = PlayerHolder.get(this)

        LibraryStore.start(applicationContext, lifecycleScope) { cached ->
            val warm = withContext(Dispatchers.Main) {
                musicPlayerManager.setLibraryPlaylist(cached)

                musicPlayerManager.recentlyPlayed.value +
                        musicPlayerManager.jumpBackInSongs.value +
                        listOfNotNull(musicPlayerManager.currentSong.value)
            }

            SongMetadataLoader.warmUp(applicationContext, warm + cached.take(24))
        }

        enableEdgeToEdge()

        requestAudioPermission()

        setContent {

            OGPlayerTheme(darkTheme = OGColors.dark) {
                CompositionLocalProvider(
                    LocalRippleConfiguration provides null


                ) {
                    var showSplash by rememberSaveable { mutableStateOf(true) }

                    DisposableEffect(showSplash) {
                        val controller = WindowCompat.getInsetsController(
                            window,
                            window.decorView
                        )

                        if (showSplash) {
                            controller.systemBarsBehavior =
                                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

                            controller.hide(WindowInsetsCompat.Type.systemBars())
                        } else {
                            controller.show(WindowInsetsCompat.Type.systemBars())
                        }

                        onDispose { }
                    }


                    if (showSplash) {
                        SplashIntro {
                            showSplash = false
                        }
                    } else {
                        var currentScreen by remember {
                            mutableStateOf("HOME")
                        }

                        var selectedPlaylistId by remember {
                            mutableStateOf<Long?>(null)
                        }

                        var selectedAlbumId by remember { mutableStateOf<Long?>(null) }
                        var selectedArtist by remember { mutableStateOf<String?>(null) }
                        val homeListState = rememberLazyListState()

                        var albumBackTarget by remember { mutableStateOf("HOME") }
                        val albumsListState = rememberLazyListState()
                        val albumsGridState = rememberLazyGridState()

                        var artistBackTarget by remember { mutableStateOf("HOME") }
                        val artistsListState = rememberLazyListState()
                        val artistsGridState = rememberLazyGridState()
                        var searchBackTarget by remember { mutableStateOf("HOME") }

                        var playingBackTarget by remember { mutableStateOf("HOME") }
                        var eqBackTarget by remember { mutableStateOf("HOME") }

                        var settingsBackTarget by remember { mutableStateOf("HOME") }

                        val sysDark = isSystemInDarkTheme()
                        SideEffect {
                            OGColors.systemDark = sysDark
                            enableEdgeToEdge(
                                statusBarStyle = if (OGColors.dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                                navigationBarStyle = if (OGColors.dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                            )
                        }

                        SideEffect {
                            PlayerNav.open = {
                                if (currentScreen != "PLAYING") {
                                    playingBackTarget = currentScreen
                                    currentScreen = "PLAYING"
                                }
                            }
                            PlayerNav.openEqualizer = {
                                if (currentScreen != "EQUALIZER") {
                                    eqBackTarget = currentScreen
                                    currentScreen = "EQUALIZER"
                                }
                            }
                            PlayerNav.openSettings = {
                                if (currentScreen != "SETTINGS") { settingsBackTarget = currentScreen; currentScreen = "SETTINGS" }
                            }

                            PlayerNav.openAlbum = { id ->
                                selectedAlbumId = id
                                if (currentScreen != "ALBUM_DETAILS") albumBackTarget = currentScreen
                                currentScreen = "ALBUM_DETAILS"
                            }
                            PlayerNav.openArtist = { name ->
                                selectedArtist = name
                                if (currentScreen != "ARTIST_DETAILS") artistBackTarget = currentScreen
                                currentScreen = "ARTIST_DETAILS"
                            }
                        }

                        val albumsRowState = rememberLazyListState()
                        val artistsRowState = rememberLazyListState()
                        val madeForYouRowState = rememberLazyListState()

                        Scaffold(
                            containerColor = OGColors.background,
                            modifier = Modifier.fillMaxSize()
                        ) { innerPadding ->

                            BackHandler(
                                enabled = currentScreen == "PLAYLIST_DETAILS"
                            ) {
                                currentScreen = "PLAYLISTS"
                            }

                            BackHandler(enabled = currentScreen == "ALBUM_DETAILS") {
                                currentScreen = albumBackTarget
                            }

                            BackHandler(enabled = currentScreen == "ALBUMS") {
                                currentScreen = "HOME"
                            }

                            BackHandler(enabled = currentScreen == "ARTIST_DETAILS") {
                                currentScreen = artistBackTarget
                            }

                            BackHandler(enabled = currentScreen == "ARTISTS") {
                                currentScreen = "HOME"
                            }

                            BackHandler(enabled = currentScreen == "SEARCH") {
                                currentScreen = searchBackTarget
                            }

                            BackHandler(enabled = currentScreen == "PLAYING") {
                                currentScreen = playingBackTarget
                            }
                            BackHandler(enabled = currentScreen == "EQUALIZER") {
                                currentScreen = eqBackTarget
                            }

                            BackHandler(enabled = currentScreen == "SETTINGS") {
                                currentScreen = settingsBackTarget
                            }

                            when (currentScreen) {


                                // ─────────────────────────
                                // HOME
                                // ─────────────────────────

                                "HOME" -> {

                                    HomeScreen(
                                        modifier =
                                            Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,

                                        onAllSongsClick = {
                                            currentScreen = "ALL_SONGS"
                                        },

                                        onFoldersClick = { currentScreen = "FOLDERS" },

                                        onPlaylistsClick = {
                                            currentScreen = "PLAYLISTS"
                                        },
                                        onFavoritesClick = {
                                            currentScreen = "FAVORITES"
                                        },

                                        listState = homeListState,
                                        onAlbumClick = { id ->
                                            selectedAlbumId = id
                                            albumBackTarget = "HOME"
                                            currentScreen = "ALBUM_DETAILS"
                                        },
                                        onAlbumsClick = { currentScreen = "ALBUMS" },

                                        onArtistClick = { name ->
                                            selectedArtist = name
                                            artistBackTarget = "HOME"
                                            currentScreen = "ARTIST_DETAILS"
                                        },
                                        onArtistsClick = { currentScreen = "ARTISTS" },

                                        albumsRowState = albumsRowState,
                                        artistsRowState = artistsRowState,
                                        madeForYouRowState = madeForYouRowState,

                                        onSearchClick = {
                                            searchBackTarget = currentScreen
                                            currentScreen = "SEARCH"
                                        },
                                    )
                                }


                                // ─────────────────────────
                                // ALL SONGS
                                // ─────────────────────────

                                "ALL_SONGS" -> {

                                    AllSongsScreen(
                                        modifier =
                                            Modifier.padding(innerPadding),

                                        musicPlayerManager =
                                            musicPlayerManager,

                                        onHomeClick = {
                                            currentScreen = "HOME"
                                        },

                                        onFoldersClick = { currentScreen = "FOLDERS" },

                                        onPlaylistsClick = {
                                            currentScreen = "PLAYLISTS"
                                        },

                                        onFavoritesClick = {
                                            currentScreen = "FAVORITES"
                                        },

                                        onAlbumsClick = {
                                            currentScreen = "ALBUMS"
                                        },

                                        onArtistsClick = { currentScreen = "ARTISTS" },

                                        onSearchClick = {
                                            searchBackTarget = currentScreen
                                            currentScreen = "SEARCH"
                                        },

                                        )
                                }

                                // ─────────────────────────
                                // FAVORITES
                                // ─────────────────────────

                                "FAVORITES" -> {

                                    FavoritesScreen(
                                        modifier =
                                            Modifier.padding(innerPadding),

                                        musicPlayerManager =
                                            musicPlayerManager,

                                        onHomeClick = {
                                            currentScreen = "HOME"
                                        },

                                        onAllSongsClick = {
                                            currentScreen = "ALL_SONGS"
                                        },

                                        onPlaylistsClick = {
                                            currentScreen = "PLAYLISTS"
                                        },

                                        onAlbumsClick = { currentScreen = "ALBUMS" },

                                        onArtistsClick = { currentScreen = "ARTISTS" },

                                        onSearchClick = {
                                            searchBackTarget = currentScreen
                                            currentScreen = "SEARCH"
                                        },
                                        onFoldersClick = { currentScreen = "FOLDERS" },
                                    )
                                }


                                // ─────────────────────────
                                // PLAYLISTS
                                // ─────────────────────────

                                "PLAYLISTS" -> {

                                    PlaylistScreen(
                                        modifier =
                                            Modifier.padding(innerPadding),

                                        musicPlayerManager =
                                            musicPlayerManager,

                                        onHomeClick = {
                                            currentScreen = "HOME"
                                        },

                                        onFoldersClick = { currentScreen = "FOLDERS" },

                                        onAllSongsClick = {
                                            currentScreen = "ALL_SONGS"
                                        },

                                        onPlaylistClick = { playlistId ->
                                            selectedPlaylistId = playlistId
                                            currentScreen = "PLAYLIST_DETAILS"
                                        },

                                        onFavoritesClick = {
                                            currentScreen = "FAVORITES"
                                        },

                                        onAlbumsClick = { currentScreen = "ALBUMS" },

                                        onArtistsClick = { currentScreen = "ARTISTS" },

                                        onSearchClick = {
                                            searchBackTarget = currentScreen
                                            currentScreen = "SEARCH"
                                        },
                                    )
                                }

                                "PLAYLIST_DETAILS" -> {

                                    PlaylistDetailsScreen(
                                        playlistId = selectedPlaylistId
                                            ?: return@Scaffold,
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,

                                        onHomeClick = {
                                            currentScreen = "HOME"
                                        },

                                        onAllSongsClick = {
                                            currentScreen = "ALL_SONGS"
                                        },

                                        onFoldersClick = { currentScreen = "FOLDERS" },

                                        onPlaylistsClick = {
                                            currentScreen = "PLAYLISTS"
                                        },

                                        onFavoritesClick = {
                                            currentScreen = "FAVORITES"
                                        },

                                        onAlbumsClick = { currentScreen = "ALBUMS" },

                                        onArtistsClick = { currentScreen = "ARTISTS" },

                                        onSearchClick = {
                                            searchBackTarget = currentScreen
                                            currentScreen = "SEARCH"
                                        },
                                    )
                                }

                                "ALBUM_DETAILS" -> {
                                    AlbumDetailsScreen(
                                        albumId = selectedAlbumId ?: return@Scaffold,
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        onBack = { currentScreen = albumBackTarget },
                                        onHomeClick = { currentScreen = "HOME" }
                                    )
                                }

                                "ARTIST_DETAILS" -> {
                                    ArtistDetailsScreen(
                                        artistName = selectedArtist ?: return@Scaffold,
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        onBack = { currentScreen = artistBackTarget },
                                        onHomeClick = { currentScreen = "HOME" }
                                    )
                                }

                                "ALBUMS" -> {
                                    AlbumsScreen(
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        listState = albumsListState,
                                        gridState = albumsGridState,
                                        onAlbumClick = { id ->
                                            selectedAlbumId = id
                                            albumBackTarget = "ALBUMS"
                                            currentScreen = "ALBUM_DETAILS"
                                        },
                                        onHomeClick = { currentScreen = "HOME" },
                                        onAllSongsClick = { currentScreen = "ALL_SONGS" },
                                        onPlaylistsClick = { currentScreen = "PLAYLISTS" },
                                        onFavoritesClick = { currentScreen = "FAVORITES" },
                                        onArtistsClick = { currentScreen = "ARTISTS" },
                                        onSearchClick = {
                                            searchBackTarget = currentScreen
                                            currentScreen = "SEARCH"
                                        },
                                        onFoldersClick = { currentScreen = "FOLDERS" },
                                    )
                                }

                                "ARTISTS" -> {
                                    ArtistsScreen(
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        listState = artistsListState,
                                        gridState = artistsGridState,
                                        onArtistClick = { name ->
                                            selectedArtist = name
                                            artistBackTarget = "ARTISTS"
                                            currentScreen = "ARTIST_DETAILS"
                                        },
                                        onHomeClick = { currentScreen = "HOME" },
                                        onAllSongsClick = { currentScreen = "ALL_SONGS" },
                                        onAlbumsClick = { currentScreen = "ALBUMS" },
                                        onPlaylistsClick = { currentScreen = "PLAYLISTS" },
                                        onFavoritesClick = { currentScreen = "FAVORITES" },
                                        onSearchClick = {
                                            searchBackTarget = currentScreen
                                            currentScreen = "SEARCH"
                                        },
                                        onFoldersClick = { currentScreen = "FOLDERS" },
                                    )
                                }

                                "SEARCH" -> {
                                    SearchScreen(
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        onBack = { currentScreen = searchBackTarget },
                                        onAlbumClick = { id ->
                                            selectedAlbumId = id
                                            albumBackTarget = "SEARCH"
                                            currentScreen = "ALBUM_DETAILS"
                                        },
                                        onArtistClick = { name ->
                                            selectedArtist = name
                                            artistBackTarget = "SEARCH"
                                            currentScreen = "ARTIST_DETAILS"
                                        },
                                        onHomeClick = { currentScreen = "HOME" }
                                    )
                                }

                                "FOLDERS" -> {
                                    FoldersScreen(
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        onHomeClick = { currentScreen = "HOME" },
                                        onAllSongsClick = { currentScreen = "ALL_SONGS" },
                                        onAlbumsClick = { currentScreen = "ALBUMS" },
                                        onArtistsClick = { currentScreen = "ARTISTS" },
                                        onPlaylistsClick = { currentScreen = "PLAYLISTS" },
                                        onFavoritesClick = { currentScreen = "FAVORITES" },
                                        onSearchClick = {
                                            searchBackTarget = "FOLDERS"
                                            currentScreen = "SEARCH"
                                        }
                                    )
                                }

                                "PLAYING" -> {
                                    NowPlayingScreen(
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        onBack = { currentScreen = playingBackTarget },
                                        onHomeClick = { currentScreen = "HOME" }
                                    )
                                }

                                "EQUALIZER" -> {
                                    EqualizerScreen(
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        onHomeClick = { currentScreen = "HOME" }
                                    )
                                }

                                "SETTINGS" -> {
                                    SettingsScreen(
                                        modifier = Modifier.padding(innerPadding),
                                        musicPlayerManager = musicPlayerManager,
                                        onHomeClick = { currentScreen = "HOME" }
                                    )
                                }

                            }

                            LaunchedEffect(Unit) {
                                val last = getSharedPreferences(
                                    "og_player_update",
                                    MODE_PRIVATE
                                ).getLong("last", 0L)
                                if (AppSettings.updateMode != 0 && System.currentTimeMillis() - last > 6 * 3600_000L) {
                                    UpdateManager.check(applicationContext, manual = false)
                                }
                            }
                            UpdateDialog()
                    }

                }
            }
        }
    }
}


    override fun onDestroy() {

        super.onDestroy()
    }


    private fun requestAudioPermission() {

        val permission =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

                Manifest.permission.READ_MEDIA_AUDIO

            } else {

                Manifest.permission.READ_EXTERNAL_STORAGE
            }


        if (
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            audioPermissionLauncher.launch(
                permission
            )
        }
        else { requestNotificationPermission() }
    }

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

