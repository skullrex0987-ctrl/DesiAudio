package com.example.desiaudio.ui.components.conversion

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.desiaudio.R
import com.example.desiaudio.viewmodel.AudioUpscaleViewModel
import kotlinx.coroutines.launch

@Composable
fun ConversionPanel(viewModel: AudioUpscaleViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    
    Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Input Selection
        Text(
            text = "Select Low-Resolution Audio",
            style = MaterialTheme.typography.titleMedium
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        InputButton(
            text = "Choose File",
            icon = Icons.Default.Upload,
            onClick = {
                // TODO: Launch file picker
                viewModel.showFilePicker()
            }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Selected file display
        if (uiState.selectedFile != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.elevatedCardElevation()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = uiState.selectedFile!!.name,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Format: ${uiState.selectedFile!!.extension}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Quality Selection
        Text(
            text = "Output Quality",
            style = MaterialTheme.typography.titleMedium
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        QualitySelector(
            selectedQuality = uiState.selectedQuality,
            onSelect = { viewModel.setQuality(it) }
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Convert Button
        ConvertButton(
            isEnabled = uiState.selectedFile != null && uiState.audioEnhancer != null,
            isConverting = uiState.isConverting,
            onClick = {
                coroutineScope.launch {
                    viewModel.convertAudio()
                }
            }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Status
        if (uiState.isConverting) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Enhancing audio...",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        
        if (uiState.errorMessage != null) {
            Text(
                text = uiState.errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        
        if (uiState.convertedFile != null) {
            Text(
                text = "✓ Converted: ${uiState.convertedFile.name}",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun InputButton(
    text: String,
    icon: Icons,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text)
    }
}

@Composable
fun QualitySelector(
    selectedQuality: String,
    onSelect: (String) -> Unit
) {
    val qualities = listOf("48kHz/24bit", "96kHz/24bit", "192kHz/24bit", "AI Enhanced")
    
    Column {
        qualities.forEach { quality ->
            FilterChip(
                selected = selectedQuality == quality,
                onClick = { onSelect(quality) },
                label = { Text(quality) },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ConvertButton(
    isEnabled: Boolean,
    isConverting: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        if (isConverting) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text("Convert to High-Res")
        }
    }
}