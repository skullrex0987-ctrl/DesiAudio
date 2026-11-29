package com.example.desiaudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.desiaudio.ui.theme.ThemeManager
import com.example.desiaudio.ui.components.MainScreen
import com.example.desiaudio.viewmodel.AudioUpscaleViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            val viewModel: AudioUpscaleViewModel = viewModel()
            
            ThemeManager {
                Surface(color = Color(0xFF121212)) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }
}