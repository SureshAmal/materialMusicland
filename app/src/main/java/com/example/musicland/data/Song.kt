package com.example.musicland.data

import android.net.Uri

data class Song(
        val id: Long,
        val title: String,
        val artist: String,
        val album: String,
        val duration: Long,
        val uri: Uri,
        val albumArtUri: Uri? = null,
        val track: Int = 0,
        val year: Int = 0
) {
    fun getDisplayDuration(): String {
        val minutes = duration / 1000 / 60
        val seconds = (duration / 1000) % 60
        return String.format("%d:%02d", minutes, seconds)
    }

    fun getArtistAndAlbum(): String {
        return if (album.isNotBlank()) "$artist • $album" else artist
    }
}
