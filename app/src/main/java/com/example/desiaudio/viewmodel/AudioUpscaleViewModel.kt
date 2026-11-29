package com.example.desiaudio.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.desiaudio.data.AudioEnhancer
import com.example.desiaudio.data.AudioFile
import com.example.desiaudio.data.ConversionHistory
import com.example.desiaudio.domain.UpscaleUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UiState(
    val selectedFile: AudioFile? = null,
    val selectedQuality: String = "96kHz/24bit",
    val isConverting: Boolean = false,
    val convertedFile: AudioFile? = null,
    val errorMessage: String? = null
)

class AudioUpscaleViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState

    private val _conversionHistory = MutableStateFlow<List<ConversionHistory>>(emptyList())
    val conversionHistory: StateFlow<List<ConversionHistory>> = _conversionHistory

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress

    private val audioEnhancer = AudioEnhancer(application)
    private val upscaleUseCase = UpscaleUseCase(audioEnhancer)

    /** Called when the user picks a file via the system file picker. */
    fun onFileSelected(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val name = getFileName(context, uri) ?: "selected_audio"
            val cached = withContext(Dispatchers.IO) { copyToCache(context, uri, name) }
            if (cached != null) {
                _uiState.value = _uiState.value.copy(
                    selectedFile = AudioFile(name, cached.absolutePath, uri = uri, size = cached.length()),
                    convertedFile = null,
                    errorMessage = null
                )
            } else {
                _uiState.value = _uiState.value.copy(errorMessage = "Could not read the selected file")
            }
        }
    }

    fun setQuality(quality: String) {
        _uiState.value = _uiState.value.copy(selectedQuality = quality)
    }

    /** Starts the conversion in the background and updates state/history when done. */
    fun convertAudio() {
        val file = _uiState.value.selectedFile ?: return
        _progress.value = 0
        _uiState.value = _uiState.value.copy(isConverting = true, errorMessage = null)

        viewModelScope.launch {
            val start = System.currentTimeMillis()
            try {
                val result = upscaleUseCase.upscale(
                    file.path,
                    _uiState.value.selectedQuality,
                    onProgress = { _progress.value = it }
                )
                _progress.value = 100
                val elapsed = System.currentTimeMillis() - start

                _uiState.value = if (result != null) {
                    val item = ConversionHistory(
                        id = System.currentTimeMillis(),
                        originalFileName = file.name,
                        outputFileName = result.name,
                        outputPath = result.path,
                        quality = _uiState.value.selectedQuality,
                        timestamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()),
                        processingTimeMs = elapsed
                    )
                    _conversionHistory.value = listOf(item) + _conversionHistory.value
                    _uiState.value.copy(isConverting = false, convertedFile = result, errorMessage = null)
                } else {
                    _uiState.value.copy(isConverting = false, errorMessage = "Conversion failed")
                }
            } catch (e: Exception) {
                _progress.value = 0
                _uiState.value = _uiState.value.copy(
                    isConverting = false,
                    errorMessage = e.message ?: "Conversion failed"
                )
            }
        }
    }

    private fun getFileName(context: Context, uri: Uri): String? {
        var name: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = cursor.getString(idx)
                }
            }
        }
        if (name == null) {
            val path = uri.path ?: return null
            name = path.substringAfterLast('/')
        }
        return name
    }

    private fun copyToCache(context: Context, uri: Uri, name: String): File? = try {
        val target = File(context.cacheDir, "input_${System.currentTimeMillis()}_$name")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        }
        if (target.exists() && target.length() > 0) target else null
    } catch (e: Exception) {
        null
    }
}
