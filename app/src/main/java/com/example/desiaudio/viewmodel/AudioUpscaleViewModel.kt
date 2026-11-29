package com.example.desiaudio.viewmodel

import android.app.Application
import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.desiaudio.data.AudioEnhancer
import com.example.desiaudio.data.AudioFile
import com.example.desiaudio.data.ConversionHistory
import com.example.desiaudio.domain.UpscaleUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AudioUpscaleViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState

    private val _audioFiles = MutableStateFlow<List<AudioFile>>(emptyList())
    val audioFiles = _audioFiles

    private val _conversionHistory = MutableStateFlow<List<ConversionHistory>>(emptyList())
    val conversionHistory = _conversionHistory

    var selectedFileUri: Uri? by mutableStateOf(null)
        private set

    var selectedFileName: String? by mutableStateOf(null)
        private set

    private var audioEnhancer: AudioEnhancer? = null
    private var upscaleUseCase: UpscaleUseCase? = null

    init {
        // Initialize audio enhancer immediately in init block
        audioEnhancer = AudioEnhancer(getApplication())
        upscaleUseCase = UpscaleUseCase(audioEnhancer!!, getApplication())
        
        // Load audio files
        loadAudioFiles()
    }

    fun selectFile(file: AudioFile) {
        _uiState.value = _uiState.value.copy(selectedFile = file)
    }

    fun setFileUri(uri: Uri, fileName: String) {
        selectedFileUri = uri
        selectedFileName = fileName
        _uiState.value = _uiState.value.copy(
            selectedFile = AudioFile(fileName, uri.toString()),
            errorMessage = null
        )
    }

    fun setQuality(quality: String) {
        _uiState.value = _uiState.value.copy(selectedQuality = quality)
    }

    private fun loadAudioFiles() {
        viewModelScope.launch {
            val files = mutableListOf<AudioFile>()
            val contentResolver: ContentResolver = getApplication<Application>().contentResolver

            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.DATA
            )

            val cursor: Cursor? = contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                MediaStore.Audio.Media.DISPLAY_NAME + " ASC"
            )

            cursor?.use {
                while (it.moveToNext()) {
                    val name = it.getString(it.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME))
                    val path = it.getString(it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA))
                    files.add(AudioFile(name, path))
                }
            }

            _audioFiles.value = files
        }
    }

    suspend fun convertAudio() {
        val file = _uiState.value.selectedFile
        val uri = selectedFileUri

        if (file == null && uri == null) return

        _uiState.value = _uiState.value.copy(
            isConverting = true,
            errorMessage = null
        )

        try {
            val startTime = System.currentTimeMillis()
            val result = if (uri != null) {
                // Use URI-based conversion
                upscaleUseCase?.upscaleFromUri(uri, _uiState.value.selectedQuality)
            } else {
                upscaleUseCase?.upscale(file.path, _uiState.value.selectedQuality)
            }
            val endTime = System.currentTimeMillis()

            if (result != null) {
                _uiState.value = _uiState.value.copy(
                    convertedFile = result,
                    isConverting = false
                )

                // Add to history
                val historyItem = ConversionHistory(
                    id = System.currentTimeMillis(),
                    originalFileName = file?.name ?: selectedFileName ?: "Unknown",
                    outputFileName = result.name,
                    quality = _uiState.value.selectedQuality,
                    timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
                    processingTimeMs = endTime - startTime
                )

                _conversionHistory.value = listOf(historyItem) + _conversionHistory.value
            } else {
                _uiState.value = _uiState.value.copy(
                    isConverting = false,
                    errorMessage = "Conversion failed"
                )
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isConverting = false,
                errorMessage = e.message
            )
        }
    }

    fun loadHistory() {
        viewModelScope.launch {
            // History is in memory for now
            _conversionHistory.value = emptyList()
        }
    }

    fun playEnhanced(history: ConversionHistory) {
        // Playback is handled by PlayerManager in MainActivity
    }
}

data class UiState(
    val selectedFile: AudioFile? = null,
    val selectedQuality: String = "96kHz/24bit",
    val isConverting: Boolean = false,
    val convertedFile: AudioFile? = null,
    val errorMessage: String? = null
)