package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.prefs.UserPreferences
import com.example.model.BrushStyle
import com.example.model.DrawStroke
import com.example.model.NormalizedPoint
import com.example.model.RetouchSpot
import com.example.model.RetouchSpotType
import com.example.ui.components.BeforeAfterComparisonView
import com.example.ui.theme.OceanTeal
import com.example.ui.theme.WaveCyan
import com.example.viewmodel.EditorViewModel
import kotlin.math.max
import kotlin.math.min

enum class EditorTab(val label: String, val icon: ImageVector) {
    ADJUST("Adjust", Icons.Rounded.Tune),
    FILTERS("Filters", Icons.Rounded.FilterVintage),
    CROP("Crop", Icons.Rounded.Crop),
    AI_EDIT("AI Edit", Icons.Rounded.AutoAwesome),
    RETOUCH("Retouch", Icons.Rounded.AutoFixHigh),
    BACKGROUND("Bg & Frame", Icons.Rounded.Layers),
    TEXT("Text", Icons.Rounded.TextFields),
    STICKERS("Stickers", Icons.Rounded.EmojiEmotions),
    DRAW("Draw", Icons.Rounded.Brush),
    MORE("More", Icons.Rounded.MoreHoriz)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    sourceUriOrPath: String?,
    projectId: Long?,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenFullAiStudio: (String) -> Unit,
    editorViewModel: EditorViewModel = viewModel()
) {
    LaunchedEffect(sourceUriOrPath, projectId) {
        editorViewModel.initialize(sourceUriOrPath, projectId)
    }

    val uiState by editorViewModel.uiState.collectAsStateWithLifecycle()
    val previewBitmap by editorViewModel.previewBitmap.collectAsStateWithLifecycle()
    val originalBitmap by editorViewModel.originalPreviewBitmap.collectAsStateWithLifecycle()
    val filterThumbs by editorViewModel.filterThumbnails.collectAsStateWithLifecycle()
    val aiState by editorViewModel.aiState.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(EditorTab.ADJUST) }
    var isCompareMode by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    // Zoom & Pan state
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Drawing tool state
    var brushColor by remember { mutableStateOf(0xFF38C9E7L) }
    var brushWidth by remember { mutableFloatStateOf(0.012f) }
    var brushStyle by remember { mutableStateOf(BrushStyle.PEN) }
    val activeStrokePoints = remember { mutableStateListOf<NormalizedPoint>() }

    // Retouch tap state
    var selectedRetouchSpotType by remember { mutableStateOf(RetouchSpotType.BLEMISH_HEAL) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.exportMessage) {
        uiState.exportMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            editorViewModel.clearExportMessage()
        }
    }

    fun handleBack() {
        if (uiState.isDirty) {
            showLeaveDialog = true
        } else {
            onBack()
        }
    }

    BackHandler { handleBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.projectName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        uiState.sourceBounds?.let { b ->
                            Text(
                                text = "${b.width}×${b.height}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { handleBack() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("editor_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { editorViewModel.undo() },
                        enabled = uiState.canUndo,
                        modifier = Modifier.testTag("editor_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { editorViewModel.redo() },
                        enabled = uiState.canRedo,
                        modifier = Modifier.testTag("editor_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = { isCompareMode = !isCompareMode },
                        modifier = Modifier.testTag("editor_compare_button")
                    ) {
                        Icon(
                            Icons.Rounded.Compare,
                            contentDescription = "Compare with original",
                            tint = if (isCompareMode) WaveCyan else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showExportSheet = true },
                        enabled = previewBitmap != null,
                        modifier = Modifier.testTag("editor_export_button")
                    ) {
                        Icon(
                            Icons.Rounded.SaveAlt,
                            contentDescription = "Save and Export",
                            tint = OceanTeal
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
        ) {
            // Central Workspace Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    uiState.isLoadingImage -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(10.dp))
                            Text("Loading high-res workspace...")
                        }
                    }
                    uiState.loadError != null -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.loadError ?: "Failed to load image",
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = onBack) { Text("Back to Studio") }
                        }
                    }
                    isCompareMode && originalBitmap != null && previewBitmap != null -> {
                        BeforeAfterComparisonView(
                            beforeBitmap = originalBitmap!!,
                            afterBitmap = previewBitmap!!,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    previewBitmap != null -> {
                        InteractivePhotoWorkspace(
                            bitmap = previewBitmap!!,
                            activeTab = activeTab,
                            editState = uiState.editState,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            onTransform = { zoomDelta, panDelta ->
                                val newZoom = (zoomScale * zoomDelta).coerceIn(1f, 5f)
                                zoomScale = newZoom
                                panOffset = if (newZoom <= 1.01f) Offset.Zero else panOffset + panDelta
                            },
                            activeStrokePoints = activeStrokePoints,
                            brushColor = brushColor,
                            brushWidth = brushWidth,
                            onStrokeStart = { pt ->
                                activeStrokePoints.clear()
                                activeStrokePoints.add(pt)
                            },
                            onStrokeMove = { pt ->
                                activeStrokePoints.add(pt)
                            },
                            onStrokeEnd = {
                                if (activeStrokePoints.size >= 2) {
                                    editorViewModel.addDrawStroke(
                                        DrawStroke(
                                            id = System.currentTimeMillis(),
                                            points = activeStrokePoints.toList(),
                                            colorArgb = brushColor,
                                            widthNormalized = brushWidth,
                                            style = brushStyle
                                        )
                                    )
                                }
                                activeStrokePoints.clear()
                            },
                            onTapRetouch = { pt ->
                                editorViewModel.addRetouchSpot(
                                    RetouchSpot(
                                        id = System.currentTimeMillis(),
                                        x = pt.x,
                                        y = pt.y,
                                        type = selectedRetouchSpotType
                                    )
                                )
                            },
                            onTapRepositionOverlay = { pt ->
                                val latestText = uiState.editState.textOverlays.lastOrNull()
                                val latestSticker = uiState.editState.stickerOverlays.lastOrNull()
                                if (activeTab == EditorTab.TEXT && latestText != null) {
                                    editorViewModel.updateTextPosition(latestText.id, pt.x, pt.y)
                                } else if (activeTab == EditorTab.STICKERS && latestSticker != null) {
                                    editorViewModel.updateStickerPosition(latestSticker.id, pt.x, pt.y)
                                }
                            },
                            onCropRectChanged = { l, t, r, b ->
                                editorViewModel.updateEditState(recordUndo = true) { s ->
                                    s.copy(
                                        transform = s.transform.copy(
                                            cropLeft = l,
                                            cropTop = t,
                                            cropRight = r,
                                            cropBottom = b
                                        )
                                    )
                                }
                            }
                        )

                        if (zoomScale > 1.05f) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    },
                                    modifier = Modifier.testTag("editor_fit_screen_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.FitScreen,
                                        contentDescription = "Fit to screen",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        if (uiState.isRenderingPreview) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = WaveCyan
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Updating", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Active Tool Panel
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    when (activeTab) {
                        EditorTab.ADJUST -> AdjustToolPanel(uiState.editState, editorViewModel)
                        EditorTab.FILTERS -> FiltersToolPanel(uiState.editState, filterThumbs, editorViewModel)
                        EditorTab.CROP -> CropTransformToolPanel(uiState.editState, editorViewModel)
                        EditorTab.AI_EDIT -> AiInlineToolPanel(
                            aiState = aiState,
                            viewModel = editorViewModel,
                            onOpenFullAiStudio = {
                                val src = uiState.editState.aiBaseImagePath ?: uiState.sourcePathOrUri
                                if (src.isNotBlank()) onOpenFullAiStudio(src)
                            }
                        )
                        EditorTab.RETOUCH -> RetouchToolPanel(
                            editState = uiState.editState,
                            selectedSpotType = selectedRetouchSpotType,
                            onSelectSpotType = { selectedRetouchSpotType = it },
                            viewModel = editorViewModel
                        )
                        EditorTab.BACKGROUND -> BackgroundAndFrameToolPanel(uiState.editState, editorViewModel)
                        EditorTab.TEXT -> TextToolPanel(uiState.editState, editorViewModel)
                        EditorTab.STICKERS -> StickersToolPanel(uiState.editState, editorViewModel)
                        EditorTab.DRAW -> DrawToolPanel(
                            brushColor = brushColor,
                            onColorChange = { brushColor = it },
                            brushWidth = brushWidth,
                            onWidthChange = { brushWidth = it },
                            brushStyle = brushStyle,
                            onStyleChange = { brushStyle = it },
                            strokeCount = uiState.editState.strokes.size,
                            onUndoStroke = { editorViewModel.undoLastStroke() },
                            onClearStrokes = { editorViewModel.clearDrawStrokes() }
                        )
                        EditorTab.MORE -> MoreToolsPanel(uiState.editState, editorViewModel)
                    }

                    // Bottom 10-Tool Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        EditorTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Surface(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { activeTab = tab }
                                    .minimumInteractiveComponentSize()
                                    .testTag("editor_tab_${tab.name.lowercase()}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportSheet) {
        EditorExportSheet(
            projectName = uiState.projectName,
            sourceBounds = uiState.sourceBounds,
            preferences = preferences,
            isExporting = uiState.isExporting,
            estimatedSizeBytes = uiState.estimatedExportBytes,
            onEstimateSize = { fmt, q -> editorViewModel.estimateExportSize(fmt, q) },
            onDismiss = { showExportSheet = false },
            onSaveToGallery = { cfg ->
                editorViewModel.exportToGallery(cfg) { res ->
                    if (res != null) showExportSheet = false
                }
            },
            onSaveToCustomUri = { uri, cfg ->
                editorViewModel.exportToCustomSafUri(uri, cfg)
                showExportSheet = false
            },
            onShare = { cfg ->
                editorViewModel.shareOrCopyExport(
                    cfg.format, cfg.qualityPercent, cfg.resolution,
                    cfg.customWidth, cfg.customHeight, cfg.fileName, copyOnly = false
                )
            },
            onCopyToClipboard = { cfg ->
                editorViewModel.shareOrCopyExport(
                    cfg.format, cfg.qualityPercent, cfg.resolution,
                    cfg.customWidth, cfg.customHeight, cfg.fileName, copyOnly = true
                )
            }
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Save Project Changes?") },
            text = { Text("Save your non-destructive edits as a draft so you can continue editing anytime.") },
            confirmButton = {
                Button(onClick = {
                    showLeaveDialog = false
                    editorViewModel.saveProject(isDraft = true) { onBack() }
                }) {
                    Text("Save Draft")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showLeaveDialog = false
                        onBack()
                    }) {
                        Text("Discard")
                    }
                    TextButton(onClick = { showLeaveDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun InteractivePhotoWorkspace(
    bitmap: Bitmap,
    activeTab: EditorTab,
    editState: com.example.model.EditState,
    zoomScale: Float,
    panOffset: Offset,
    onTransform: (Float, Offset) -> Unit,
    activeStrokePoints: List<NormalizedPoint>,
    brushColor: Long,
    brushWidth: Float,
    onStrokeStart: (NormalizedPoint) -> Unit,
    onStrokeMove: (NormalizedPoint) -> Unit,
    onStrokeEnd: () -> Unit,
    onTapRetouch: (NormalizedPoint) -> Unit,
    onTapRepositionOverlay: (NormalizedPoint) -> Unit,
    onCropRectChanged: (Float, Float, Float, Float) -> Unit
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        val bmpAspect = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)
        val boxAspect = containerW / containerH.coerceAtLeast(1f)
        val drawW: Float
        val drawH: Float
        if (bmpAspect > boxAspect) {
            drawW = containerW
            drawH = containerW / bmpAspect
        } else {
            drawH = containerH
            drawW = containerH * bmpAspect
        }
        val offsetX = (containerW - drawW) / 2f
        val offsetY = (containerH - drawH) / 2f

        fun toNormalized(pos: Offset): NormalizedPoint {
            val nx = ((pos.x - offsetX) / drawW.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val ny = ((pos.y - offsetY) / drawH.coerceAtLeast(1f)).coerceIn(0f, 1f)
            return NormalizedPoint(nx, ny)
        }

        val gestureModifier = when (activeTab) {
            EditorTab.DRAW -> Modifier.pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start -> onStrokeStart(toNormalized(start)) },
                    onDrag = { change, _ ->
                        change.consume()
                        onStrokeMove(toNormalized(change.position))
                    },
                    onDragEnd = { onStrokeEnd() },
                    onDragCancel = { onStrokeEnd() }
                )
            }
            EditorTab.RETOUCH -> Modifier.pointerInput(Unit) {
                detectTapGestures { pos -> onTapRetouch(toNormalized(pos)) }
            }
            EditorTab.TEXT, EditorTab.STICKERS -> Modifier.pointerInput(Unit) {
                detectTapGestures { pos -> onTapRepositionOverlay(toNormalized(pos)) }
            }
            else -> Modifier.pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransform(zoom, pan)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(gestureModifier)
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Edited Photo Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
            )

            // Live Draw Preview while finger is dragging
            if (activeStrokePoints.size >= 2) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = Path().apply {
                        val first = activeStrokePoints.first()
                        moveTo(offsetX + first.x * drawW, offsetY + first.y * drawH)
                        for (i in 1 until activeStrokePoints.size) {
                            val pt = activeStrokePoints[i]
                            lineTo(offsetX + pt.x * drawW, offsetY + pt.y * drawH)
                        }
                    }
                    drawPath(
                        path = p,
                        color = Color(brushColor),
                        style = Stroke(
                            width = (brushWidth * min(drawW, drawH)).coerceAtLeast(4f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            // Interactive Crop Guide Overlay when Crop tab is open
            if (activeTab == EditorTab.CROP) {
                var draggingCorner by remember { mutableStateOf<Int?>(null) }
                var l by remember(editState.transform.cropLeft) { mutableFloatStateOf(editState.transform.cropLeft) }
                var t by remember(editState.transform.cropTop) { mutableFloatStateOf(editState.transform.cropTop) }
                var r by remember(editState.transform.cropRight) { mutableFloatStateOf(editState.transform.cropRight) }
                var b by remember(editState.transform.cropBottom) { mutableFloatStateOf(editState.transform.cropBottom) }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(drawW, drawH) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val np = toNormalized(start)
                                    val dTL = max(kotlin.math.abs(np.x - l), kotlin.math.abs(np.y - t))
                                    val dBR = max(kotlin.math.abs(np.x - r), kotlin.math.abs(np.y - b))
                                    draggingCorner = when {
                                        dTL < 0.14f -> 0
                                        dBR < 0.14f -> 1
                                        else -> 2
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dx = dragAmount.x / drawW.coerceAtLeast(1f)
                                    val dy = dragAmount.y / drawH.coerceAtLeast(1f)
                                    when (draggingCorner) {
                                        0 -> {
                                            l = (l + dx).coerceIn(0f, r - 0.15f)
                                            t = (t + dy).coerceIn(0f, b - 0.15f)
                                        }
                                        1 -> {
                                            r = (r + dx).coerceIn(l + 0.15f, 1f)
                                            b = (b + dy).coerceIn(t + 0.15f, 1f)
                                        }
                                        else -> {
                                            val wSpan = r - l
                                            val hSpan = b - t
                                            val nl = (l + dx).coerceIn(0f, 1f - wSpan)
                                            val nt = (t + dy).coerceIn(0f, 1f - hSpan)
                                            l = nl
                                            r = nl + wSpan
                                            t = nt
                                            b = nt + hSpan
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggingCorner = null
                                    onCropRectChanged(l, t, r, b)
                                }
                            )
                        }
                ) {
                    val leftPx = offsetX + l * drawW
                    val topPx = offsetY + t * drawH
                    val rightPx = offsetX + r * drawW
                    val botPx = offsetY + b * drawH
                    drawRect(
                        color = WaveCyan,
                        topLeft = Offset(leftPx, topPx),
                        size = Size(rightPx - leftPx, botPx - topPx),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    // Corner handles
                    val handleR = 7.dp.toPx()
                    drawCircle(Color.White, handleR, Offset(leftPx, topPx))
                    drawCircle(WaveCyan, handleR - 2.dp.toPx(), Offset(leftPx, topPx))
                    drawCircle(Color.White, handleR, Offset(rightPx, botPx))
                    drawCircle(WaveCyan, handleR - 2.dp.toPx(), Offset(rightPx, botPx))
                }
            }
        }
    }
}
