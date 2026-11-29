package com.example.desiaudio.domain

import android.content.Context
import android.net.Uri
import com.example.desiaudio.data.AudioEnhancer
import com.example.desiaudio.data.AudioFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class UpscaleUseCase(
    private val audioEnhancer: AudioEnhancer,
    private val context: Context? = null
) {

    suspend fun upscale(inputPath: String?, quality: String): AudioFile? = withContext(Dispatchers.IO) {
        if (inputPath == null) return@withContext null

        return@withContext when (quality) {
            "48kHz/24bit" -> audioEnhancer.enhanceAudio(inputPath, 48000, 24)
            "96kHz/24bit" -> audioEnhancer.enhanceAudio(inputPath, 96000, 24)
            "192kHz/24bit" -> audioEnhancer.enhanceAudio(inputPath, 192000, 24)
            "AI Enhanced" -> audioEnhancer.aiEnhanceAudio(inputPath)
            else -> audioEnhancer.enhanceAudio(inputPath, 48000, 16)
        }
    }

    suspend fun upscaleFromUri(uri: Uri, quality: String): AudioFile? = withContext(Dispatchers.IO) {
        if (uri == null) return@withContext null

        // Copy URI to a temp file and process
        val tempFile = createTempFileFromUri(uri) ?: return@withContext null

        return@withContext when (quality) {
            "48kHz/24bit" -> audioEnhancer.enhanceAudio(tempFile.absolutePath, 48000, 24)
            "96kHz/24bit" -> audioEnhancer.enhanceAudio(tempFile.absolutePath, 96000, 24)
            "192kHz/24bit" -> audioEnhancer.enhanceAudio(tempFile.absolutePath, 192000, 24)
            "AI Enhanced" -> audioEnhancer.aiEnhanceAudio(tempFile.absolutePath)
            else -> audioEnhancer.enhanceAudio(tempFile.absolutePath, 48000, 16)
        }
    }

    private fun createTempFileFromUri(uri: Uri): File? {
        return try {
            val fileName = uri.lastPathSegment?.substringAfterLast("/") ?: "audio_file"
            val tempFile = File.createTempFile("upscale_", "_$fileName", context?.cacheDir)
            context?.contentResolver?.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            tempFile
        } catch (e: Exception) {
            null
        }
    }
}