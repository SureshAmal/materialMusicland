package com.example.musicland.ui.screen

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.musicland.data.Song
import com.example.musicland.ui.components.CachedAsyncImage
import com.example.musicland.ui.components.StandardTextDisplay
import com.example.musicland.util.PermissionHelper
import com.example.musicland.viewmodel.MusicViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
        viewModel: MusicViewModel,
        onNavigateToPlayer: () -> Unit,
        modifier: Modifier = Modifier,
        showTopBar: Boolean = true
) {
    val context = LocalContext.current
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val originalSongs by viewModel.originalSongs.collectAsStateWithLifecycle()
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    // Handle permissions for different Android versions
    val requiredPermissions = remember { PermissionHelper.getRequiredPermissions() }
    val permissionState = rememberMultiplePermissionsState(permissions = requiredPermissions)

    // Enhanced permission handling with better debugging
    LaunchedEffect(permissionState.allPermissionsGranted, context) {
        PermissionHelper.logPermissionStatus(context)

        val hasPermissions = PermissionHelper.hasRequiredPermissions(context)
        Log.d(
                "MusicLand",
                "Permission check - Helper: $hasPermissions, State: ${permissionState.allPermissionsGranted}"
        )

        // Use the more reliable permission helper
        val actuallyHasPermissions = hasPermissions && permissionState.allPermissionsGranted
        viewModel.setPermissionGranted(actuallyHasPermissions)

        if (actuallyHasPermissions) {
            Log.d("MusicLand", "All permissions granted, loading songs...")
            viewModel.loadSongs()
        } else {
            Log.d("MusicLand", "Permissions not granted")
        }
    }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top App Bar (conditional)
        if (showTopBar) {
            TopAppBar(
                    title = {
                        Text(
                                text = "MusicLand",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    colors =
                            TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                            )
            )
        }

        when {
            !permissionState.allPermissionsGranted -> {
                // Permission request UI
                Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                            text = "Permission Required",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                            text = PermissionHelper.getPermissionExplanation(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                            text = PermissionHelper.getPermissionRationale(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                    )

                    // Debug info
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                            text =
                                    "Debug: SDK ${android.os.Build.VERSION.SDK_INT}, Required: $requiredPermissions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                            onClick = { permissionState.launchMultiplePermissionRequest() },
                            colors =
                                    ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                    )
                    ) { Text("Grant Permission") }
                }
            }
            isLoading -> {
                // Loading state
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                                text = "Loading music...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            originalSongs.isEmpty() -> {
                // Empty state
                Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outline
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                            text = "No Music Found",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                            text = "Add some music to your device and try again.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                    )
                }
            }
            originalSongs.isNotEmpty() -> {
                // Main content with search and song list
                Column(modifier = Modifier.fillMaxSize()) {
                    // Search Bar - always visible when there are songs in the library
                    SearchBar(
                            query = searchQuery,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onClearQuery = { viewModel.clearSearch() },
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                    )

                    // Song List or Empty States
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            songs.isEmpty() && searchQuery.isNotBlank() -> {
                                // No search results
                                Column(
                                        modifier = Modifier.fillMaxSize().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                            tint = MaterialTheme.colorScheme.outline
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Text(
                                            text = "No Results Found",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                            text = "Try different keywords or clear your search.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(24.dp))

                                    OutlinedButton(onClick = { viewModel.clearSearch() }) {
                                        Text("Show All Songs")
                                    }
                                }
                            }
                            songs.isEmpty() -> {
                                // No search results found (but original library has songs)
                                Column(
                                        modifier = Modifier.fillMaxSize().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                            tint = MaterialTheme.colorScheme.outline
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Text(
                                            text =
                                                    if (searchQuery.isNotBlank()) "No Results Found"
                                                    else "Start Searching",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                            text =
                                                    if (searchQuery.isNotBlank())
                                                            "Try different keywords or view all songs."
                                                    else
                                                            "You have ${originalSongs.size} songs. Use the search bar above to find specific tracks.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                    )

                                    if (searchQuery.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(24.dp))

                                        OutlinedButton(onClick = { viewModel.clearSearch() }) {
                                            Text("Show All ${originalSongs.size} Songs")
                                        }
                                    }
                                }
                            }
                            else -> {
                                LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding =
                                                PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    items(items = songs, key = { it.id }) { song ->
                                        SongItem(
                                                song = song,
                                                isCurrentSong = currentSong?.id == song.id,
                                                onClick = {
                                                    viewModel.setPlaylist(
                                                            songs,
                                                            songs.indexOf(song)
                                                    )
                                                    viewModel.playSong(song)
                                                },
                                                modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    }

                                    // Add bottom padding to account for currently playing section
                                    if (currentSong != null) {
                                        item { Spacer(modifier = Modifier.height(80.dp)) }
                                    }
                                }
                            }
                        }

                        // Currently playing song at bottom
                        currentSong?.let { song ->
                            CurrentlyPlayingSection(
                                    song = song,
                                    onTap = { onNavigateToPlayer() },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
            else -> {
                // This shouldn't happen, but just in case
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Something went wrong. Please restart the app.")
                }
            }
        }
    }
}

