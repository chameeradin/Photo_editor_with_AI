package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiEditResult
import com.example.ai.AiPhotoRepository
import com.example.data.ProjectRepository
import com.example.data.db.ExportRecordEntity
import com.example.data.db.WaveDatabase
import com.example.data.prefs.ExportFormat
import com.example.data.prefs.ExportResolution
import com.example.data.prefs.UserPreferencesRepository
import com.example.imaging.ColorFilterEngine
import com.example.imaging.ExportConfig
import com.example.imaging.ExportResult
import com.example.imaging.ImageBounds
import com.example.imaging.ImageDecoder
import com.example.imaging.MemoryManager
import com.example.imaging.PhotoExporter
import com.example.model.AdjustmentParam
import com.example.model.BasicAdjustments
import com.example.model.CropPreset
import com.example.model.DrawStroke
import com.example.model.EditState
import com.example.model.FilterPreset
import com.example.model.FrameConfig
import com.example.model.RetouchSpot
import com.example.model.ShapeOverlay
import com.example.model.StickerOverlay
import com.example.model.TextOverlay
import com.example.model.WatermarkConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AiInlineState {
    data object Idle : AiInlineState
    data class Loading(val prompt: String) : AiInlineState
    data class Preview(val beforeBitmap: Bitmap, val afterBitmap: Bitmap, val prompt: String) : AiInlineState
    data class Error(val message: String, val lastPrompt: String) : AiInlineState
}

