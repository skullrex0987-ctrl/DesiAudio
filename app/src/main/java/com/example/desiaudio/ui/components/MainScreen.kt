package com.example.desiaudio.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.desiaudio.viewmodel.AudioUpscaleViewModel
import com.example.desiaudio.ui.components.conversion.ConversionPanel
import com.example.desiaudio.ui.components.player.AudioPlayerControls
import androidx.media3.common.Player

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: AudioUpscaleViewModel, player: Player?, onPlayRequest: (String) -> Unit) {
    var selectedTab by remember { mutableStateOf(0) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("DesiAudio") }) },
        bottomBar = {
            if (player != null) {
                AudioPlayerControls(player = player, modifier = Modifier.padding(16.dp))
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Enhance") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("History") })
            }

            when (selectedTab) {
                0 -> ConversionPanel(viewModel = viewModel, onPlayRequest = onPlayRequest)
                1 -> HistoryScreen(viewModel = viewModel, onPlayRequest = onPlayRequest)
            }
        }
    }
}

@Composable
fun HistoryScreen(viewModel: AudioUpscaleViewModel, onPlayRequest: (String) -> Unit) {
    val history by viewModel.conversionHistory.collectAsState()

    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        items(history) { item ->
            ElevatedCard(
                onClick = { onPlayRequest(item.outputPath) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(item.outputFileName, style = MaterialTheme.typography.titleMedium)
                    Text("Original: ${item.originalFileName}", style = MaterialTheme.typography.bodySmall)
                    Text("${item.quality} • ${item.timestamp}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}