package com.teja.ogplayer.ui.screens.playlists

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import android.graphics.BlurMaskFilter
import androidx.compose.foundation.border
import androidx.compose.ui.zIndex
import android.graphics.Paint as AndroidPaint

import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Playlist
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.OGNavigationItem
import com.teja.ogplayer.ui.components.OGQuickNavigation
import com.teja.ogplayer.ui.components.neoInset
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val DarkShadow get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val LightShadow get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

@Composable
fun PlaylistScreen(
    modifier: Modifier = Modifier,
    viewModel: AllSongsViewModel = viewModel(),
    musicPlayerManager: MusicPlayerManager,
    onHomeClick: () -> Unit = {},
    onFoldersClick: () -> Unit = {},
    onAllSongsClick: () -> Unit = {},
    onPlaylistClick: (Long) -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onAlbumsClick: () -> Unit = {},
    onArtistsClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
) {

    val context = LocalContext.current

    val playlists by viewModel.playlists.collectAsState()
    val songs by viewModel.songs.collectAsState()

    var searchQuery by remember {
        mutableStateOf("")
    }

    var showCreateDialog by remember {
        mutableStateOf(false)
    }

    var showEditDialog by remember {
        mutableStateOf(false)
    }

    var selectedPlaylistForEdit by remember {
        mutableStateOf<Playlist?>(null)
    }

    LaunchedEffect(songs) {
        musicPlayerManager.setLibraryPlaylist(songs)
    }

    val filteredPlaylists = remember(
        playlists,
        searchQuery
    ) {
        if (searchQuery.isBlank()) {
            playlists
        } else {
            playlists.filter {
                it.name.contains(
                    searchQuery,
                    ignoreCase = true
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OGBackground)
    ) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            // ─────────────────────────────
            // FIXED TOP SECTION
            // ─────────────────────────────

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OGBackground)
                    .padding(
                        top = 10.dp,
                        bottom = 10.dp
                    )
            ) {

                // TITLE + SEARCH BAR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Column(
                        modifier = Modifier.width(105.dp)
                    ) {

                        Text(
                            text = "PLAYLISTS",
                            fontFamily = HeadingFont,
                            fontSize = 17.sp,
                            color = OGRed,
                            maxLines = 1
                        )

                        Spacer(
                            modifier = Modifier.height(2.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Text(
                                text = playlists.size.toString(),
                                fontFamily = SongFont,
                                fontSize = 12.sp,
                                color = OGRed
                            )

                            Spacer(
                                modifier = Modifier.width(4.dp)
                            )

                            Text(
                                text = "playlists",
                                fontFamily = SongFont,
                                fontSize = 12.sp,
                                color = SecondaryText
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    PlaylistSearchField(
                        query = searchQuery,
                        onQueryChange = {
                            searchQuery = it
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(
                    modifier = Modifier.height(14.dp)
                )

                // SHARED QUICK NAVIGATION
                OGQuickNavigation(
                    selected = OGNavigationItem.Playlists,
                    onItemSelected = { item ->

                        when (item) {

                            OGNavigationItem.Home ->
                                onHomeClick()

                            OGNavigationItem.AllSongs ->
                                onAllSongsClick()

                            OGNavigationItem.Folders -> onFoldersClick()

                            OGNavigationItem.Favorites ->
                                onFavoritesClick()

                            OGNavigationItem.TitleAlbum -> onAlbumsClick()

                            OGNavigationItem.Artists -> onArtistsClick()

                            OGNavigationItem.Search -> onSearchClick()

                            else -> {}
                        }
                    }
                )

                Spacer(
                    modifier = Modifier.height(24.dp)
                )
            }

            // ─────────────────────────────
            // PLAYLIST CONTENT
            // ─────────────────────────────

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        bottom = 230.dp
                    )
            ) {

                Column(
                    modifier = Modifier.fillMaxSize()
                ) {

                    // NEW PLAYLIST BUTTON
                    NewPlaylistButton(
                        onClick = {
                            showCreateDialog = true
                        }
                    )

                    Spacer(
                        modifier = Modifier.height(22.dp)
                    )

                    if (filteredPlaylists.isEmpty()) {

                        Box(
                            modifier = Modifier
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {

                            Text(
                                text =
                                    if (searchQuery.isBlank()) {
                                        "No playlists yet.\nCreate one to organise tracks."
                                    } else {
                                        "No matching playlists"
                                    },
                                fontFamily = SongFont,
                                fontSize = 15.sp,
                                color = SecondaryText,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }

                    } else {

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = 20.dp,
                                bottom = 20.dp
                            ),
                            verticalArrangement =
                                Arrangement.spacedBy(14.dp)
                        ) {

                            items(
                                items = filteredPlaylists,
                                key = {
                                    it.id
                                }
                            ) { playlist ->

                                PlaylistItem(
                                    playlist = playlist,

                                    onClick = {
                                        onPlaylistClick(playlist.id)
                                    },

                                    onEdit = {
                                        selectedPlaylistForEdit = playlist
                                        showEditDialog = true
                                    },

                                    onDelete = {
                                        viewModel.deletePlaylist(
                                            playlistId = playlist.id
                                        )

                                        Toast.makeText(
                                            context,
                                            "Playlist deleted",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ─────────────────────────────
        // BOTTOM PLAYER
        // ─────────────────────────────

        OGBottomPlayer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(5f),
            selectedItem = OGBottomNavItem.Home,
            musicPlayerManager = musicPlayerManager,
            onHomeClick = onHomeClick
        )
    }

    // ─────────────────────────────
    // CREATE PLAYLIST DIALOG
    // ─────────────────────────────

    if (showCreateDialog) {

        CreatePlaylistDialog(
            onCreate = { playlistName ->

                val trimmedName =
                    playlistName.trim()

                if (trimmedName.isNotEmpty()) {

                    viewModel.createPlaylist(
                        name = trimmedName
                    )

                    showCreateDialog = false

                    Toast.makeText(
                        context,
                        "Playlist created",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    Toast.makeText(
                        context,
                        "Enter playlist name",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = {
                showCreateDialog = false
            }
        )
    }

    if (showEditDialog && selectedPlaylistForEdit != null) {

        EditPlaylistDialog(
            currentName = selectedPlaylistForEdit!!.name,

            onSave = { newName ->

                val trimmedName = newName.trim()

                if (trimmedName.isNotEmpty()) {

                    viewModel.renamePlaylist(
                        playlistId = selectedPlaylistForEdit!!.id,
                        newName = trimmedName
                    )

                    showEditDialog = false
                    selectedPlaylistForEdit = null

                    Toast.makeText(
                        context,
                        "Playlist renamed",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    Toast.makeText(
                        context,
                        "Enter playlist name",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },

            onDismiss = {
                showEditDialog = false
                selectedPlaylistForEdit = null
            }
        )
    }
}


// ─────────────────────────────────────
// SEARCH FIELD
// ─────────────────────────────────────

@Composable
private fun PlaylistSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    Box(
        modifier = modifier
            .height(46.dp)
            .neoInset(15.dp)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.CenterStart
    ) {

        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = SongFont,
                fontSize = 14.sp,
                color = OGRed
            ),
            cursorBrush = SolidColor(OGRed),
            decorationBox = { innerTextField ->

                if (query.isEmpty()) {

                    Text(
                        text = "Search playlists...",
                        fontFamily = SongFont,
                        fontSize = 14.sp,
                        color = OGRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                innerTextField()
            }
        )
    }
}


// ─────────────────────────────────────
// NEW PLAYLIST BUTTON
// ─────────────────────────────────────

@Composable
private fun NewPlaylistButton(
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .height(52.dp)
            .drawBehind {

                val offset = 3.dp.toPx()
                val blur = 9.dp.toPx()
                val radius = 16.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {
                        isAntiAlias = true
                        this.color = color.toArgb()
                        maskFilter =
                            BlurMaskFilter(
                                blur,
                                BlurMaskFilter.Blur.NORMAL
                            )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    nativeCanvas.drawRoundRect(
                        offset,
                        offset,
                        size.width + offset,
                        size.height + offset,
                        radius,
                        radius,
                        shadowPaint(DarkShadow)
                    )

                    nativeCanvas.drawRoundRect(
                        -offset,
                        -offset,
                        size.width - offset,
                        size.height - offset,
                        radius,
                        radius,
                        shadowPaint(LightShadow)
                    )
                }
            }
            .background(
                OGBackground,
                RoundedCornerShape(16.dp)
            )
            .clickable {
                onClick()
            }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Create playlist",
            modifier = Modifier.size(22.dp),
            tint = OGRed
        )

        Spacer(
            modifier = Modifier.width(10.dp)
        )

        Text(
            text = "New playlist",
            fontFamily = SongFont,
            fontSize = 15.sp,
            color = PrimaryText
        )
    }
}


// ─────────────────────────────────────
// PLAYLIST ITEM
// ─────────────────────────────────────

@Composable
private fun PlaylistItem(
    playlist: Playlist,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .drawBehind {

                val offset = 3.dp.toPx()
                val blur = 9.dp.toPx()
                val radius = 18.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {
                        isAntiAlias = true
                        this.color = color.toArgb()
                        maskFilter =
                            BlurMaskFilter(
                                blur,
                                BlurMaskFilter.Blur.NORMAL
                            )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    nativeCanvas.drawRoundRect(
                        offset,
                        offset,
                        size.width + offset,
                        size.height + offset,
                        radius,
                        radius,
                        shadowPaint(DarkShadow)
                    )

                    nativeCanvas.drawRoundRect(
                        -offset,
                        -offset,
                        size.width - offset,
                        size.height - offset,
                        radius,
                        radius,
                        shadowPaint(LightShadow)
                    )
                }
            }
            .background(
                OGBackground,
                RoundedCornerShape(18.dp)
            )
            .clickable {
                onClick()
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = Icons.Default.QueueMusic,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
            tint = OGRed
        )

        Spacer(
            modifier = Modifier.width(14.dp)
        )

        Text(
            text = playlist.name,
            fontFamily = SongFont,
            fontSize = 16.sp,
            color = PrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // EDIT BUTTON
        Box(
            modifier = Modifier
                .size(42.dp)
                .drawBehind {

                    val offset = 2.dp.toPx()
                    val blur = 6.dp.toPx()
                    val radius = 13.dp.toPx()

                    fun shadowPaint(
                        color: Color
                    ): AndroidPaint =
                        AndroidPaint().apply {
                            isAntiAlias = true
                            this.color = color.toArgb()
                            maskFilter =
                                BlurMaskFilter(
                                    blur,
                                    BlurMaskFilter.Blur.NORMAL
                                )
                        }

                    drawIntoCanvas { canvas ->

                        val nativeCanvas =
                            canvas.nativeCanvas

                        nativeCanvas.drawRoundRect(
                            offset,
                            offset,
                            size.width + offset,
                            size.height + offset,
                            radius,
                            radius,
                            shadowPaint(DarkShadow)
                        )

                        nativeCanvas.drawRoundRect(
                            -offset,
                            -offset,
                            size.width - offset,
                            size.height - offset,
                            radius,
                            radius,
                            shadowPaint(LightShadow)
                        )
                    }
                }
                .background(
                    OGBackground,
                    RoundedCornerShape(13.dp)
                )
                .clickable {
                    onEdit()
                },
            contentAlignment = Alignment.Center
        ) {

            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit playlist",
                modifier = Modifier.size(20.dp),
                tint = Color(0xFF39D353)
            )
        }

        Spacer(
            modifier = Modifier.width(10.dp)
        )

        // DELETE BUTTON
        Box(
            modifier = Modifier
                .size(42.dp)
                .drawBehind {

                    val offset = 2.dp.toPx()
                    val blur = 6.dp.toPx()
                    val radius = 13.dp.toPx()

                    fun shadowPaint(
                        color: Color
                    ): AndroidPaint =
                        AndroidPaint().apply {
                            isAntiAlias = true
                            this.color = color.toArgb()
                            maskFilter =
                                BlurMaskFilter(
                                    blur,
                                    BlurMaskFilter.Blur.NORMAL
                                )
                        }

                    drawIntoCanvas { canvas ->

                        val nativeCanvas =
                            canvas.nativeCanvas

                        nativeCanvas.drawRoundRect(
                            offset,
                            offset,
                            size.width + offset,
                            size.height + offset,
                            radius,
                            radius,
                            shadowPaint(DarkShadow)
                        )

                        nativeCanvas.drawRoundRect(
                            -offset,
                            -offset,
                            size.width - offset,
                            size.height - offset,
                            radius,
                            radius,
                            shadowPaint(LightShadow)
                        )
                    }
                }
                .background(
                    OGBackground,
                    RoundedCornerShape(13.dp)
                )
                .clickable {
                    onDelete()
                },
            contentAlignment = Alignment.Center
        ) {

            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete playlist",
                modifier = Modifier.size(20.dp),
                tint = OGRed
            )
        }
    }
}


// ─────────────────────────────────────
// CREATE PLAYLIST DIALOG
// ─────────────────────────────────────

@Composable
private fun CreatePlaylistDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {

    var playlistName by remember {
        mutableStateOf("")
    }

    val dialogShape =
        RoundedCornerShape(24.dp)

    val inputShape =
        RoundedCornerShape(18.dp)

    val buttonShape =
        RoundedCornerShape(18.dp)

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(
                    color = com.teja.ogplayer.ui.theme.OGColors.background,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(
                    horizontal = 24.dp,
                    vertical = 24.dp
                )
        ) {

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {

                // ─────────────────────────
                // TITLE
                // ─────────────────────────

                Text(
                    text = "Create playlist",
                    fontFamily = HeadingFont,
                    fontSize = 22.sp,
                    color = PrimaryText
                )

                Spacer(
                    modifier = Modifier.height(24.dp)
                )


                // ─────────────────────────
                // PLAYLIST NAME FIELD
                // ─────────────────────────

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(inputShape)
                        .background(
                            com.teja.ogplayer.ui.theme.OGColors.inset
                        )
                        .drawBehind {

                            val radius =
                                18.dp.toPx()

                            // Inner dark shadow
                            drawRoundRect(
                                color =
                                    Color(0xFF0D0F12),
                                topLeft =
                                    androidx.compose.ui.geometry.Offset(
                                        2.dp.toPx(),
                                        3.dp.toPx()
                                    ),
                                size =
                                    androidx.compose.ui.geometry.Size(
                                        size.width,
                                        size.height
                                    ),
                                cornerRadius =
                                    androidx.compose.ui.geometry.CornerRadius(
                                        radius,
                                        radius
                                    ),
                                style =
                                    androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = 3.dp.toPx()
                                    )
                            )

                            // Visible border
                            drawRoundRect(
                                color = com.teja.ogplayer.ui.theme.OGColors.border,
                                topLeft =
                                    androidx.compose.ui.geometry.Offset(
                                        0.5.dp.toPx(),
                                        0.5.dp.toPx()
                                    ),
                                size =
                                    androidx.compose.ui.geometry.Size(
                                        size.width - 1.dp.toPx(),
                                        size.height - 1.dp.toPx()
                                    ),
                                cornerRadius =
                                    androidx.compose.ui.geometry.CornerRadius(
                                        radius,
                                        radius
                                    ),
                                style =
                                    androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = 1.dp.toPx()
                                    )
                            )
                        }
                        .padding(
                            horizontal = 20.dp
                        ),
                    contentAlignment =
                        Alignment.CenterStart
                ) {

                    BasicTextField(
                        value = playlistName,
                        onValueChange = {
                            playlistName = it
                        },
                        modifier =
                            Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = SongFont,
                            fontSize = 17.sp,
                            color = PrimaryText
                        ),
                        cursorBrush =
                            SolidColor(OGRed),
                        decorationBox = {
                                innerTextField ->

                            if (
                                playlistName.isEmpty()
                            ) {

                                Text(
                                    text =
                                        "Playlist name",
                                    fontFamily =
                                        SongFont,
                                    fontSize =
                                        17.sp,
                                    color =
                                        SecondaryText,
                                    maxLines = 1,
                                    overflow =
                                        TextOverflow.Ellipsis
                                )
                            }

                            innerTextField()
                        }
                    )
                }


                Spacer(
                    modifier = Modifier.height(30.dp)
                )


                // ─────────────────────────
                // BUTTONS
                // ─────────────────────────

                Row(
                    modifier =
                        Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(18.dp)
                ) {


                    // ─────────────────────
                    // CANCEL
                    // ─────────────────────

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .drawBehind {

                                val offset =
                                    4.dp.toPx()

                                val blur =
                                    12.dp.toPx()

                                val radius =
                                    18.dp.toPx()

                                fun shadowPaint(
                                    color: Color
                                ): AndroidPaint =
                                    AndroidPaint().apply {
                                        isAntiAlias =
                                            true

                                        this.color =
                                            color.toArgb()

                                        maskFilter =
                                            BlurMaskFilter(
                                                blur,
                                                BlurMaskFilter.Blur.NORMAL
                                            )
                                    }

                                drawIntoCanvas { canvas ->

                                    val nativeCanvas =
                                        canvas.nativeCanvas

                                    // Dark raised shadow
                                    nativeCanvas.drawRoundRect(
                                        offset,
                                        offset,
                                        size.width + offset,
                                        size.height + offset,
                                        radius,
                                        radius,
                                        shadowPaint(
                                            DarkShadow
                                        )
                                    )

                                    // Light highlight
                                    nativeCanvas.drawRoundRect(
                                        -offset,
                                        -offset,
                                        size.width - offset,
                                        size.height - offset,
                                        radius,
                                        radius,
                                        shadowPaint(
                                            LightShadow
                                        )
                                    )
                                }
                            }
                            .background(
                                OGBackground,
                                buttonShape
                            )
                            .clickable {
                                onDismiss()
                            },
                        contentAlignment =
                            Alignment.Center
                    ) {

                        Text(
                            text = "Cancel",
                            fontFamily =
                                HeadingFont,
                            fontSize = 13.sp,
                            color =
                                SecondaryText
                        )
                    }


                    // ─────────────────────
                    // CREATE
                    // ─────────────────────

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .drawBehind {

                                val offset =
                                    4.dp.toPx()

                                val blur =
                                    12.dp.toPx()

                                val radius =
                                    18.dp.toPx()

                                fun shadowPaint(
                                    color: Color
                                ): AndroidPaint =
                                    AndroidPaint().apply {
                                        isAntiAlias =
                                            true

                                        this.color =
                                            color.toArgb()

                                        maskFilter =
                                            BlurMaskFilter(
                                                blur,
                                                BlurMaskFilter.Blur.NORMAL
                                            )
                                    }

                                drawIntoCanvas { canvas ->

                                    val nativeCanvas =
                                        canvas.nativeCanvas

                                    // Dark raised shadow
                                    nativeCanvas.drawRoundRect(
                                        offset,
                                        offset,
                                        size.width + offset,
                                        size.height + offset,
                                        radius,
                                        radius,
                                        shadowPaint(
                                            DarkShadow
                                        )
                                    )

                                    // Light highlight
                                    nativeCanvas.drawRoundRect(
                                        -offset,
                                        -offset,
                                        size.width - offset,
                                        size.height - offset,
                                        radius,
                                        radius,
                                        shadowPaint(
                                            LightShadow
                                        )
                                    )
                                }
                            }
                            .background(
                                OGBackground,
                                buttonShape
                            )
                            .clickable(
                                enabled =
                                    playlistName
                                        .trim()
                                        .isNotEmpty()
                            ) {
                                onCreate(
                                    playlistName
                                )
                            },
                        contentAlignment =
                            Alignment.Center
                    ) {

                        Text(
                            text = "Create",
                            fontFamily =
                                HeadingFont,
                            fontSize = 13.sp,
                            color =
                                if (
                                    playlistName
                                        .trim()
                                        .isNotEmpty()
                                ) {
                                    OGRed
                                } else {
                                    SecondaryText
                                }
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun EditPlaylistDialog(
    currentName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {

    var playlistName by remember {
        mutableStateOf(currentName)
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(
                    color = com.teja.ogplayer.ui.theme.OGColors.background,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(
                    horizontal = 24.dp,
                    vertical = 24.dp
                )
        ) {

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    text = "Edit playlist",
                    fontFamily = HeadingFont,
                    fontSize = 22.sp,
                    color = PrimaryText
                )

                Spacer(
                    modifier = Modifier.height(18.dp)
                )

                BasicTextField(
                    value = playlistName,
                    onValueChange = {
                        playlistName = it
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(
                            RoundedCornerShape(18.dp)
                        )
                        .background(
                            com.teja.ogplayer.ui.theme.OGColors.inset
                        )
                        .border(
                            width = 1.dp,
                            color = com.teja.ogplayer.ui.theme.OGColors.border,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(
                            horizontal = 16.dp
                        ),
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = SongFont,
                        fontSize = 15.sp,
                        color = PrimaryText
                    ),
                    cursorBrush = SolidColor(OGRed),
                    decorationBox = { innerTextField ->

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            innerTextField()
                        }
                    }
                )

                Spacer(
                    modifier = Modifier.height(20.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {

                    // CANCEL BUTTON
                    Box(
                        modifier = Modifier
                            .height(46.dp)
                            .drawBehind {

                                val offset = 2.dp.toPx()
                                val blur = 6.dp.toPx()
                                val radius = 15.dp.toPx()

                                fun shadowPaint(
                                    color: Color
                                ): AndroidPaint =
                                    AndroidPaint().apply {
                                        isAntiAlias = true
                                        this.color = color.toArgb()
                                        maskFilter =
                                            BlurMaskFilter(
                                                blur,
                                                BlurMaskFilter.Blur.NORMAL
                                            )
                                    }

                                drawIntoCanvas { canvas ->

                                    val nativeCanvas =
                                        canvas.nativeCanvas

                                    // Dark raised shadow
                                    nativeCanvas.drawRoundRect(
                                        offset,
                                        offset,
                                        size.width + offset,
                                        size.height + offset,
                                        radius,
                                        radius,
                                        shadowPaint(DarkShadow)
                                    )

                                    // Light highlight
                                    nativeCanvas.drawRoundRect(
                                        -offset,
                                        -offset,
                                        size.width - offset,
                                        size.height - offset,
                                        radius,
                                        radius,
                                        shadowPaint(LightShadow)
                                    )
                                }
                            }
                            .background(
                                OGBackground,
                                RoundedCornerShape(15.dp)
                            )
                            .clickable {
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = "Cancel",
                            fontFamily = SongFont,
                            fontSize = 14.sp,
                            color = SecondaryText
                        )
                    }

                    Spacer(
                        modifier = Modifier.width(12.dp)
                    )

                    // SAVE BUTTON
                    Box(
                        modifier = Modifier
                            .height(46.dp)
                            .drawBehind {

                                val offset = 2.dp.toPx()
                                val blur = 6.dp.toPx()
                                val radius = 15.dp.toPx()

                                fun shadowPaint(
                                    color: Color
                                ): AndroidPaint =
                                    AndroidPaint().apply {
                                        isAntiAlias = true
                                        this.color = color.toArgb()
                                        maskFilter =
                                            BlurMaskFilter(
                                                blur,
                                                BlurMaskFilter.Blur.NORMAL
                                            )
                                    }

                                drawIntoCanvas { canvas ->

                                    val nativeCanvas =
                                        canvas.nativeCanvas

                                    // Dark raised shadow
                                    nativeCanvas.drawRoundRect(
                                        offset,
                                        offset,
                                        size.width + offset,
                                        size.height + offset,
                                        radius,
                                        radius,
                                        shadowPaint(DarkShadow)
                                    )

                                    // Light highlight
                                    nativeCanvas.drawRoundRect(
                                        -offset,
                                        -offset,
                                        size.width - offset,
                                        size.height - offset,
                                        radius,
                                        radius,
                                        shadowPaint(LightShadow)
                                    )
                                }
                            }
                            .background(
                                OGBackground,
                                RoundedCornerShape(15.dp)
                            )
                            .clickable {
                                onSave(playlistName)
                            }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = "Save",
                            fontFamily = SongFont,
                            fontSize = 14.sp,
                            color = OGRed
                        )
                    }
                }
            }
        }
    }
}