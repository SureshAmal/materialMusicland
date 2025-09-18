package com.example.musicland.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Singleton data holder to persist music data across navigation and prevent unnecessary reloading
 */
object MusicDataHolder {

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _lastLoadTime = MutableStateFlow(0L)
    val lastLoadTime: StateFlow<Long> = _lastLoadTime.asStateFlow()

    // Cache duration in milliseconds (5 minutes)
    private const val CACHE_DURATION = 5 * 60 * 1000L

    var isInitialized: Boolean = false
        private set

    fun setSongs(songList: List<Song>) {
        _songs.value = songList
        _lastLoadTime.value = System.currentTimeMillis()
        isInitialized = true
    }

    fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }

    fun isCacheValid(): Boolean {
        return isInitialized &&
                _songs.value.isNotEmpty() &&
                (System.currentTimeMillis() - _lastLoadTime.value) < CACHE_DURATION
    }

    fun getSongs(): List<Song> {
        return _songs.value
    }

    fun getSongById(id: Long): Song? {
        return _songs.value.find { it.id == id }
    }

    fun clearCache() {
        _songs.value = emptyList()
        _lastLoadTime.value = 0L
        isInitialized = false
    }

    fun refreshIfNeeded(): Boolean {
        return !isCacheValid()
    }
}
