package com.example.desiaudio.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.desiaudio.viewmodel.AudioUpscaleViewModel
import com.example.desiaudio.ui.components.player.AudioPlayerControls
import com.example.desiaudio.ui.components.conversion.ConversionPanel

@Composable
fun MainScreen(viewModel: AudioUpscaleViewModel) {
    var selectedTab by remember { mutableStateOf(0) }
    
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Audio Upsizer") },
            actions = {
                IconButton(onClick = { /* Settings */ }) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                }
            }
        )
        
        TabRow(selectedTabIndex = selectedTab.toFloat()) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Convert") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Library") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("History") }
            )
        }
        
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> ConversionPanel(viewModel = viewModel)
                1 -> LibraryScreen(viewModel = viewModel)
                2 -> HistoryScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun LibraryScreen(viewModel: AudioUpscaleViewModel) {
    val audioFiles by viewModel.audioFiles.collectAsState()
    
    LazyColumn {
        items(audioFiles) { file ->
            ElevatedCard(
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth(),
                onClick = { viewModel.selectFile(file) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(file.name, style = MaterialTheme.typography.titleMedium)
                        Text(file.path, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(viewModel: AudioUpscaleViewModel) {
    val history by viewModel.conversionHistory.collectAsState()
    
    LazyColumn {
        items(history) { item ->
            ListItem(
                headlineText = { Text(item.originalFileName) },
                supportingText = { Text(item.timestamp) },
                leadingIcon = {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                },
                trailingIcon = {
                    IconButton(onClick = { viewModel.playEnhanced(item) }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play")
                    }
                },
                modifier = Modifier.clickable { /* Click handler */ }
            )
            Divider()
        }
    }
}