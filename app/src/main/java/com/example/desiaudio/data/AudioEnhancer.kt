package com.example.desiaudio.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Converts low-resolution audio files to high-resolution (hi-res) WAV output.
 *
 * Pipeline (pure Android, no external native dependencies):
 *  1. Decode any supported audio container (MP3, AAC, OGG, FLAC, WAV, ...) to 16-bit PCM
 *     using MediaExtractor + MediaCodec.
 *  2. Resample to the target sample rate (48k / 96k / 192k) with linear interpolation.
 *  3. Expand to 24-bit PCM and write a standard WAV file.
 */
class AudioEnhancer(private val context: Context) {

    companion object {
        private const val TAG = "AudioEnhancer"
    }

    private data class Pcm(
        val shorts: ShortArray,
        val sampleRate: Int,
        val channels: Int
    )

    /**
     * Convert [inputPath] to a hi-res WAV at [targetSampleRate] Hz, [targetBits] bit depth.
     * Returns the output [AudioFile], or null on failure.
     */
    fun enhanceAudio(inputPath: String, targetSampleRate: Int, targetBits: Int): AudioFile? {
        val outputDir = context.getExternalFilesDir(null) ?: context.filesDir
        val outputFile = File(outputDir, "enhanced_${System.currentTimeMillis()}.wav")

        return try {
            val pcm = decodeToPcm(inputPath)
            val resampled = resample(pcm, targetSampleRate)
            val written = writeWav(outputFile, resampled, targetSampleRate, targetBits)
            if (written) {
                Log.d(TAG, "Enhanced audio saved to ${outputFile.absolutePath}")
                AudioFile(outputFile.name, outputFile.absolutePath, size = outputFile.length())
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error enhancing audio", e)
            null
        }
    }

    /**
     * Highest-quality conversion available on device: 96 kHz / 24-bit.
     */
    fun aiEnhanceAudio(inputPath: String): AudioFile? =
        enhanceAudio(inputPath, 96000, 24)

    // region decoding

    private fun decodeToPcm(path: String): Pcm {
        val extractor = MediaExtractor()
        extractor.setDataSource(path)

        var trackIndex = -1
        var mime = ""
        var inputFormat: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val trackMime = format.getString(MediaFormat.KEY_MIME) ?: ""
            if (trackMime.startsWith("audio/")) {
                trackIndex = i
                mime = trackMime
                inputFormat = format
                break
            }
        }
        if (trackIndex < 0) {
            extractor.release()
            throw IOException("No audio track found in $path")
        }
        extractor.selectTrack(trackIndex)

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(inputFormat, null, null, 0)
        codec.start()

        val info = MediaCodec.BufferInfo()
        val chunks = ArrayList<ShortArray>()
        var outputFormat: MediaFormat? = null
        var inputDone = false
        var endOfStream = false
        val inBytes = ByteBuffer.allocateDirect(65536)

        while (!endOfStream) {
            // Feed input
            if (!inputDone) {
                val inIndex = codec.dequeueInputBuffer(10_000)
                if (inIndex >= 0) {
                    inBytes.clear()
                    val size = extractor.readSampleData(inBytes, 0)
                    if (size >= 0) {
                        val inputBuffer = codec.getInputBuffer(inIndex)
                        if (inputBuffer != null) {
                            inputBuffer.clear()
                            inBytes.position(0)
                            inBytes.limit(size)
                            inputBuffer.put(inBytes)
                            codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                        }
                    } else {
                        codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    }
                }
            }

            // Read output
            val outIndex = codec.dequeueOutputBuffer(info, 10_000)
            when {
                outIndex >= 0 -> {
                    if (outputFormat == null) {
                        outputFormat = codec.getOutputFormat(outIndex)
                    }
                    val outBuf = codec.getOutputBuffer(outIndex)
                    if (outBuf != null && info.size > 0) {
                        val shorts = ShortArray(info.size / 2)
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        outBuf.asShortBuffer().get(shorts)
                        chunks.add(shorts)
                    }
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        endOfStream = true
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                }
                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED ->
                    outputFormat = codec.getOutputFormat(outIndex)
                outIndex < 0 && inputDone && !endOfStream ->
                    // Both buffers idle; give the codec a moment instead of hot-spinning.
                    Thread.sleep(5)
            }
        }

        codec.stop()
        codec.release()
        extractor.release()

        val total = chunks.sumOf { it.size }
        val pcmData = ShortArray(total)
        var offset = 0
        for (chunk in chunks) {
            System.arraycopy(chunk, 0, pcmData, offset, chunk.size)
            offset += chunk.size
        }

        val sampleRate = outputFormat?.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            ?: inputFormat?.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            ?: 44100
        val channels = outputFormat?.getInteger(MediaFormat.KEY_CHANNEL_MASK)
            ?.let { java.lang.Integer.bitCount(it) }
            ?: 2

        return Pcm(pcmData, sampleRate, channels)
    }

