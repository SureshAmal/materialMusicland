package com.example.musicland.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.collection.LruCache
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImageCache private constructor(context: Context) {

    companion object {
        @Volatile private var INSTANCE: ImageCache? = null

        fun getInstance(context: Context): ImageCache {
            return INSTANCE
                    ?: synchronized(this) {
                        INSTANCE ?: ImageCache(context.applicationContext).also { INSTANCE = it }
                    }
        }

        private const val MEMORY_CACHE_SIZE = 10 * 1024 * 1024 // 10MB
        private const val DISK_CACHE_DIR = "album_art_cache"
    }

    private val memoryCache = LruCache<String, Bitmap>(MEMORY_CACHE_SIZE)
    private val diskCacheDir = File(context.cacheDir, DISK_CACHE_DIR)

    init {
        if (!diskCacheDir.exists()) {
            diskCacheDir.mkdirs()
        }
    }

    suspend fun getImage(key: String, uri: Uri?): Bitmap? =
            withContext(Dispatchers.IO) {
                if (uri == null) return@withContext null

                val cacheKey = generateCacheKey(key)

                // Check memory cache first
                memoryCache.get(cacheKey)?.let {
                    return@withContext it
                }

                // Check disk cache
                val diskFile = File(diskCacheDir, cacheKey)
                if (diskFile.exists()) {
                    try {
                        val bitmap = BitmapFactory.decodeStream(FileInputStream(diskFile))
                        if (bitmap != null) {
                            memoryCache.put(cacheKey, bitmap)
                            return@withContext bitmap
                        }
                    } catch (e: Exception) {
                        // If failed to read from disk, delete corrupted file
                        diskFile.delete()
                    }
                }

                // Load from original URI and cache it
                try {
                    val bitmap =
                            when (uri.scheme) {
                                "content" -> {
                                    BitmapFactory.decodeStream(
                                            context.contentResolver.openInputStream(uri)
                                    )
                                }
                                "file" -> {
                                    BitmapFactory.decodeFile(uri.path)
                                }
                                else -> null
                            }

                    if (bitmap != null) {
                        // Cache to memory
                        memoryCache.put(cacheKey, bitmap)

                        // Cache to disk
                        try {
                            FileOutputStream(diskFile).use { out ->
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                            }
                        } catch (e: Exception) {
                            // Ignore disk cache errors
                        }
                    }

                    return@withContext bitmap
                } catch (e: Exception) {
                    return@withContext null
                }
            }

    fun getCachedImage(key: String): Bitmap? {
        return memoryCache.get(generateCacheKey(key))
    }

    fun preloadImage(key: String, uri: Uri?) {
        // Launch background loading without blocking
        if (uri != null) {
            kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) { getImage(key, uri) }
        }
    }

    fun clearMemoryCache() {
        memoryCache.evictAll()
    }

    fun clearDiskCache() {
        try {
            diskCacheDir.listFiles()?.forEach { it.delete() }
        } catch (e: Exception) {
            // Ignore cleanup errors
        }
    }

    private fun generateCacheKey(key: String): String {
        return try {
            val digest = MessageDigest.getInstance("MD5")
            val hash = digest.digest(key.toByteArray())
            hash.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            key.hashCode().toString()
        }
    }

    private val context: Context = context
}
