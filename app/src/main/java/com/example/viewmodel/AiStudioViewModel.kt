package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiEditResult
import com.example.ai.AiPhotoRepository
import com.example.ai.AiToolPreset
import com.example.data.ProjectRepository
import com.example.data.db.ExportRecordEntity
import com.example.data.db.WaveDatabase
import com.example.data.prefs.ExportFormat
import com.example.data.prefs.ExportResolution
import com.example.data.prefs.UserPreferencesRepository
import com.example.imaging.ExportConfig
import com.example.imaging.ImageDecoder
import com.example.imaging.MemoryManager
import com.example.imaging.PhotoExporter
import com.example.model.EditState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AiStudioStatus {
    data object Idle : AiStudioStatus
    data class Generating(val elapsedMessage: String) : AiStudioStatus
    data class ResultReady(val before: Bitmap, val after: Bitmap, val promptUsed: String) : AiStudioStatus
    data class Error(val message: String) : AiStudioStatus
}

class AiStudioViewModel(application: Application) : AndroidViewModel(application) {
    private val aiRepo = AiPhotoRepository(application)
    private val prefsRepo = UserPreferencesRepository(application)
    private val db = WaveDatabase.getInstance(application)
    private val projectRepo = ProjectRepository(application, db.waveDao())

    private val _sourcePath = MutableStateFlow<String?>(null)
    val sourcePath: StateFlow<String?> = _sourcePath.asStateFlow()

    private val _sourceBitmap = MutableStateFlow<Bitmap?>(null)
    val sourceBitmap: StateFlow<Bitmap?> = _sourceBitmap.asStateFlow()

    private val _promptText = MutableStateFlow("")
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    private val _selectedTool = MutableStateFlow<AiToolPreset?>(null)
    val selectedTool: StateFlow<AiToolPreset?> = _selectedTool.asStateFlow()

    private val _status = MutableStateFlow<AiStudioStatus>(AiStudioStatus.Idle)
    val status: StateFlow<AiStudioStatus> = _status.asStateFlow()

    private val _savedMessage = MutableStateFlow<String?>(null)
    val savedMessage: StateFlow<String?> = _savedMessage.asStateFlow()

    private var activeJob: Job? = null

