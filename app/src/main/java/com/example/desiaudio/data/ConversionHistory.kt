package com.example.desiaudio.data

data class ConversionHistory(
    val id: Long,
    val originalFileName: String,
    val outputFileName: String,
    val outputPath: String,
    val quality: String,
    val timestamp: String,
    val processingTimeMs: Long
)