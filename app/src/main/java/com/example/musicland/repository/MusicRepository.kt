package com.example.musicland.repository

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.example.musicland.data.MusicDataHolder
import com.example.musicland.data.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicRepository(private val context: Context) {

    private val contentResolver: ContentResolver = context.contentResolver

    suspend fun getAllSongs(): List<Song> =
            withContext(Dispatchers.IO) {
                val songs = mutableListOf<Song>()
                val projection =
                        arrayOf(
                                MediaStore.Audio.Media._ID,
                                MediaStore.Audio.Media.TITLE,
                                MediaStore.Audio.Media.ARTIST,
                                MediaStore.Audio.Media.ALBUM,
                                MediaStore.Audio.Media.DURATION,
                                MediaStore.Audio.Media.DATA,
                                MediaStore.Audio.Media.ALBUM_ID,
                                MediaStore.Audio.Media.TRACK,
                                MediaStore.Audio.Media.YEAR
                        )

                val selection =
                        "${MediaStore.Audio.Media.IS_MUSIC} = ? AND ${MediaStore.Audio.Media.DURATION} >= ?"
                val selectionArgs = arrayOf("1", "30000") // Only music files longer than 30 seconds
                val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

                val cursor: Cursor? =
                        contentResolver.query(
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                                projection,
                                selection,
                                selectionArgs,
                                sortOrder
                        )

                cursor?.use {
                    val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val dataColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                    val albumIdColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val trackColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                    val yearColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)

                    while (it.moveToNext()) {
                        val id = it.getLong(idColumn)
                        val title = it.getString(titleColumn) ?: "Unknown Title"
                        val artist = it.getString(artistColumn) ?: "Unknown Artist"
                        val album = it.getString(albumColumn) ?: "Unknown Album"
                        val duration = it.getLong(durationColumn)
                        val data = it.getString(dataColumn)
                        val albumId = it.getLong(albumIdColumn)
                        val track = it.getInt(trackColumn)
                        val year = it.getInt(yearColumn)

                        val uri = Uri.parse(data)
                        val albumArtUri = getAlbumArtUriForSong(albumId, data)

                        Log.d(
                                "MusicRepository",
                                "Song: $title, Album: $album, AlbumId: $albumId, AlbumArtUri: $albumArtUri"
                        )

                        val song =
                                Song(
                                        id = id,
                                        title = title,
                                        artist = artist,
                                        album = album,
                                        duration = duration,
                                        uri = uri,
                                        albumArtUri = albumArtUri,
                                        track = track,
                                        year = year
                                )

                        songs.add(song)
                    }
                }

                return@withContext songs
            }

    private fun getAlbumArtUriForSong(albumId: Long, songPath: String?): Uri? {
        // First try to extract embedded album art from the song file itself
        if (!songPath.isNullOrEmpty()) {
            val embeddedArtUri = getEmbeddedAlbumArt(songPath)
            if (embeddedArtUri != null) {
                return embeddedArtUri
            }
        }

        // Try standard album art
        val albumArtUri = getAlbumArtUri(albumId)
        if (albumArtUri != null) {
            return albumArtUri
        }

        // Final fallback: create unique identifier based on song path
        // This ensures each song gets a different URI even if they're in the same album
        return if (!songPath.isNullOrEmpty()) {
            val pathHash = songPath.hashCode()
            Uri.parse("content://media/external/audio/albumart/song_$pathHash")
        } else {
            null
        }
    }

    private fun getAlbumArtUri(albumId: Long): Uri? {
        return try {
            // Try multiple approaches for album art
            val albumArtUri = Uri.parse("content://media/external/audio/albumart/$albumId")

            // Check if the album art actually exists by querying it
            val cursor =
                    contentResolver.query(
                            MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI,
                            arrayOf(MediaStore.Audio.Albums._ID, MediaStore.Audio.Albums.ALBUM_ART),
                            "${MediaStore.Audio.Albums._ID} = ?",
                            arrayOf(albumId.toString()),
                            null
                    )

            cursor?.use {
                if (it.moveToFirst()) {
                    val artColumn = it.getColumnIndex(MediaStore.Audio.Albums.ALBUM_ART)
                    if (artColumn != -1) {
                        val artPath = it.getString(artColumn)
                        if (!artPath.isNullOrEmpty()) {
                            return Uri.parse("file://$artPath")
                        }
                    }
                }
            }

            // Fallback to the standard content URI
            albumArtUri
        } catch (e: Exception) {
            // Try to get album art from embedded metadata as fallback
            null
        }
    }

    private fun getEmbeddedAlbumArt(songPath: String): Uri? {
        return try {
            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(songPath)
            val artBytes = retriever.embeddedPicture
            retriever.release()

            if (artBytes != null && artBytes.isNotEmpty()) {
                // Create a temporary file with the extracted album art
                try {
                    val cacheDir = context.cacheDir
                    val artFile = java.io.File(cacheDir, "albumart_${songPath.hashCode()}.jpg")
                    artFile.writeBytes(artBytes)
                    Log.d(
                            "MusicRepository",
                            "Cached embedded art for song: ${artFile.absolutePath}"
                    )
                    return Uri.fromFile(artFile)
                } catch (e: Exception) {
                    Log.w("MusicRepository", "Failed to cache embedded art: ${e.message}")
                    // Fallback to content URI
                    val pathHash = songPath.hashCode().toString()
                    return Uri.parse("content://media/external/audio/albumart/$pathHash")
                }
            }

            null
        } catch (e: Exception) {
            Log.w("MusicRepository", "Failed to extract embedded art from $songPath: ${e.message}")
            null
        }
    }

    suspend fun getSongById(id: Long): Song? =
            withContext(Dispatchers.IO) {
                // First try to get from cache
                val cachedSong = MusicDataHolder.getSongById(id)
                if (cachedSong != null) {
                    return@withContext cachedSong
                }

                // If not in cache, query from MediaStore
                val projection =
                        arrayOf(
                                MediaStore.Audio.Media._ID,
                                MediaStore.Audio.Media.TITLE,
                                MediaStore.Audio.Media.ARTIST,
                                MediaStore.Audio.Media.ALBUM,
                                MediaStore.Audio.Media.DURATION,
                                MediaStore.Audio.Media.DATA,
                                MediaStore.Audio.Media.ALBUM_ID,
                                MediaStore.Audio.Media.TRACK,
                                MediaStore.Audio.Media.YEAR
                        )

                val selection = "${MediaStore.Audio.Media._ID} = ?"
                val selectionArgs = arrayOf(id.toString())

                val cursor: Cursor? =
                        contentResolver.query(
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                                projection,
                                selection,
                                selectionArgs,
                                null
                        )

                cursor?.use {
                    if (it.moveToFirst()) {
                        val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                        val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                        val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                        val durationColumn =
                                it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                        val dataColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                        val albumIdColumn =
                                it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                        val trackColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                        val yearColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)

                        val songId = it.getLong(idColumn)
                        val title = it.getString(titleColumn) ?: "Unknown Title"
                        val artist = it.getString(artistColumn) ?: "Unknown Artist"
                        val album = it.getString(albumColumn) ?: "Unknown Album"
                        val duration = it.getLong(durationColumn)
                        val data = it.getString(dataColumn)
                        val albumId = it.getLong(albumIdColumn)
                        val track = it.getInt(trackColumn)
                        val year = it.getInt(yearColumn)

                        val uri = Uri.parse(data)
                        val albumArtUri = getAlbumArtUriForSong(albumId, data)

                        return@withContext Song(
                                id = songId,
                                title = title,
                                artist = artist,
                                album = album,
                                duration = duration,
                                uri = uri,
                                albumArtUri = albumArtUri,
                                track = track,
                                year = year
                        )
                    }
                }

                return@withContext null
            }
}