@Composable
fun SongItem(
        song: Song,
        isCurrentSong: Boolean,
        onClick: () -> Unit,
        modifier: Modifier = Modifier
) {
    Card(
            modifier = modifier.fillMaxWidth().clickable { onClick() },
            colors =
                    CardDefaults.cardColors(
                            containerColor =
                                    if (isCurrentSong) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                    ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            // Album art
            Box(
                    modifier =
                            Modifier.size(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
            ) {
                CachedAsyncImage(
                        model = song.albumArtUri,
                        contentDescription = "Album art",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        cacheKey = "song_${song.id}_album_art",
                        placeholderSize = 32.dp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Song details
            Column(modifier = Modifier.weight(1f)) {
                StandardTextDisplay(
                        text = song.title,
                        textStyle = MaterialTheme.typography.bodyLarge,
                        color =
                                if (isCurrentSong) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isCurrentSong) FontWeight.SemiBold else FontWeight.Normal,
                        enableMarquee = false
                )

                Spacer(modifier = Modifier.height(4.dp))

                StandardTextDisplay(
                        text = song.getArtistAndAlbum(),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        color =
                                if (isCurrentSong)
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(
                                                alpha = 0.7f
                                        )
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                        enableMarquee = false
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Duration
            Text(
                    text = song.getDisplayDuration(),
                    style = MaterialTheme.typography.bodySmall,
                    color =
                            if (isCurrentSong)
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CurrentlyPlayingSection(song: Song, onTap: () -> Unit, modifier: Modifier = Modifier) {
    Card(
            modifier = modifier.fillMaxWidth().padding(16.dp),
            colors =
                    CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            onClick = onTap
    ) {
        Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            // Album art
            Box(
                    modifier =
                            Modifier.size(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
            ) {
                CachedAsyncImage(
                        model = song.albumArtUri,
                        contentDescription = "Album art",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        cacheKey = "song_${song.id}_album_art_mini",
                        placeholderSize = 24.dp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Song details
            Column(modifier = Modifier.weight(1f)) {
                StandardTextDisplay(
                        text = song.title,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        enableMarquee = true
                )

                Spacer(modifier = Modifier.height(2.dp))
                StandardTextDisplay(
                        text = song.getArtistAndAlbum(),
                        textStyle = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        enableMarquee = true
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBar(
        query: String,
        onQueryChange: (String) -> Unit,
        onClearQuery: () -> Unit,
        modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = modifier,
            placeholder = {
                Text(
                        text = "Search songs, artists, albums...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint =
                                if (query.isNotEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                            onClick = {
                                onClearQuery()
                                keyboardController?.hide()
                            }
                    ) {
                        Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
            colors =
                    OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
            shape = RoundedCornerShape(12.dp)
    )
}
