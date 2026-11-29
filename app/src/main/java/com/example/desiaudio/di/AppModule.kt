package com.example.desiaudio.di

import android.content.Context
import androidx.room.Room
import com.example.desiaudio.data.AudioEnhancer
import com.example.desiaudio.data.local.AppDatabase
import com.example.desiaudio.data.local.ConversionHistoryDao

// Dependency Injection setup using Hilt
// For simplicity, manual DI is used in this example

object AppModule {
    
    fun provideAudioEnhancer(context: Context): AudioEnhancer {
        return AudioEnhancer(context)
    }
    
    fun provideDatabase(context: Context): AppDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "audio_upsizer_database"
        ).build()
    }
    
    fun provideConversionHistoryDao(database: AppDatabase): ConversionHistoryDao {
        return database.conversionHistoryDao()
    }
}