    // endregion

    // region resampling

    private fun resample(pcm: Pcm, targetRate: Int): Pcm {
        if (pcm.sampleRate == targetRate) return pcm
        val ratio = pcm.sampleRate.toDouble() / targetRate
        val inLen = pcm.shorts.size / pcm.channels
        val outLen = ((inLen * ratio) + 0.5).toInt()
        val out = ShortArray(outLen * pcm.channels)

        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx0 = pos.toInt().coerceIn(0, inLen - 1)
            val idx1 = (idx0 + 1).coerceAtMost(inLen - 1)
            val frac = (pos - idx0).toFloat()
            for (c in 0 until pcm.channels) {
                val s0 = pcm.shorts[idx0 * pcm.channels + c].toInt()
                val s1 = pcm.shorts[idx1 * pcm.channels + c].toInt()
                out[i * pcm.channels + c] = (s0 + ((s1 - s0) * frac).toInt()).toShort()
            }
        }
        return Pcm(out, targetRate, pcm.channels)
    }

    // endregion

    // region wav writing

    private fun writeWav(file: File, pcm: Pcm, sampleRate: Int, targetBits: Int): Boolean {
        val channels = pcm.channels
        val bytesPerSample = if (targetBits >= 24) 3 else 2
        val frameCount = pcm.shorts.size / channels
        val dataSize = frameCount * channels * bytesPerSample
        val bitDepth = if (targetBits >= 24) 24 else 16

        return try {
            FileOutputStream(file).use { out ->
                out.write("RIFF".toByteArray(Charsets.US_ASCII))
                writeLeInt(out, 36 + dataSize)
                out.write("WAVE".toByteArray(Charsets.US_ASCII))

                // fmt chunk
                out.write("fmt ".toByteArray(Charsets.US_ASCII))
                writeLeInt(out, 16)
                writeLeShort(out, 1) // PCM
                writeLeShort(out, channels)
                writeLeInt(out, sampleRate)
                writeLeInt(out, sampleRate * channels * bytesPerSample)
                writeLeShort(out, channels * bytesPerSample)
                writeLeShort(out, bitDepth)

                // data chunk
                out.write("data".toByteArray(Charsets.US_ASCII))
                writeLeInt(out, dataSize)

                if (bitDepth == 24) {
                    for (s in pcm.shorts) {
                        // 16-bit -> 24-bit expansion
                        val v = s.toInt() shl 8
                        out.write(v and 0xFF)
                        out.write((v shr 8) and 0xFF)
                        out.write((v shr 16) and 0xFF)
                    }
                } else {
                    for (s in pcm.shorts) {
                        val v = s.toInt()
                        out.write(v and 0xFF)
                        out.write((v shr 8) and 0xFF)
                    }
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write WAV", e)
            false
        }
    }

    private fun writeLeShort(out: FileOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    private fun writeLeInt(out: FileOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
        out.write((v shr 16) and 0xFF)
        out.write((v shr 24) and 0xFF)
    }

    // endregion
}
