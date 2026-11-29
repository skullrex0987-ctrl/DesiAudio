package com.example.desiaudio

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.example.desiaudio.ui.components.MainScreen
import com.example.desiaudio.ui.theme.ThemeManager
import com.example.desiaudio.viewmodel.AudioUpscaleViewModel
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: AudioUpscaleViewModel by viewModels()
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        player = ExoPlayer.Builder(this).build()

        setContent {
            ThemeManager {
                MainScreen(
                    viewModel = viewModel,
                    player = player,
                    onPlayRequest = { path ->
                        playAudio(path)
                    }
                )
            }
        }
    }

    private fun playAudio(path: String) {
        player?.let {
            val file = File(path)
            if (file.exists()) {
                val mediaItem = MediaItem.fromUri(Uri.fromFile(file))
                it.setMediaItem(mediaItem)
                it.prepare()
                it.play()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        player?.release()
        player = null
    }
}