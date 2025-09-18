package com.example.musicland

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.musicland.repository.MusicRepository
import com.example.musicland.ui.screen.HomeScreen
import com.example.musicland.ui.screen.PlayerScreen
import com.example.musicland.ui.theme.MusicLandTheme
import com.example.musicland.viewmodel.MusicViewModel
import com.example.musicland.viewmodel.MusicViewModelFactory
import com.example.musicland.viewmodel.SettingsViewModel
import com.example.musicland.viewmodel.SettingsViewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var navigationController: NavHostController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val settingsViewModel: SettingsViewModel =
                    viewModel(factory = SettingsViewModelFactory(context))
            val isDarkMode by settingsViewModel.isDarkMode.collectAsState()

            MusicLandTheme(darkTheme = isDarkMode) {
                Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                ) {
                    MusicLandApp(
                            settingsViewModel = settingsViewModel,
                            initialIntent = intent,
                            onNavControllerReady = { navController ->
                                navigationController = navController
                            }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        // Handle notification click when app is already running
        if (intent.getStringExtra("navigate_to") == "player") {
            navigationController?.navigate("player") { popUpTo("home") { inclusive = false } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLandApp(
        navController: NavHostController = rememberNavController(),
        settingsViewModel: SettingsViewModel,
        initialIntent: Intent? = null,
        onNavControllerReady: (NavHostController) -> Unit = {}
) {
    val context = LocalContext.current
    val musicRepository = MusicRepository(context)
    val musicViewModel: MusicViewModel =
            viewModel(factory = MusicViewModelFactory(context, musicRepository))

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Notify parent about nav controller
    LaunchedEffect(navController) { onNavControllerReady(navController) }

    // Handle navigation from notification on app start
    LaunchedEffect(initialIntent) {
        val navigateToPlayer = initialIntent?.getStringExtra("navigate_to") == "player"
        if (navigateToPlayer) {
            // Give some time for the ViewModel to initialize and check for current song
            delay(500)
            if (musicViewModel.currentSong.value != null) {
                navController.navigate("player") { popUpTo("home") { inclusive = false } }
            }
        }
    }

    ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                DrawerContent(
                        settingsViewModel = settingsViewModel,
                        onCloseDrawer = { scope.launch { drawerState.close() } },
                        navController = navController
                )
            }
    ) {
        Scaffold(
                topBar = {
                    TopAppBar(
                            title = { Text("MusicLand") },
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Open drawer")
                                }
                            },
                            colors =
                                    TopAppBarDefaults.topAppBarColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                    )
                    )
                }
        ) { paddingValues ->
            NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.fillMaxSize().padding(paddingValues)
            ) {
                composable("home") {
                    HomeScreen(
                            viewModel = musicViewModel,
                            onNavigateToPlayer = { navController.navigate("player") },
                            showTopBar = false
                    )
                }

                composable("player") {
                    PlayerScreen(
                            viewModel = musicViewModel,
                            onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

@Composable
fun DrawerContent(
        settingsViewModel: SettingsViewModel,
        onCloseDrawer: () -> Unit,
        navController: NavHostController = rememberNavController()
) {
    val isDarkMode by settingsViewModel.isDarkMode.collectAsState()

    ModalDrawerSheet {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            // App Title
            Text(
                    text = "MusicLand",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 16.dp)
            )

            HorizontalDivider()

            Spacer(modifier = Modifier.height(16.dp))

            // Dark Mode Toggle
            NavigationDrawerItem(
                    icon = {
                        Icon(
                                imageVector =
                                        if (isDarkMode) Icons.Default.DarkMode
                                        else Icons.Default.LightMode,
                                contentDescription = "Theme"
                        )
                    },
                    label = {
                        Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Dark Mode", modifier = Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                    checked = isDarkMode,
                                    onCheckedChange = { settingsViewModel.toggleDarkMode() }
                            )
                        }
                    },
                    selected = false,
                    onClick = { settingsViewModel.toggleDarkMode() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Spacer(modifier = Modifier.height(24.dp))

            // App Info
            Text(
                    text = "By Suresh Amal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
