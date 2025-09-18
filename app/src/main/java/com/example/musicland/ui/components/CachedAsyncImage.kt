package com.example.musicland.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.musicland.util.ImageCache
import kotlinx.coroutines.launch

@Composable
fun CachedAsyncImage(
        model: Uri?,
        contentDescription: String?,
        modifier: Modifier = Modifier,
        contentScale: ContentScale = ContentScale.Fit,
        cacheKey: String = model?.toString() ?: "",
        showPlaceholder: Boolean = true,
        showLoading: Boolean = true,
        placeholderSize: androidx.compose.ui.unit.Dp = 24.dp
) {
    val context = LocalContext.current
    val imageCache = remember { ImageCache.getInstance(context) }
    var bitmap by remember(cacheKey) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(cacheKey) { mutableStateOf(false) }
    var hasError by remember(cacheKey) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Check cache first
    LaunchedEffect(cacheKey) {
        if (model == null || cacheKey.isEmpty()) {
            hasError = true
            return@LaunchedEffect
        }

        // Check if already cached in memory
        val cachedBitmap = imageCache.getCachedImage(cacheKey)
        if (cachedBitmap != null) {
            bitmap = cachedBitmap
            return@LaunchedEffect
        }

        // Load from cache or original source
        isLoading = true
        scope.launch {
            try {
                val loadedBitmap = imageCache.getImage(cacheKey, model)
                if (loadedBitmap != null) {
                    bitmap = loadedBitmap
                    hasError = false
                } else {
                    hasError = true
                }
            } catch (e: Exception) {
                hasError = true
            } finally {
                isLoading = false
            }
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            bitmap != null -> {
                Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = contentDescription,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = contentScale
                )
            }
            isLoading && showLoading -> {
                LoadingIndicator()
            }
            hasError && showPlaceholder -> {
                PlaceholderIcon(placeholderSize)
            }
            else -> {
                PlaceholderIcon(placeholderSize)
            }
        }
    }
}

@Composable
private fun LoadingIndicator() {
    CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp
    )
}

@Composable
private fun PlaceholderIcon(size: androidx.compose.ui.unit.Dp = 24.dp) {
    Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(size)
    )
}
