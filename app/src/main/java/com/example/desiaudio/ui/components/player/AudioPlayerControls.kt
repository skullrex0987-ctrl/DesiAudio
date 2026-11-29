package com.example.desiaudio.ui.components.player

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem

@Composable
fun AudioPlayerControls(
    player: ExoPlayer?,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(false) }
    val progress by LaunchedCollectAsState(
        flow = player?.progressFlow ?: return@Composable
    )
    
    if (player == null) {
        Text("No audio file loaded")
        return
    }
    
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            // Play/Pause
            IconButton(
                onClick = {
                    if (isPlaying) {
                        player.pause()
                    } else {
                        player.play()
                    }
                    isPlaying = !isPlaying
                }
            ) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play"
                )
            }
            
            // Previous
            IconButton(onClick = { player.seekToPreviousMediaItem() }) {
                Icon(Icons.Default.FastRestart, contentDescription = "Previous")
            }
            
            // Next
            IconButton(onClick = { player.seekToNextMediaItem() }) {
                Icon(Icons.Default.FastForward, contentDescription = "Next")
            }
        }
        
        // Progress bar
        Slider(
            value = progress?.currentPosition?.toFloat() ?: 0f,
            onValueChange = { player.seekTo(it.toLong()) },
            valueRange = 0f..(progress?.duration?.toFloat() ?: 1f),
            modifier = Modifier.fillMaxWidth()
        )
        
        // Time display
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(formatTime(progress?.currentPosition ?: 0L))
            Spacer(Modifier.weight(1f))
            Text(formatTime(progress?.duration ?: 0L))
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val minutes = milliseconds / 1000 / 60
    val seconds = milliseconds / 1000 % 60
    return String.format("%d:%02d", minutes, seconds)
}

@Composable
fun LaunchedCollectAsState(flow: kotlinx.coroutines.flow.Flow<*>?) {
    // Placeholder for collecting flow
    // In real implementation, use collectAsStateWithLifecycle
}