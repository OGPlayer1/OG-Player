package com.teja.ogplayer.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.PlaylistPlay

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)

enum class OGNavigationItem {
    Home,
    AllSongs,
    TitleAlbum,
    Artists,
    Playlists,
    Folders,
    Favorites,
    Search
}

@Composable
fun OGQuickNavigation(
    selected: OGNavigationItem,
    onItemSelected: (OGNavigationItem) -> Unit
) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        NavigationIcon(
            item = OGNavigationItem.Home,
            selected = selected == OGNavigationItem.Home,
            onClick = onItemSelected
        )

        NavigationIcon(
            item = OGNavigationItem.AllSongs,
            selected = selected == OGNavigationItem.AllSongs,
            onClick = onItemSelected
        )

        NavigationIcon(
            item = OGNavigationItem.TitleAlbum,
            selected = selected == OGNavigationItem.TitleAlbum,
            onClick = onItemSelected
        )

        NavigationIcon(
            item = OGNavigationItem.Artists,
            selected = selected == OGNavigationItem.Artists,
            onClick = onItemSelected
        )

        NavigationIcon(
            item = OGNavigationItem.Favorites,
            selected = selected == OGNavigationItem.Favorites,
            onClick = onItemSelected
        )

        NavigationIcon(
            item = OGNavigationItem.Playlists,
            selected = selected == OGNavigationItem.Playlists,
            onClick = onItemSelected
        )

        NavigationIcon(
            item = OGNavigationItem.Folders,
            selected = selected == OGNavigationItem.Folders,
            onClick = onItemSelected
        )

        NavigationIcon(
            item = OGNavigationItem.Search,
            selected = selected == OGNavigationItem.Search,
            onClick = onItemSelected
        )
    }
}

@Composable
private fun NavigationIcon(
    item: OGNavigationItem,
    selected: Boolean,
    onClick: (OGNavigationItem) -> Unit
) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .neoShadow(OGShadowDark, OGShadowLight, 5.dp, 15.dp, 20.dp)
            .background(
                color = OGBackground,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable {
                onClick(item)
            },
        contentAlignment = Alignment.Center
    ) {

        Icon(
            imageVector = when (item) {

                OGNavigationItem.Home ->
                    Icons.Default.Home

                OGNavigationItem.AllSongs ->
                    Icons.Default.LibraryMusic

                OGNavigationItem.TitleAlbum ->
                    Icons.Default.Album

                OGNavigationItem.Artists ->
                    Icons.Default.People

                OGNavigationItem.Favorites ->
                    Icons.Default.FavoriteBorder

                OGNavigationItem.Playlists ->
                    Icons.Default.PlaylistPlay

                OGNavigationItem.Folders ->
                    Icons.Default.Folder

                OGNavigationItem.Search ->
                    Icons.Default.Search
            },
            contentDescription = item.name,
            tint = if (selected) {
                OGRed
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.size(25.dp)
        )
    }
}