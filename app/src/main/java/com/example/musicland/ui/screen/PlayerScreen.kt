package com.example.musicland.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.musicland.data.Song
import com.example.musicland.ui.components.CachedAsyncImage
import com.example.musicland.ui.components.SongMarqueeText
import com.example.musicland.viewmodel.MusicViewModel
import kotlin.math.abs
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
        viewModel: MusicViewModel,
        onNavigateBack: () -> Unit,
        modifier: Modifier = Modifier
) {
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
    val hasNextTrack by viewModel.hasNextTrack.collectAsStateWithLifecycle()
    val hasPreviousTrack by viewModel.hasPreviousTrack.collectAsStateWithLifecycle()

    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val verticalDragOffset = remember { Animatable(0f) }

    currentSong?.let { song ->
        Box(modifier = modifier.fillMaxSize()) {
            // Blurred album art background
            CachedAsyncImage(
                    model = song.albumArtUri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().scale(1.3f).blur(radius = 30.dp).alpha(0.8f),
                    contentScale = ContentScale.Crop,
                    cacheKey = "song_${song.id}_background_blur",
                    placeholderSize = 100.dp
            )

            // Dynamic overlay for better text readability
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .background(
                                            brush =
                                                    Brush.verticalGradient(
                                                            colors =
                                                                    listOf(
                                                                            MaterialTheme
                                                                                    .colorScheme
                                                                                    .surface.copy(
                                                                                    alpha = 0.2f
                                                                            ),
                                                                            MaterialTheme
                                                                                    .colorScheme
                                                                                    .background
                                                                                    .copy(
                                                                                            alpha =
                                                                                                    0.7f
                                                                                    ),
                                                                            MaterialTheme
                                                                                    .colorScheme
                                                                                    .surface.copy(
                                                                                    alpha = 0.5f
                                                                            )
                                                                    )
                                                    )
                                    )
            )

            Column(
                    modifier =
                            Modifier.fillMaxSize().pointerInput(Unit) {
                                var totalDragY = 0f
                                detectDragGestures(
                                        onDragStart = { totalDragY = 0f },
                                        onDragEnd = {
                                            scope.launch {
                                                // Only navigate if significant vertical swipe
                                                // down
                                                if (totalDragY > 150f) {
                                                    hapticFeedback.performHapticFeedback(
                                                            HapticFeedbackType.LongPress
                                                    )
                                                    onNavigateBack()
                                                }
                                                // Reset visual indicator
                                                verticalDragOffset.animateTo(0f, tween(200))
                                            }
                                        }
                                ) { _, dragAmount ->
                                    scope.launch {
                                        // Accumulate vertical drag only for downward swipes
                                        if (dragAmount.y > 0) {
                                            totalDragY += dragAmount.y
                                            // Visual feedback for vertical drag
                                            val clampedDrag = (totalDragY * 0.3f).coerceAtMost(50f)
                                            verticalDragOffset.snapTo(clampedDrag)
                                        } else {
                                            totalDragY = 0f // Reset on upward movement
                                            verticalDragOffset.snapTo(0f)
                                        }
                                    }
                                }
                            }
            ) {
                // Vertical swipe indicator
                if (verticalDragOffset.value > 10f) {
                    Box(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            contentAlignment = Alignment.TopCenter
                    ) {
                        Card(
                                colors =
                                        CardDefaults.cardColors(
                                                containerColor =
                                                        MaterialTheme.colorScheme.primary.copy(
                                                                alpha = 0.9f
                                                        )
                                        )
                        ) {
                            Row(
                                    modifier =
                                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                        "Back to Home",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                // Top Bar with Back Button
                TopAppBar(
                        title = { Text("Now Playing") },
                        navigationIcon = {
                            IconButton(onClick = onNavigateBack) {
                                Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        colors =
                                TopAppBarDefaults.topAppBarColors(
                                        containerColor = Color.Transparent
                                )
                )

                // Main content
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(32.dp))

                        // Album Art Section with swipe gestures
                        SwipeableAlbumArtSection(
                                song = song,
                                isPlaying = isPlaying,
                                hasNextTrack = hasNextTrack,
                                hasPreviousTrack = hasPreviousTrack,
                                onNext = { viewModel.skipToNext() },
                                onPrevious = { viewModel.skipToPrevious() },
                                hapticFeedback = hapticFeedback
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        // Song Info with Marquee
                        SongInfoSection(song = song)

                        Spacer(modifier = Modifier.height(32.dp))

                        // Progress Bar
                        ProgressSection(
                                currentPosition = currentPosition,
                                duration = song.duration,
                                onSeek = { viewModel.seekTo(it) }
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        // Control Buttons
                        ControlSection(
                                isPlaying = isPlaying,
                                hasNextTrack = hasNextTrack,
                                hasPreviousTrack = hasPreviousTrack,
                                onPlayPause = { viewModel.playPause() },
                                onNext = { viewModel.skipToNext() },
                                onPrevious = { viewModel.skipToPrevious() }
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
                ?: run {
                    // No song selected state
                    Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                                text = "No Song Playing",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                                text = "Select a song from your library to start playing",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(onClick = onNavigateBack) { Text("Go to Library") }
                    }

                    // Back button for empty state
                    TopAppBar(
                            title = {},
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) {
                                    Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            colors =
                                    TopAppBarDefaults.topAppBarColors(
                                            containerColor = Color.Transparent
                                    )
                    )
                }
    }
}

@Composable
private fun SwipeableAlbumArtSection(
        song: Song,
        isPlaying: Boolean,
        hasNextTrack: Boolean,
        hasPreviousTrack: Boolean,
        onNext: () -> Unit,
        onPrevious: () -> Unit,
        hapticFeedback: androidx.compose.ui.hapticfeedback.HapticFeedback,
        modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val swipeThreshold = 100f

    val scale by
            animateFloatAsState(
                    targetValue = if (isPlaying) 1.05f else 1f,
                    animationSpec = tween(durationMillis = 1000),
                    label = "album_art_scale"
            )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Card(
                modifier =
                        Modifier.size(300.dp)
                                .scale(scale)
                                .offset(x = offsetX.value.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                            onDragEnd = {
                                                scope.launch {
                                                    val finalOffset = offsetX.value
                                                    when {
                                                        finalOffset < -swipeThreshold &&
                                                                hasNextTrack -> {
                                                            hapticFeedback.performHapticFeedback(
                                                                    HapticFeedbackType.LongPress
                                                            )
                                                            onNext()
                                                        }
                                                        finalOffset > swipeThreshold &&
                                                                hasPreviousTrack -> {
                                                            hapticFeedback.performHapticFeedback(
                                                                    HapticFeedbackType.LongPress
                                                            )
                                                            onPrevious()
                                                        }
                                                    }
                                                    // Always return to center
                                                    offsetX.animateTo(0f, tween(300))
                                                }
                                            }
                                    ) { _, dragAmount ->
                                        scope.launch {
                                            val newOffset = offsetX.value + dragAmount.x * 0.5f
                                            val maxOffset = 150f
                                            val clampedOffset =
                                                    newOffset.coerceIn(-maxOffset, maxOffset)
                                            offsetX.snapTo(clampedOffset)

                                            // Haptic feedback at threshold
                                            if (abs(clampedOffset) > swipeThreshold) {
                                                if ((clampedOffset < 0 && hasNextTrack) ||
                                                                (clampedOffset > 0 &&
                                                                        hasPreviousTrack)
                                                ) {
                                                    hapticFeedback.performHapticFeedback(
                                                            HapticFeedbackType.TextHandleMove
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                shape = RoundedCornerShape(24.dp)
        ) {
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
            ) {
                CachedAsyncImage(
                        model = song.albumArtUri,
                        contentDescription = "Album art",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        cacheKey = "song_${song.id}_album_art_large",
                        placeholderSize = 80.dp
                )
            }
        }

        // Swipe indicators
        if (abs(offsetX.value) > 50f) {
            if (offsetX.value < 0 && hasNextTrack) {
                Card(
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 32.dp),
                        colors =
                                CardDefaults.cardColors(
                                        containerColor =
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                                )
                ) {
                    Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                                Icons.Default.SkipNext,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                                "Next",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else if (offsetX.value > 0 && hasPreviousTrack) {
                Card(
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 32.dp),
                        colors =
                                CardDefaults.cardColors(
                                        containerColor =
                                                MaterialTheme.colorScheme.secondary.copy(
                                                        alpha = 0.9f
                                                )
                                )
                ) {
                    Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                                "Previous",
                                color = MaterialTheme.colorScheme.onSecondary,
                                style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SongInfoSection(song: Song, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        SongMarqueeText(
                text = song.title,
                textStyle = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                enableMarqueeForShortText = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        SongMarqueeText(
                text = song.artist,
                textStyle = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                enableMarqueeForShortText = true
        )

        if (song.album.isNotBlank() && song.album != "Unknown Album") {
            Spacer(modifier = Modifier.height(4.dp))
            SongMarqueeText(
                    text = song.album,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    enableMarqueeForShortText = true
            )
        }
    }
}

@Composable
private fun ProgressSection(
        currentPosition: Long,
        duration: Long,
        onSeek: (Long) -> Unit,
        modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        val progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f

        Slider(
                value = progress,
                onValueChange = { newProgress -> onSeek((newProgress * duration).toLong()) },
                modifier = Modifier.fillMaxWidth(),
                colors =
                        SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor =
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
                        )
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                    text = formatTime(currentPosition),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                    text = formatTime(duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ControlSection(
        isPlaying: Boolean,
        hasNextTrack: Boolean,
        hasPreviousTrack: Boolean,
        onPlayPause: () -> Unit,
        onNext: () -> Unit,
        onPrevious: () -> Unit,
        modifier: Modifier = Modifier
) {
    val playPauseScale by
            animateFloatAsState(
                    targetValue = if (isPlaying) 1.1f else 1f,
                    animationSpec = tween(durationMillis = 200),
                    label = "play_pause_scale"
            )

    Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
                onClick = onPrevious,
                enabled = hasPreviousTrack,
                modifier = Modifier.size(64.dp)
        ) {
            Icon(
                    Icons.Default.SkipPrevious,
                    contentDescription = "Previous",
                    modifier = Modifier.size(32.dp),
                    tint =
                            if (hasPreviousTrack) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }

        FloatingActionButton(
                onClick = onPlayPause,
                modifier = Modifier.size(72.dp).scale(playPauseScale),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(36.dp)
            )
        }

        IconButton(onClick = onNext, enabled = hasNextTrack, modifier = Modifier.size(64.dp)) {
            Icon(
                    Icons.Default.SkipNext,
                    contentDescription = "Next",
                    modifier = Modifier.size(32.dp),
                    tint =
                            if (hasNextTrack) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val seconds = (milliseconds / 1000) % 60
    val minutes = (milliseconds / (1000 * 60)) % 60
    return String.format("%d:%02d", minutes, seconds)
}
