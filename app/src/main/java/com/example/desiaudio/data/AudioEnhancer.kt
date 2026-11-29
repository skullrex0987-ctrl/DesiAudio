package com.example.desiaudio.data

import android.content.Context
import android.util.Log
import com.arthenica.mobileffmpeg.FFmpeg
import java.io.File

class AudioEnhancer(private val context: Context) {

    companion object {
        private const val TAG = "AudioEnhancer"
    }

    fun enhanceAudio(inputPath: String, targetSampleRate: Int, targetBits: Int): AudioFile? {
        val outputDir = context.getExternalFilesDir(null) ?: context.filesDir
        val outputFile = File(outputDir, "enhanced_${System.currentTimeMillis()}.wav")

        val command = arrayOf(
            "-i", inputPath,
            "-ar", targetSampleRate.toString(),
            "-ac", "2",
            "-acodec", "pcm_s${targetBits}le",
            "-y",
            outputFile.absolutePath
        )

        return try {
            val result = FFmpeg.execute(command)
            if (result == 0 && outputFile.exists()) {
                Log.d(TAG, "Enhanced audio saved to ${outputFile.absolutePath}")
                AudioFile(outputFile.name, outputFile.absolutePath, size = outputFile.length())
            } else {
                Log.e(TAG, "FFmpeg failed with return code: $result")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error enhancing audio", e)
            null
        }
    }

    fun aiEnhanceAudio(inputPath: String): AudioFile? {
        val outputDir = context.getExternalFilesDir(null) ?: context.filesDir
        val outputFile = File(outputDir, "ai_enhanced_${System.currentTimeMillis()}.wav")

        val command = arrayOf(
            "-i", inputPath,
            "-af", "highpass=f=40,lowpass=f=20000,dynaudnorm=f=150:g=15",
            "-ar", "96000",
            "-ac", "2",
            "-acodec", "pcm_s24le",
            "-y",
            outputFile.absolutePath
        )

        return try {
            val result = FFmpeg.execute(command)
            if (result == 0 && outputFile.exists()) {
                Log.d(TAG, "AI Enhanced audio saved to ${outputFile.absolutePath}")
                AudioFile(outputFile.name, outputFile.absolutePath, size = outputFile.length())
            } else {
                Log.e(TAG, "FFmpeg AI enhancement failed with code: $result")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in AI enhancement", e)
            null
        }
    }
}