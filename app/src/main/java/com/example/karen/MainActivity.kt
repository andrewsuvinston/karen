package com.example.karen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.karen.ui.navigation.KarenAppShell
import com.example.karen.ui.theme.KarenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KarenTheme {
                KarenAppShell()
            }
        }
    }
}
