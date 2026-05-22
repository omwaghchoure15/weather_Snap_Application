package com.android.weathersnap.presentation.screen.report

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.weathersnap.data.repository.ReportRepository
import com.android.weathersnap.domain.model.WeatherData
import com.android.weathersnap.util.CompressionResult
import com.android.weathersnap.util.ImageCompressor
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.net.URLDecoder
import javax.inject.Inject

sealed class ReportUiState {
    object Idle: ReportUiState()
    object Saving: ReportUiState()
    object Saved: ReportUiState()
    data class Error(val message: String): ReportUiState()
}

/**
 * Developer Judgment Challenge — lifecycle / data-loss protection:
 *
 * The weather snapshot is passed as a URL-encoded JSON nav argument and immediately
 * stored in [SavedStateHandle] under "draft_weather". This survives configuration
 * changes (rotation) AND process death/recreation because SavedStateHandle is backed
 * by the system-saved Bundle.
 *
 * The in-progress image path ("draft_image_path") and notes ("draft_notes") are also
 * persisted in SavedStateHandle so the user's work is recovered without re-fetching
 * weather or duplicate DB inserts.
 *
 * Tradeoffs:
 * - We use the snapshot frozen at navigation time, never a silently re-fetched value.
 * - Temp image files are deleted in [onCleared] if the report was never saved (i.e.
 *   the user discarded the flow), preventing indefinite file leaks.
 * - The compressed file path replaces the raw capture path after compression; both
 *   are cleaned up on discard. Only the compressed path is written to Room on save.
 */
@HiltViewModel
class CreateReportViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: ReportRepository,
    private val compressor: ImageCompressor,
    private val gson: Gson,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    // Frozen weather snapshot
    val weather: WeatherData? = run {
        val encoded = savedStateHandle.get<String>("weatherJson") ?: return@run null
        val json = URLDecoder.decode(encoded, "UTF-8")
        gson.fromJson(json, WeatherData::class.java)
    }

    // Draft state (persisted across rotation + process death)
    private val _notes = MutableStateFlow(savedStateHandle["draft_notes"] ?: "")
    val notes: StateFlow<String> = _notes.asStateFlow()

    private val _rawImagePath = MutableStateFlow<String?>(savedStateHandle["draft_raw_image_path"])
    private val _compression  = MutableStateFlow<CompressionResult?>(null)

    val compressedImagePath: StateFlow<String?> get() = _compressedImagePath
    private val _compressedImagePath = MutableStateFlow<String?>(savedStateHandle["draft_compressed_image_path"])

    val originalSizeBytes: StateFlow<Long> get() = _originalSizeBytes
    private val _originalSizeBytes = MutableStateFlow(savedStateHandle["draft_original_size"] ?: 0L)

    val compressedSizeBytes: StateFlow<Long> get() = _compressedSizeBytes
    private val _compressedSizeBytes = MutableStateFlow(savedStateHandle["draft_compressed_size"] ?: 0L)

    private val _uiState = MutableStateFlow<ReportUiState>(ReportUiState.Idle)
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    private val _isCompressing = MutableStateFlow(false)
    val isCompressing: StateFlow<Boolean> = _isCompressing.asStateFlow()

    private var saved = false

    // Public API

    fun onNotesChanged(value: String) {
        _notes.value = value
        savedStateHandle["draft_notes"] = value
    }

    fun onImageCaptured(rawPath: String) {
        _rawImagePath.value = rawPath
        savedStateHandle["draft_raw_image_path"] = rawPath
        viewModelScope.launch {
            _isCompressing.value = true
            try {
                val result = compressor.compress(File(rawPath))
                _compression.value = result
                _compressedImagePath.value = result.compressedFile.absolutePath
                _originalSizeBytes.value = result.originalSizeBytes
                _compressedSizeBytes.value = result.compressedSizeBytes
                savedStateHandle["draft_compressed_image_path"] = result.compressedFile.absolutePath
                savedStateHandle["draft_original_size"] = result.originalSizeBytes
                savedStateHandle["draft_compressed_size"] = result.compressedSizeBytes
            } catch (e: Exception) {
                _uiState.value = ReportUiState.Error("Compression failed: ${e.message}")
            } finally {
                _isCompressing.value = false
            }
        }
    }

    fun saveReport() {
        val w = weather ?: return
        val path = _compressedImagePath.value ?: return
        viewModelScope.launch {
            _uiState.value = ReportUiState.Saving
            try {
                repository.saveReport(
                    weather = w,
                    imagePath = path,
                    originalSizeBytes = _originalSizeBytes.value,
                    compressedSizeBytes = _compressedSizeBytes.value,
                    notes = _notes.value,
                )
                saved = true
                clearDraftKeys()
                _uiState.value = ReportUiState.Saved
            } catch (e: Exception) {
                _uiState.value = ReportUiState.Error(e.message ?: "Save failed")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (!saved) cleanUpTempFiles()
    }

    // Helpers
    private fun cleanUpTempFiles() {
        listOfNotNull(_rawImagePath.value, _compressedImagePath.value)
            .map(::File)
            .filter { it.exists() }
            .forEach { it.delete() }
    }

    private fun clearDraftKeys() {
        // Clear SavedStateHandle so a re-created VM doesn't pick up stale draft
        savedStateHandle.remove<String>("draft_notes")
        savedStateHandle.remove<String>("draft_raw_image_path")
        savedStateHandle.remove<String>("draft_compressed_image_path")
        savedStateHandle.remove<Long>("draft_original_size")
        savedStateHandle.remove<Long>("draft_compressed_size")
    }
}
