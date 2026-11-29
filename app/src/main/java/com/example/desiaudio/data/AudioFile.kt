package com.example.desiaudio.data

import android.net.Uri

data class AudioFile(
    val name: String,
    val path: String,
    val uri: Uri? = null,
    val duration: Long = 0,
    val size: Long = 0
)