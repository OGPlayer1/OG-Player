package com.teja.ogplayer.ui.components

object PlayerNav {
    var open: () -> Unit = {}
    var openEqualizer: () -> Unit = {}

    var openSettings: () -> Unit = {}

    var openAlbum: (Long) -> Unit = {}
    var openArtist: (String) -> Unit = {}
}