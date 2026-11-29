package com.example.desiaudio.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversion_history")
data class ConversionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalFileName: String,
    val outputFileName: String,
    val originalPath: String,
    val outputPath: String,
    val quality: String,
    val timestamp: String,
    val processingTimeMs: Long
)