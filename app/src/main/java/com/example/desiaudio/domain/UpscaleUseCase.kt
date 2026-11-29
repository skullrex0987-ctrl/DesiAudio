package com.example.desiaudio.domain

import com.example.desiaudio.data.AudioEnhancer
import com.example.desiaudio.data.AudioFile

class UpscaleUseCase(private val audioEnhancer: AudioEnhancer) {
    
    suspend fun upscale(inputPath: String?, quality: String): AudioFile? {
        if (inputPath == null) return null
        
        return when (quality) {
            "48kHz/24bit" -> audioEnhancer.enhanceAudio(inputPath, 48000, 24)
            "96kHz/24bit" -> audioEnhancer.enhanceAudio(inputPath, 96000, 24)
            "192kHz/24bit" -> audioEnhancer.enhanceAudio(inputPath, 192000, 24)
            "AI Enhanced" -> audioEnhancer.aiEnhanceAudio(inputPath)
            else -> audioEnhancer.enhanceAudio(inputPath, 48000, 16)
        }
    }
}