package com.example.desiaudio.data

data class AudioFile(
    val name: String,
    val path: String,
    val duration: Long = 0,
    val size: Long = 0
)