package com.example.desiaudio.ui.components.conversion

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.desiaudio.viewmodel.AudioUpscaleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversionPanel(viewModel: AudioUpscaleViewModel, onPlayRequest: (String) -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.onFileSelected(it) }
        // File picker hands us a content:// URI; the ViewModel copies it to cache.
    }

    Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Select Audio File", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = { launcher.launch("audio/*") },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Icon(Icons.Default.Upload, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Choose File")
        }

        uiState.selectedFile?.let { file ->
            Spacer(Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(file.name, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Quality Settings", style = MaterialTheme.typography.titleMedium)
        
        val qualities = listOf("48kHz/24bit", "96kHz/24bit", "AI Enhanced")
        Row(Modifier.padding(vertical = 8.dp)) {
            qualities.forEach { quality ->
                FilterChip(
                    selected = uiState.selectedQuality == quality,
                    onClick = { viewModel.setQuality(quality) },
                    label = { Text(quality) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { viewModel.convertAudio() },
            enabled = uiState.selectedFile != null && !uiState.isConverting,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            if (uiState.isConverting) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text("Start Enhancement")
            }
        }

        // Progress bar — visible while converting
        if (uiState.isConverting) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Enhancing audio… $progress%",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }

        uiState.errorMessage?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 16.dp))
        }

        uiState.convertedFile?.let { result ->
            Spacer(Modifier.height(24.dp))
            Button(onClick = { onPlayRequest(result.path) }) {
                Text("Play Enhanced Audio")
            }
        }
    }
}