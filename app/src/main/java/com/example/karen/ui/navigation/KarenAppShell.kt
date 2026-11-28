package com.example.karen.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.ui.home.HomeScreen
import com.example.karen.ui.permissions.PermissionsScreen
import com.example.karen.ui.placeholders.PlaceholderFeatureScreen
import com.example.karen.ui.settings.SettingsScreen
import com.example.karen.ui.skills.SkillsScreen
import com.example.karen.ui.theme.KarenOfflineGreen
import com.example.karen.ui.theme.KarenOnlineAmber
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KarenAppShell(
    settingsRepository: SettingsRepository = koinInject()
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: KarenScreen.Home.route
    val currentScreen = KarenScreen.entries.firstOrNull { it.route == currentRoute } ?: KarenScreen.Home
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    text = "Karen Assistant",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
                )
                KarenScreen.entries.forEach { screen ->
                    NavigationDrawerItem(
                        label = { Text(screen.title) },
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(KarenScreen.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (currentScreen == KarenScreen.Home) "Karen" else currentScreen.title) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                        }
                    },
                    actions = {
                        NetworkStatusBadge(
                            isOnline = settings.isOnlineActive,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = KarenScreen.Home.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(KarenScreen.Home.route) { HomeScreen() }
                composable(KarenScreen.Memory.route) {
                    PlaceholderFeatureScreen(
                        title = "Memory",
                        phase = "Phase 6",
                        summary = "On-device Room/SQLite FTS5 memory store. View, edit, delete, and export things you explicitly ask Karen to remember."
                    )
                }
                composable(KarenScreen.Skills.route) { SkillsScreen() }
                composable(KarenScreen.Models.route) {
                    PlaceholderFeatureScreen(
                        title = "Models",
                        phase = "Phase 5",
                        summary = "Download, verify SHA-256, and manage Q4 GGUF local language models (Qwen2.5-0.5B/1.5B, Llama-3.2-1B), STT, and Piper TTS voices."
                    )
                }
                composable(KarenScreen.Voice.route) {
                    PlaceholderFeatureScreen(
                        title = "Voice",
                        phase = "Phase 3 & 5",
                        summary = "Configure on-device speech-to-text (sherpa-onnx / Whisper accurate mode) and Piper TTS voices, speed, and pitch."
                    )
                }
                composable(KarenScreen.Permissions.route) { PermissionsScreen() }
                composable(KarenScreen.Settings.route) { SettingsScreen() }
            }
        }
    }
}

@Composable
private fun NetworkStatusBadge(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val dotColor = if (isOnline) KarenOnlineAmber else KarenOfflineGreen
    val label = if (isOnline) "Online" else "Offline"

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