data class EditorUiState(
    val projectId: Long? = null,
    val projectName: String = "Wave Edit",
    val sourcePathOrUri: String = "",
    val sourceBounds: ImageBounds? = null,
    val editState: EditState = EditState(),
    val isLoadingImage: Boolean = true,
    val isRenderingPreview: Boolean = false,
    val loadError: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isDirty: Boolean = false,
    val isExporting: Boolean = false,
    val estimatedExportBytes: Long? = null,
    val exportMessage: String? = null,
    val lastExportResult: ExportResult? = null
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val db = WaveDatabase.getInstance(application)
    private val projectRepo = ProjectRepository(application, db.waveDao())
    private val prefsRepo = UserPreferencesRepository(application)
    private val aiRepo = AiPhotoRepository(application)

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _originalPreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val originalPreviewBitmap: StateFlow<Bitmap?> = _originalPreviewBitmap.asStateFlow()

    private val _filterThumbnails = MutableStateFlow<Map<FilterPreset, Bitmap>>(emptyMap())
    val filterThumbnails: StateFlow<Map<FilterPreset, Bitmap>> = _filterThumbnails.asStateFlow()

    private val _aiState = MutableStateFlow<AiInlineState>(AiInlineState.Idle)
    val aiState: StateFlow<AiInlineState> = _aiState.asStateFlow()

    private var basePreviewBitmap: Bitmap? = null
    private var loadedBaseSourcePath: String? = null
    private var renderJob: Job? = null
    private var aiJob: Job? = null

    private val undoStack = ArrayDeque<EditState>()
    private val redoStack = ArrayDeque<EditState>()
    private val maxUndoDepth = 25

    fun initialize(sourceUriOrPath: String?, projectId: Long?) {
        if (_uiState.value.sourcePathOrUri == sourceUriOrPath &&
            _uiState.value.projectId == projectId &&
            basePreviewBitmap != null
        ) {
            return
        }
        viewModelScope.launch {
            _uiState.value = EditorUiState(isLoadingImage = true)
            undoStack.clear()
            redoStack.clear()

            val project = projectId?.let { projectRepo.getProject(it) }
            val resolvedSource = project?.sourceUri ?: sourceUriOrPath.orEmpty()
            if (resolvedSource.isBlank()) {
                _uiState.value = EditorUiState(
                    isLoadingImage = false,
                    loadError = "No photo provided."
                )
                return@launch
            }

            val initialEditState = if (project != null) {
                EditState.fromJsonString(project.editStateJson)
            } else {
                EditState()
            }

            val prefs = prefsRepo.preferencesFlow.first()
            val ctx = getApplication<Application>()
            val memProfile = MemoryManager.getMemoryProfile(ctx, prefs.lowMemoryOptimization)

            val bounds = withContext(Dispatchers.IO) {
                ImageDecoder.readImageBounds(ctx, resolvedSource)
            }
            val origThumb = withContext(Dispatchers.IO) {
                ImageDecoder.decodeSampledBitmap(
                    ctx,
                    resolvedSource,
                    memProfile.maxPreviewEdgePx,
                    preferLowMemConfig = false
                )
            }
            if (origThumb == null) {
                _uiState.value = EditorUiState(
                    isLoadingImage = false,
                    loadError = "Unable to decode the selected image file."
                )
                return@launch
            }

            _originalPreviewBitmap.value = origThumb
            val activeSource = initialEditState.aiBaseImagePath ?: resolvedSource
            val activeBase = if (activeSource == resolvedSource) {
                origThumb
            } else {
                withContext(Dispatchers.IO) {
                    ImageDecoder.decodeSampledBitmap(
                        ctx,
                        activeSource,
                        memProfile.maxPreviewEdgePx,
                        preferLowMemConfig = false
                    )
                } ?: origThumb
            }
            basePreviewBitmap = activeBase
            loadedBaseSourcePath = activeSource

            val thumbs = withContext(Dispatchers.Default) {
                ColorFilterEngine.generateFilterThumbnails(activeBase)
            }
            _filterThumbnails.value = thumbs

            _uiState.value = EditorUiState(
                projectId = project?.id,
                projectName = project?.name ?: "Wave_${System.currentTimeMillis() / 1000}",
                sourcePathOrUri = resolvedSource,
                sourceBounds = bounds,
                editState = initialEditState,
                isLoadingImage = false
            )
            scheduleRender(initialEditState)
        }
    }

    fun updateEditState(recordUndo: Boolean = true, transform: (EditState) -> EditState) {
        val current = _uiState.value.editState
        val updated = transform(current)
        if (updated == current) return

        if (recordUndo) {
            pushUndo(current)
        }
        _uiState.value = _uiState.value.copy(
            editState = updated,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isDirty = true
        )
        scheduleRender(updated)
    }

    fun commitUndoSnapshot(previousState: EditState) {
        if (previousState != _uiState.value.editState) {
            pushUndo(previousState)
            _uiState.value = _uiState.value.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    private fun pushUndo(snapshot: EditState) {
        if (undoStack.size >= maxUndoDepth) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value.editState
        val previous = undoStack.removeLast()
        redoStack.addLast(current)
        applyRestoredState(previous)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value.editState
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        applyRestoredState(next)
    }

    private fun applyRestoredState(restored: EditState) {
        viewModelScope.launch {
            val targetBase = restored.aiBaseImagePath ?: _uiState.value.sourcePathOrUri
            if (targetBase != loadedBaseSourcePath && targetBase.isNotBlank()) {
                reloadBasePreview(targetBase)
            }
            _uiState.value = _uiState.value.copy(
                editState = restored,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                isDirty = true
            )
            scheduleRender(restored)
        }
    }

    private suspend fun reloadBasePreview(pathOrUri: String) {
        val ctx = getApplication<Application>()
        val prefs = prefsRepo.preferencesFlow.first()
        val profile = MemoryManager.getMemoryProfile(ctx, prefs.lowMemoryOptimization)
        val bmp = withContext(Dispatchers.IO) {
            ImageDecoder.decodeSampledBitmap(ctx, pathOrUri, profile.maxPreviewEdgePx)
        }
        if (bmp != null) {
            val old = basePreviewBitmap
            basePreviewBitmap = bmp
            loadedBaseSourcePath = pathOrUri
            if (old != null && old !== _originalPreviewBitmap.value && !old.isRecycled) {
                old.recycle()
            }
            _filterThumbnails.value = withContext(Dispatchers.Default) {
                ColorFilterEngine.generateFilterThumbnails(bmp)
            }
        }
    }

    private fun scheduleRender(state: EditState) {
        val base = basePreviewBitmap ?: return
        if (base.isRecycled) return
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRenderingPreview = true)
            val rendered = withContext(Dispatchers.Default) {
                ColorFilterEngine.renderFullPipeline(
                    context = getApplication(),
                    baseBitmap = base,
                    state = state,
                    isPreview = true
                )
            }
            val prev = _previewBitmap.value
            _previewBitmap.value = rendered
            if (prev != null && prev !== base && prev !== _originalPreviewBitmap.value && !prev.isRecycled) {
                prev.recycle()
            }
            _uiState.value = _uiState.value.copy(isRenderingPreview = false)
        }
    }

    fun setAdjustment(param: AdjustmentParam, value: Float, recordUndo: Boolean = false) {
        updateEditState(recordUndo = recordUndo) { s ->
            s.copy(adjustments = s.adjustments.set(param, value))
        }
    }

    fun resetAdjustments() {
        updateEditState { it.copy(adjustments = BasicAdjustments()) }
    }

    fun selectFilter(preset: FilterPreset) {
        updateEditState { it.copy(filter = preset) }
    }

    fun setFilterIntensity(intensity: Float, recordUndo: Boolean = false) {
        updateEditState(recordUndo = recordUndo) { it.copy(filterIntensity = intensity.coerceIn(0f, 1f)) }
    }

    fun rotateRight() {
        updateEditState { s ->
            s.copy(transform = s.transform.copy(rotationDegrees = (s.transform.rotationDegrees + 90) % 360))
        }
    }

    fun rotateLeft() {
        updateEditState { s ->
            s.copy(transform = s.transform.copy(rotationDegrees = (s.transform.rotationDegrees + 270) % 360))
        }
    }

    fun toggleFlipHorizontal() {
        updateEditState { s ->
            s.copy(transform = s.transform.copy(flipHorizontal = !s.transform.flipHorizontal))
        }
    }

    fun toggleFlipVertical() {
        updateEditState { s ->
            s.copy(transform = s.transform.copy(flipVertical = !s.transform.flipVertical))
        }
    }

    fun applyCropPreset(preset: CropPreset) {
        val ratio = preset.aspectRatio
        if (ratio == null) {
            updateEditState { s ->
                s.copy(
                    transform = s.transform.copy(
                        cropPreset = preset,
                        cropLeft = 0f,
                        cropTop = 0f,
                        cropRight = 1f,
                        cropBottom = 1f
                    )
                )
            }
            return
        }
        val base = basePreviewBitmap ?: return
        val imgAspect = base.width.toFloat() / base.height.coerceAtLeast(1)
        val normW: Float
        val normH: Float
        if (ratio > imgAspect) {
            normW = 1f
            normH = (imgAspect / ratio).coerceIn(0.1f, 1f)
        } else {
            normH = 1f
            normW = (ratio / imgAspect).coerceIn(0.1f, 1f)
        }
        val left = (1f - normW) / 2f
        val top = (1f - normH) / 2f
        updateEditState { s ->
            s.copy(
                transform = s.transform.copy(
                    cropPreset = preset,
                    cropLeft = left,
                    cropTop = top,
                    cropRight = left + normW,
                    cropBottom = top + normH
                )
            )
        }
    }

    fun addDrawStroke(stroke: DrawStroke) {
        updateEditState { it.copy(strokes = it.strokes + stroke) }
    }

    fun undoLastStroke() {
        if (_uiState.value.editState.strokes.isEmpty()) return
        updateEditState { it.copy(strokes = it.strokes.dropLast(1)) }
    }

    fun clearDrawStrokes() {
        if (_uiState.value.editState.strokes.isEmpty()) return
        updateEditState { it.copy(strokes = emptyList()) }
    }

    fun addTextOverlay(overlay: TextOverlay) {
        updateEditState { it.copy(textOverlays = it.textOverlays + overlay) }
    }

    fun updateTextPosition(id: Long, nx: Float, ny: Float) {
        updateEditState(recordUndo = false) { s ->
            s.copy(
                textOverlays = s.textOverlays.map { t ->
                    if (t.id == id) t.copy(x = nx.coerceIn(0.05f, 0.95f), y = ny.coerceIn(0.05f, 0.95f))
                    else t
                }
            )
        }
    }

    fun removeTextOverlay(id: Long) {
        updateEditState { s -> s.copy(textOverlays = s.textOverlays.filterNot { it.id == id }) }
    }

    fun addSticker(sticker: StickerOverlay) {
        updateEditState { it.copy(stickerOverlays = it.stickerOverlays + sticker) }
    }

    fun updateStickerPosition(id: Long, nx: Float, ny: Float) {
        updateEditState(recordUndo = false) { s ->
            s.copy(
                stickerOverlays = s.stickerOverlays.map { st ->
                    if (st.id == id) st.copy(x = nx.coerceIn(0.05f, 0.95f), y = ny.coerceIn(0.05f, 0.95f))
                    else st
                }
            )
        }
    }

    fun removeSticker(id: Long) {
        updateEditState { s -> s.copy(stickerOverlays = s.stickerOverlays.filterNot { it.id == id }) }
    }

    fun addShape(shape: ShapeOverlay) {
        updateEditState { it.copy(shapeOverlays = it.shapeOverlays + shape) }
    }

    fun removeShape(id: Long) {
        updateEditState { s -> s.copy(shapeOverlays = s.shapeOverlays.filterNot { it.id == id }) }
    }

    fun addRetouchSpot(spot: RetouchSpot) {
        updateEditState { s -> s.copy(retouch = s.retouch.copy(spots = s.retouch.spots + spot)) }
    }

    fun clearRetouchSpots() {
        updateEditState { s -> s.copy(retouch = s.retouch.copy(spots = emptyList())) }
    }

    fun updateFrame(frame: FrameConfig) {
        updateEditState { it.copy(frame = frame) }
    }

    fun updateWatermark(wm: WatermarkConfig) {
        updateEditState { it.copy(watermark = wm) }
    }

    fun runAiEdit(prompt: String) {
        val currentPreview = _previewBitmap.value ?: basePreviewBitmap
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiState.value = AiInlineState.Loading(prompt)
            try {
                val prefs = prefsRepo.preferencesFlow.first()
                val res = aiRepo.editPhotoWithPrompt(
                    sourcePathOrUri = _uiState.value.editState.aiBaseImagePath ?: _uiState.value.sourcePathOrUri,
                    preloadedBitmap = currentPreview,
                    instruction = prompt,
                    targetResolutionLabel = prefs.aiOutputResolution
                )
                when (res) {
                    is AiEditResult.Success -> {
                        val before = currentPreview ?: res.bitmap
                        _aiState.value = AiInlineState.Preview(
                            beforeBitmap = before,
                            afterBitmap = res.bitmap,
                            prompt = prompt
                        )
                    }
                    is AiEditResult.Error -> {
                        _aiState.value = AiInlineState.Error(res.message, prompt)
                    }
                }
            } catch (e: CancellationException) {
                _aiState.value = AiInlineState.Idle
                throw e
            }
        }
    }

    fun cancelAiEdit() {
        aiJob?.cancel()
        _aiState.value = AiInlineState.Idle
    }

    fun acceptAiResult() {
        val preview = _aiState.value as? AiInlineState.Preview ?: return
        viewModelScope.launch {
            val savedPath = projectRepo.saveBitmapToProjectMedia(preview.afterBitmap, prefix = "ai_edit")
            reloadBasePreview(savedPath)
            // Keep overlays/frames if desired or reset adjustments baked into AI output cleanly
            updateEditState(recordUndo = true) { s ->
                s.copy(aiBaseImagePath = savedPath)
            }
            _aiState.value = AiInlineState.Idle
        }
    }

    fun discardAiResult() {
        _aiState.value = AiInlineState.Idle
    }

    fun saveProject(isDraft: Boolean, customName: String? = null, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.sourcePathOrUri.isBlank()) return@launch
            val finalName = (customName ?: state.projectName).ifBlank { "Wave Edit" }
            val id = projectRepo.saveProject(
                existingId = state.projectId,
                name = finalName,
                sourceUri = state.sourcePathOrUri,
                editState = state.editState,
                previewBitmap = _previewBitmap.value,
                isDraft = isDraft
            )
            _uiState.value = _uiState.value.copy(
                projectId = id,
                projectName = finalName,
                isDirty = false
            )
            onSaved(id)
        }
    }

    fun estimateExportSize(format: ExportFormat, qualityPercent: Int) {
        val bmp = _previewBitmap.value ?: return
        viewModelScope.launch {
            val bytes = PhotoExporter.estimateEncodedSizeBytes(bmp, format, qualityPercent)
            _uiState.value = _uiState.value.copy(estimatedExportBytes = bytes)
        }
    }

    fun exportToGallery(config: ExportConfig, onComplete: (ExportResult?) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true, exportMessage = null)
            try {
                val rendered = PhotoExporter.renderFinalBitmap(
                    context = getApplication(),
                    sourcePathOrUri = _uiState.value.sourcePathOrUri,
                    state = _uiState.value.editState,
                    resolution = config.resolution,
                    customWidth = config.customWidth,
                    customHeight = config.customHeight
                ) ?: throw IllegalStateException("Could not render final image")

                val result = PhotoExporter.saveToGallery(getApplication(), rendered, config)
                rendered.recycle()

                val projectId = projectRepo.saveProject(
                    existingId = _uiState.value.projectId,
                    name = config.fileName.ifBlank { _uiState.value.projectName },
                    sourceUri = _uiState.value.sourcePathOrUri,
                    editState = _uiState.value.editState,
                    previewBitmap = _previewBitmap.value,
                    isDraft = false
                )
                projectRepo.recordExport(
                    ExportRecordEntity(
                        projectId = projectId,
                        fileName = result.displayName,
                        outputUri = result.outputUri.toString(),
                        format = config.format.label,
                        qualityLabel = "${config.qualityPercent}%",
                        resolutionLabel = config.resolution.label,
                        width = result.width,
                        height = result.height,
                        fileSizeBytes = result.fileSizeBytes
                    )
                )
                _uiState.value = _uiState.value.copy(
                    projectId = projectId,
                    isDirty = false,
                    isExporting = false,
                    lastExportResult = result,
                    exportMessage = "Saved ${result.displayName} (${MemoryManager.formatBytes(result.fileSizeBytes)})"
                )
                onComplete(result)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportMessage = e.localizedMessage ?: "Export failed"
                )
                onComplete(null)
            }
        }
    }

    fun exportToCustomSafUri(destinationUri: Uri, config: ExportConfig) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true, exportMessage = null)
            try {
                val rendered = PhotoExporter.renderFinalBitmap(
                    context = getApplication(),
                    sourcePathOrUri = _uiState.value.sourcePathOrUri,
                    state = _uiState.value.editState,
                    resolution = config.resolution,
                    customWidth = config.customWidth,
                    customHeight = config.customHeight
                ) ?: throw IllegalStateException("Could not render final image")

                val result = PhotoExporter.saveToCustomUri(getApplication(), rendered, destinationUri, config)
                rendered.recycle()

                projectRepo.recordExport(
                    ExportRecordEntity(
                        projectId = _uiState.value.projectId,
                        fileName = result.displayName,
                        outputUri = result.outputUri.toString(),
                        format = config.format.label,
                        qualityLabel = "${config.qualityPercent}%",
                        resolutionLabel = config.resolution.label,
                        width = result.width,
                        height = result.height,
                        fileSizeBytes = result.fileSizeBytes
                    )
                )
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    lastExportResult = result,
                    exportMessage = "Saved to selected folder (${MemoryManager.formatBytes(result.fileSizeBytes)})"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportMessage = e.localizedMessage ?: "Failed to save to folder"
                )
            }
        }
    }

    fun shareOrCopyExport(
        format: ExportFormat,
        qualityPercent: Int,
        resolution: ExportResolution,
        customWidth: Int?,
        customHeight: Int?,
        fileName: String,
        copyOnly: Boolean
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true, exportMessage = null)
            try {
                val rendered = PhotoExporter.renderFinalBitmap(
                    context = getApplication(),
                    sourcePathOrUri = _uiState.value.sourcePathOrUri,
                    state = _uiState.value.editState,
                    resolution = resolution,
                    customWidth = customWidth,
                    customHeight = customHeight
                ) ?: throw IllegalStateException("Render failed")
                val uri = PhotoExporter.createShareableUri(
                    getApplication(), rendered, format, qualityPercent, fileName
                )
                rendered.recycle()
                if (copyOnly) {
                    PhotoExporter.copyImageToClipboard(getApplication(), uri)
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportMessage = "Image copied to clipboard"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isExporting = false)
                    PhotoExporter.launchShareSheet(getApplication(), uri, format.mimeType)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportMessage = e.localizedMessage ?: "Action failed"
                )
            }
        }
    }

    fun clearExportMessage() {
        _uiState.value = _uiState.value.copy(exportMessage = null)
    }

    override fun onCleared() {
        super.onCleared()
        renderJob?.cancel()
        aiJob?.cancel()
        _filterThumbnails.value.values.forEach { if (!it.isRecycled) it.recycle() }
        _previewBitmap.value?.let { if (!it.isRecycled) it.recycle() }
        _originalPreviewBitmap.value?.let { if (!it.isRecycled) it.recycle() }
        basePreviewBitmap?.let { if (!it.isRecycled) it.recycle() }
    }
}
