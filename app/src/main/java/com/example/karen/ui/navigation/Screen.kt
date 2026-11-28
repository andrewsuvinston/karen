package com.example.karen.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.ui.graphics.vector.ImageVector

enum class KarenScreen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    Home("home", "Chat", Icons.Default.ChatBubble),
    Memory("memory", "Memory", Icons.Default.Memory),
    Skills("skills", "Skills", Icons.Default.Build),
    Models("models", "Models", Icons.Default.Storage),
    Voice("voice", "Voice", Icons.Default.RecordVoiceOver),
    Accuracy("accuracy", "Accuracy Test", Icons.Default.Assessment),
    Permissions("permissions", "Permissions", Icons.Default.Security),
    Settings("settings", "Settings", Icons.Default.Settings)
}