    fun setSourcePhoto(pathOrUri: String) {
        if (pathOrUri == _sourcePath.value && _sourceBitmap.value != null) return
        _sourcePath.value = pathOrUri
        _status.value = AiStudioStatus.Idle
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val prefs = prefsRepo.preferencesFlow.first()
            val profile = MemoryManager.getMemoryProfile(ctx, prefs.lowMemoryOptimization)
            val bmp = withContext(Dispatchers.IO) {
                ImageDecoder.decodeSampledBitmap(ctx, pathOrUri, profile.maxPreviewEdgePx)
            }
            _sourceBitmap.value = bmp
        }
    }

    fun updatePrompt(text: String) {
        _promptText.value = text
    }

    fun selectTool(tool: AiToolPreset) {
        _selectedTool.value = tool
        if (!tool.needsDetailInput) {
            _promptText.value = tool.basePrompt
        } else if (_promptText.value.isBlank()) {
            _promptText.value = tool.basePrompt
        }
    }

    fun generate(extraDetail: String = "") {
        val currentBmp = _sourceBitmap.value
        val src = _sourcePath.value
        if (currentBmp == null && src.isNullOrBlank()) {
            _status.value = AiStudioStatus.Error("Select or capture a photo first.")
            return
        }

        val tool = _selectedTool.value
        val instruction = buildString {
            val typed = _promptText.value.trim()
            if (typed.isNotBlank()) {
                append(typed)
            } else if (tool != null) {
                append(tool.basePrompt)
            }
            if (extraDetail.isNotBlank()) {
                append(" Specifically: ").append(extraDetail.trim())
            }
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _status.value = AiStudioStatus.Generating("Sending compressed preview to Gemini AI...")
            try {
                val prefs = prefsRepo.preferencesFlow.first()
                val res = aiRepo.editPhotoWithPrompt(
                    sourcePathOrUri = src,
                    preloadedBitmap = currentBmp,
                    instruction = instruction,
                    targetResolutionLabel = prefs.aiOutputResolution
                )
                when (res) {
                    is AiEditResult.Success -> {
                        val before = currentBmp ?: res.bitmap
                        _status.value = AiStudioStatus.ResultReady(before, res.bitmap, instruction)
                    }
                    is AiEditResult.Error -> {
                        _status.value = AiStudioStatus.Error(res.message)
                    }
                }
            } catch (e: CancellationException) {
                _status.value = AiStudioStatus.Idle
                throw e
            }
        }
    }

    fun cancelGeneration() {
        activeJob?.cancel()
        _status.value = AiStudioStatus.Idle
    }

    fun acceptAndContinueEditing(onReadyForEditor: (String, Long?) -> Unit) {
        val ready = _status.value as? AiStudioStatus.ResultReady ?: return
        viewModelScope.launch {
            val aiSavedPath = projectRepo.saveBitmapToProjectMedia(ready.after, prefix = "ai_studio")
            val originalSource = _sourcePath.value ?: aiSavedPath
            val state = EditState(aiBaseImagePath = aiSavedPath)
            val projectId = projectRepo.saveProject(
                existingId = null,
                name = "AI Edit ${System.currentTimeMillis() / 1000}",
                sourceUri = originalSource,
                editState = state,
                previewBitmap = ready.after,
                isDraft = true
            )
            // Also keep working on accepted image if user returns here
            _sourceBitmap.value = ready.after
            _sourcePath.value = aiSavedPath
            _status.value = AiStudioStatus.Idle
            onReadyForEditor(originalSource, projectId)
        }
    }

    fun saveAiResultToGallery() {
        val ready = _status.value as? AiStudioStatus.ResultReady ?: return
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val config = ExportConfig(
                fileName = "WaveAI_${System.currentTimeMillis()}",
                format = prefs.defaultFormat,
                qualityPercent = prefs.defaultQuality.percent,
                resolution = ExportResolution.ORIGINAL,
                folderPath = prefs.defaultSaveFolder
            )
            runCatching {
                val result = PhotoExporter.saveToGallery(getApplication(), ready.after, config)
                val aiSavedPath = projectRepo.saveBitmapToProjectMedia(ready.after, prefix = "ai_saved")
                val projectId = projectRepo.saveProject(
                    existingId = null,
                    name = config.fileName,
                    sourceUri = _sourcePath.value ?: aiSavedPath,
                    editState = EditState(aiBaseImagePath = aiSavedPath),
                    previewBitmap = ready.after,
                    isDraft = false
                )
                projectRepo.recordExport(
                    ExportRecordEntity(
                        projectId = projectId,
                        fileName = result.displayName,
                        outputUri = result.outputUri.toString(),
                        format = config.format.label,
                        qualityLabel = "${config.qualityPercent}%",
                        resolutionLabel = "AI Output",
                        width = result.width,
                        height = result.height,
                        fileSizeBytes = result.fileSizeBytes
                    )
                )
                _savedMessage.value = "Saved ${result.displayName} to Gallery"
            }.onFailure { err ->
                _savedMessage.value = err.localizedMessage ?: "Could not save image"
            }
        }
    }

    fun shareAiResult() {
        val ready = _status.value as? AiStudioStatus.ResultReady ?: return
        viewModelScope.launch {
            val uri = PhotoExporter.createShareableUri(
                getApplication(),
                ready.after,
                ExportFormat.JPEG,
                95,
                "WaveAI_Share"
            )
            PhotoExporter.launchShareSheet(getApplication(), uri, ExportFormat.JPEG.mimeType)
        }
    }

    fun clearSavedMessage() {
        _savedMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
    }
}
