package com.example.musicland.viewmodel

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.musicland.data.MusicDataHolder
import com.example.musicland.data.Song
import com.example.musicland.repository.MusicRepository
import com.example.musicland.service.MusicService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicViewModel(private val context: Context, private val musicRepository: MusicRepository) :
        ViewModel() {

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Original songs from MusicDataHolder
    val originalSongs: StateFlow<List<Song>> = MusicDataHolder.songs

    val songs: StateFlow<List<Song>> =
            combine(MusicDataHolder.songs, _searchQuery) { allSongs, query ->
                        if (query.isBlank()) {
                            allSongs
                        } else {
                            allSongs.filter { song ->
                                song.title.contains(query, ignoreCase = true) ||
                                        song.artist.contains(query, ignoreCase = true) ||
                                        song.album.contains(query, ignoreCase = true)
                            }
                        }
                    }
                    .stateIn(
                            scope = viewModelScope,
                            started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
                            initialValue = emptyList()
                    )

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    val isLoading: StateFlow<Boolean> = MusicDataHolder.isLoading

    private val _permissionGranted = MutableStateFlow(false)
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _currentPlaylist = MutableStateFlow<List<Song>>(emptyList())
    val currentPlaylist: StateFlow<List<Song>> = _currentPlaylist.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _hasNextTrack = MutableStateFlow(false)
    val hasNextTrack: StateFlow<Boolean> = _hasNextTrack.asStateFlow()

    private val _hasPreviousTrack = MutableStateFlow(false)
    val hasPreviousTrack: StateFlow<Boolean> = _hasPreviousTrack.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    init {
        initializeMediaController()
        checkPermissionsAndLoadSongs()
    }

    private fun checkPermissionsAndLoadSongs() {
        val hasPermission =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_MEDIA_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED
                }

        _permissionGranted.value = hasPermission
        if (hasPermission) {
            loadSongs()
        } else {
            MusicDataHolder.setLoading(false)
        }
    }

    private fun initializeMediaController() {
        val sessionToken = SessionToken(context, ComponentName(context, MusicService::class.java))

        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener(
                {
                    mediaController = controllerFuture?.get()
                    setupPlayerListener()
                },
                MoreExecutors.directExecutor()
        )
    }

    private fun setupPlayerListener() {
        mediaController?.addListener(
                object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                        if (isPlaying) {
                            startPositionUpdate()
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        mediaItem?.let { item ->
                            viewModelScope.launch {
                                val songId = item.mediaId.toLongOrNull()
                                if (songId != null) {
                                    val song = musicRepository.getSongById(songId)
                                    _currentSong.value = song
                                } else {
                                    // Fallback: try to find song by metadata
                                    item.mediaMetadata.let { metadata ->
                                        val title = metadata.title?.toString()
                                        val artist = metadata.artist?.toString()
                                        if (!title.isNullOrEmpty()) {
                                            val foundSong =
                                                    MusicDataHolder.getSongs().find { song ->
                                                        song.title == title && song.artist == artist
                                                    }
                                            _currentSong.value = foundSong
                                        }
                                    }
                                }

                                // Update current index when song transitions
                                _currentSong.value?.let { currentSong ->
                                    val playlist = _currentPlaylist.value
                                    val newIndex = playlist.indexOfFirst { it.id == currentSong.id }
                                    if (newIndex != -1) {
                                        _currentIndex.value = newIndex
                                        updateNavigationStates()
                                    }
                                }
                            }
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_ENDED -> {
                                // Song finished, handle auto-advance based on repeat mode
                                handleSongEnded()
                            }
                            Player.STATE_READY -> {
                                // Player is ready to play
                            }
                            Player.STATE_BUFFERING -> {
                                // Player is buffering
                            }
                            Player.STATE_IDLE -> {
                                // Player is idle
                            }
                        }
                    }

                    override fun onRepeatModeChanged(repeatMode: Int) {
                        _repeatMode.value = repeatMode
                    }

                    override fun onPositionDiscontinuity(
                            oldPosition: Player.PositionInfo,
                            newPosition: Player.PositionInfo,
                            reason: Int
                    ) {
                        _currentPosition.value = newPosition.positionMs
                    }
                }
        )
    }

    private fun startPositionUpdate() {
        viewModelScope.launch {
            while (_isPlaying.value) {
                mediaController?.let { controller ->
                    _currentPosition.value = controller.currentPosition
                }
                kotlinx.coroutines.delay(1000)
            }
        }
    }

    fun loadSongs() {
        viewModelScope.launch {
            try {
                // Check if we need to refresh the cache
                if (!MusicDataHolder.refreshIfNeeded()) {
                    // Cache is still valid, no need to reload
                    Log.d("MusicViewModel", "Cache is still valid, skipping reload")
                    return@launch
                }

                Log.d("MusicViewModel", "Starting to load songs...")
                MusicDataHolder.setLoading(true)

                val allSongs = musicRepository.getAllSongs()
                Log.d("MusicViewModel", "Loaded ${allSongs.size} songs from repository")

                if (allSongs.isNotEmpty()) {
                    MusicDataHolder.setSongs(allSongs)
                    Log.d("MusicViewModel", "Successfully set songs in data holder")

                    // Preload images for better performance
                    allSongs.take(20).forEach { song -> // Limit preloading to first 20 songs
                        if (song.albumArtUri != null) {
                            // Preload in background - implementation can be added later
                        }
                    }
                } else {
                    Log.w("MusicViewModel", "No songs found on device")
                    MusicDataHolder.setSongs(emptyList())
                }
            } catch (e: SecurityException) {
                Log.e(
                        "MusicViewModel",
                        "Security exception while loading songs - permissions may be missing",
                        e
                )
                MusicDataHolder.setSongs(emptyList())
                _permissionGranted.value = false
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Unexpected error while loading songs", e)
                MusicDataHolder.setSongs(emptyList())
            } finally {
                MusicDataHolder.setLoading(false)
                Log.d("MusicViewModel", "Finished loading songs")
            }
        }
    }

    fun playSong(song: Song) {
        try {
            mediaController?.let { controller ->
                Log.d("MusicViewModel", "Playing song: ${song.title}")

                val mediaItem =
                        MediaItem.Builder()
                                .setMediaId(song.id.toString())
                                .setUri(song.uri)
                                .setMediaMetadata(
                                        androidx.media3.common.MediaMetadata.Builder()
                                                .setTitle(song.title)
                                                .setArtist(song.artist)
                                                .setAlbumTitle(song.album)
                                                .build()
                                )
                                .build()

                controller.setMediaItem(mediaItem)
                controller.prepare()
                controller.play()
                _currentSong.value = song

                // Update current index if song is in current playlist
                val playlist = _currentPlaylist.value
                val songIndex = playlist.indexOfFirst { it.id == song.id }
                if (songIndex != -1) {
                    _currentIndex.value = songIndex
                    updateNavigationStates()
                }

                // Also check if we need to update from the data holder
                if (playlist.isEmpty() && MusicDataHolder.getSongs().isNotEmpty()) {
                    setPlaylist(MusicDataHolder.getSongs(), 0)
                }
            }
                    ?: run { Log.w("MusicViewModel", "MediaController is null, cannot play song") }
        } catch (e: Exception) {
            Log.e("MusicViewModel", "Error playing song: ${song.title}", e)
        }
    }

    fun playPause() {
        mediaController?.let { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                controller.play()
            }
        }
    }

    fun skipToNext() {
        val playlist = _currentPlaylist.value
        val currentIdx = _currentIndex.value

        Log.d(
                "MusicViewModel",
                "skipToNext called - playlist size: ${playlist.size}, currentIdx: $currentIdx"
        )

        if (playlist.isNotEmpty() && currentIdx < playlist.size - 1) {
            val nextIndex = currentIdx + 1
            val nextSong = playlist[nextIndex]
            Log.d("MusicViewModel", "Playing next song: ${nextSong.title} at index $nextIndex")
            _currentIndex.value = nextIndex
            playSong(nextSong)
        } else {
            Log.d("MusicViewModel", "Using MediaController fallback for next")
            // Fallback to MediaController if available
            mediaController?.let { controller ->
                if (controller.hasNextMediaItem()) {
                    controller.seekToNext()
                } else {
                    Log.d("MusicViewModel", "No next media item available")
                }
            }
                    ?: Log.d("MusicViewModel", "MediaController is null")
        }
    }

    fun skipToPrevious() {
        val playlist = _currentPlaylist.value
        val currentIdx = _currentIndex.value

        Log.d(
                "MusicViewModel",
                "skipToPrevious called - playlist size: ${playlist.size}, currentIdx: $currentIdx"
        )

        if (playlist.isNotEmpty() && currentIdx > 0) {
            val previousIndex = currentIdx - 1
            val previousSong = playlist[previousIndex]
            Log.d(
                    "MusicViewModel",
                    "Playing previous song: ${previousSong.title} at index $previousIndex"
            )
            _currentIndex.value = previousIndex
            playSong(previousSong)
        } else {
            Log.d("MusicViewModel", "Using MediaController fallback for previous")
            // Fallback to MediaController if available
            mediaController?.let { controller ->
                if (controller.hasPreviousMediaItem()) {
                    controller.seekToPrevious()
                } else {
                    Log.d("MusicViewModel", "No previous media item available")
                }
            }
                    ?: Log.d("MusicViewModel", "MediaController is null")
        }
    }

    fun seekTo(position: Long) {
        mediaController?.seekTo(position)
    }

    fun setPlaylist(songs: List<Song>, startIndex: Int = 0) {
        _currentPlaylist.value = songs
        _currentIndex.value = startIndex
        updateNavigationStates()

        mediaController?.let { controller ->
            val mediaItems =
                    songs.map { song ->
                        MediaItem.Builder()
                                .setMediaId(song.id.toString())
                                .setUri(song.uri)
                                .setMediaMetadata(
                                        androidx.media3.common.MediaMetadata.Builder()
                                                .setTitle(song.title)
                                                .setArtist(song.artist)
                                                .setAlbumTitle(song.album)
                                                .build()
                                )
                                .build()
                    }

            controller.setMediaItems(mediaItems, startIndex, 0)
            controller.prepare()
        }
    }

    private fun updateNavigationStates() {
        val playlist = _currentPlaylist.value
        val currentIdx = _currentIndex.value

        _hasNextTrack.value = playlist.isNotEmpty() && currentIdx < playlist.size - 1
        _hasPreviousTrack.value = playlist.isNotEmpty() && currentIdx > 0

        Log.d(
                "MusicViewModel",
                "Navigation states updated - hasNext: ${_hasNextTrack.value}, hasPrevious: ${_hasPreviousTrack.value}"
        )
        Log.d("MusicViewModel", "Playlist size: ${playlist.size}, current index: $currentIdx")
    }

    fun setPermissionGranted(granted: Boolean) {
        Log.d("MusicViewModel", "Permission granted status changed to: $granted")
        _permissionGranted.value = granted
        if (granted) {
            Log.d("MusicViewModel", "Permissions granted, loading songs")
            loadSongs()
        } else {
            Log.d("MusicViewModel", "Permissions not granted, clearing cache")
            MusicDataHolder.clearCache()
            MusicDataHolder.setLoading(false)
            _currentSong.value = null
        }
    }

    // Search functionality
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    private fun handleSongEnded() {
        when (_repeatMode.value) {
            Player.REPEAT_MODE_ONE -> {
                // Repeat current song
                mediaController?.seekTo(0)
                mediaController?.play()
            }
            Player.REPEAT_MODE_ALL -> {
                // Go to next song, or loop back to first if at end
                if (_hasNextTrack.value) {
                    skipToNext()
                } else {
                    // Go back to first song in playlist
                    val playlist = _currentPlaylist.value
                    if (playlist.isNotEmpty()) {
                        _currentIndex.value = 0
                        playSong(playlist[0])
                    }
                }
            }
            Player.REPEAT_MODE_OFF -> {
                // Normal behavior - play next if available, otherwise stop
                if (_hasNextTrack.value) {
                    skipToNext()
                } else {
                    _isPlaying.value = false
                }
            }
        }
    }

    fun toggleRepeatMode() {
        mediaController?.let { controller ->
            val currentMode = controller.repeatMode
            val nextMode =
                    when (currentMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
            controller.repeatMode = nextMode
            _repeatMode.value = nextMode
        }
    }

    override fun onCleared() {
        super.onCleared()
        mediaController?.release()
        controllerFuture?.let { future -> MediaController.releaseFuture(future) }
    }
}

class MusicViewModelFactory(
        private val context: Context,
        private val musicRepository: MusicRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MusicViewModel::class.java)) {
            return MusicViewModel(context, musicRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
