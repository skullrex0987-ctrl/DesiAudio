package com.example.desiaudio.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Converts any locally-decodable audio file (MP3, M4A/AAC, FLAC, OGG, WAV, AMR, Opus ...)
 * into a high-resolution 24-bit WAV file.
 *
 * Pipeline (pure Android, no external native dependencies):
 *  1. MediaExtractor demuxes the container / reads the compressed audio track.
 *  2. MediaCodec decodes it to 16-bit PCM.
 *  3. Linear-interpolation resampler raises the sample rate to 48k / 96k / 192k.
 *  4. A standard WAV writer emits 24-bit PCM.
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

    fun enhanceAudio(
        inputPath: String,
        targetSampleRate: Int,
        targetBits: Int,
        onProgress: (Int) -> Unit = {}
    ): AudioFile? {
        val outputDir = context.getExternalFilesDir(null) ?: context.filesDir
        val outputFile = File(outputDir, "enhanced_${System.currentTimeMillis()}.wav")

        onProgress(5) // starting
        val pcm = decodeToPcm(inputPath, onProgress)
        if (pcm.shorts.isEmpty()) {
            throw IllegalStateException("No audio samples could be decoded from this file")
        }
        onProgress(75) // decoding done
        val resampled = resample(pcm, targetSampleRate)
        onProgress(90) // resampling done
        writeWav(outputFile, resampled, targetSampleRate, targetBits)
        onProgress(100) // finished
        Log.d(TAG, "Enhanced audio saved to ${outputFile.absolutePath}")
        return AudioFile(outputFile.name, outputFile.absolutePath, size = outputFile.length())
    }

    fun aiEnhanceAudio(inputPath: String, onProgress: (Int) -> Unit = {}): AudioFile? =
        enhanceAudio(inputPath, 96000, 24, onProgress)

    // region decoding

    private fun decodeToPcm(path: String, onProgress: (Int) -> Unit): Pcm {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(path)
            val inputLength = File(path).length().coerceAtLeast(1)
            var bytesRead = 0L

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
                throw IllegalStateException("No audio track found — unsupported format")
            }
            extractor.selectTrack(trackIndex)

            val format = inputFormat!!
            val decoder = try {
                MediaCodec.createDecoderByType(mime)
            } catch (e: Exception) {
                throw IllegalStateException("No decoder available for $mime on this device", e)
            }
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()

            val info = MediaCodec.BufferInfo()
            val chunks = ArrayList<ShortArray>()
            var outputFormat: MediaFormat? = null
            var inputDone = false
            var endOfStream = false
            val inBytes = ByteBuffer.allocateDirect(65536)
            val deadline = System.currentTimeMillis() + 120_000L // 2-minute safety cap

            while (!endOfStream) {
                if (System.currentTimeMillis() > deadline) {
                    throw IllegalStateException("Decoding timed out — file may be corrupted")
                }
                // Feed compressed input
                if (!inputDone) {
                    val inIndex = decoder.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        inBytes.clear()
                        val size = extractor.readSampleData(inBytes, 0)
                        if (size >= 0) {
                            bytesRead += size
                            onProgress((5 + (bytesRead * 65 / inputLength)).coerceIn(5, 70).toInt())
                            val inputBuffer = decoder.getInputBuffer(inIndex)
                            if (inputBuffer != null) {
                                inputBuffer.clear()
                                inBytes.position(0)
                                inBytes.limit(size)
                                inputBuffer.put(inBytes)
                                decoder.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                                // Move to the next sample — without this, readSampleData()
                                // returns the same packet forever and we never reach EOS.
                                extractor.advance()
                            }
                        } else {
                            decoder.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        }
                    }
                }

                // Drain decoded output
                when (val outIndex = decoder.dequeueOutputBuffer(info, 10_000)) {
                    MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (inputDone) Thread.sleep(2)
                    }
                    MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> {
                        // Buffers were reallocated; getOutputBuffer() picks them up automatically.
                    }
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        // Correct API: no index argument. Passing the negative status code as an
                        // index here throws and was the reason every format failed.
                        outputFormat = decoder.outputFormat
                    }
                    else -> {
                        val outBuf = decoder.getOutputBuffer(outIndex)
                        if (outBuf != null && info.size > 0) {
                            val shorts = ShortArray(info.size / 2)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            outBuf.asShortBuffer().get(shorts)
                            chunks.add(shorts)
                        }
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            endOfStream = true
                        }
                        decoder.releaseOutputBuffer(outIndex, false)
                    }
                }
            }

            val total = chunks.sumOf { it.size }
            val pcmData = ShortArray(total)
            var offset = 0
            for (chunk in chunks) {
                System.arraycopy(chunk, 0, pcmData, offset, chunk.size)
                offset += chunk.size
            }

            val sampleRate = outputFormat?.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                ?: format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = outputFormat?.getInteger(MediaFormat.KEY_CHANNEL_MASK)
                ?.let { java.lang.Integer.bitCount(it) }
                ?: format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            return Pcm(pcmData, sampleRate, channels)
        } finally {
            codec?.let {
                try { it.stop() } catch (_: Exception) {}
                it.release()
            }
            extractor.release()
        }
    }

    // endregion

    // region resampling

    private fun resample(pcm: Pcm, targetRate: Int): Pcm {
        if (pcm.sampleRate == targetRate) return pcm
        val ratio = pcm.sampleRate.toDouble() / targetRate
        val inLen = pcm.shorts.size / pcm.channels
        val outLen = maxOf(1, (inLen * ratio + 0.5).toInt())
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

    private fun writeWav(file: File, pcm: Pcm, sampleRate: Int, targetBits: Int) {
        val channels = pcm.channels
        val bytesPerSample = if (targetBits >= 24) 3 else 2
        val frameCount = pcm.shorts.size / channels
        val dataSize = frameCount * channels * bytesPerSample
        val bitDepth = if (targetBits >= 24) 24 else 16

        FileOutputStream(file).use { out ->
            out.write("RIFF".toByteArray(Charsets.US_ASCII))
            writeLeInt(out, 36 + dataSize)
            out.write("WAVE".toByteArray(Charsets.US_ASCII))

            out.write("fmt ".toByteArray(Charsets.US_ASCII))
            writeLeInt(out, 16)
            writeLeShort(out, 1) // PCM
            writeLeShort(out, channels)
            writeLeInt(out, sampleRate)
            writeLeInt(out, sampleRate * channels * bytesPerSample)
            writeLeShort(out, channels * bytesPerSample)
            writeLeShort(out, bitDepth)

            out.write("data".toByteArray(Charsets.US_ASCII))
            writeLeInt(out, dataSize)

            if (bitDepth == 24) {
                for (s in pcm.shorts) {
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
