package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiPromptCatalog
import com.example.ai.AiToolPreset
import com.example.model.AdjustmentParam
import com.example.model.BrushStyle
import com.example.model.CropPreset
import com.example.model.EditState
import com.example.model.EditorFont
import com.example.model.FilterPreset
import com.example.model.FrameStyle
import com.example.model.RetouchSpotType
import com.example.model.ShapeOverlay
import com.example.model.ShapeType
import com.example.model.StickerOverlay
import com.example.model.TextAlignOption
import com.example.model.TextOverlay
import com.example.model.WatermarkPosition
import com.example.ui.components.BeforeAfterComparisonView
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OceanTeal
import com.example.ui.theme.WaveCyan
import com.example.viewmodel.AiInlineState
import com.example.viewmodel.EditorViewModel
import kotlin.math.roundToInt

private val PaletteColors = listOf(
    0xFFFFFFFF, 0xFF101820, 0xFF38C9E7, 0xFF00A6A6, 0xFF123B5D,
    0xFFFF5A5F, 0xFFFFB400, 0xFF2EC4B6, 0xFFE71D36, 0xFF9B5DE5
)

private val StickerCatalog = listOf(
    "✨", "🌊", "☀️", "🌴", "📸", "💙", "🔥", "⭐", "🎉", "🦋",
    "🌸", "🍀", "⚡", "💫", "🎨", "😎", "🥳", "❤️", "🏆", "🌈"
)

@Composable
fun AdjustToolPanel(
    editState: EditState,
    viewModel: EditorViewModel
) {
    var selectedParam by remember { mutableStateOf(AdjustmentParam.BRIGHTNESS) }
    var snapshotBeforeDrag by remember { mutableStateOf<EditState?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdjustmentParam.entries) { param ->
                val activeVal = editState.adjustments.get(param)
                val isModified = kotlin.math.abs(activeVal - param.defaultValue) > 0.1f
                FilterChip(
                    selected = selectedParam == param,
                    onClick = { selectedParam = param },
                    label = {
                        Text(
                            if (isModified) "${param.label} (${activeVal.roundToInt()})"
                            else param.label
                        )
                    },
                    modifier = Modifier.testTag("adjust_chip_${param.name.lowercase()}")
                )
            }
        }

        val currentVal = editState.adjustments.get(selectedParam)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = selectedParam.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = currentVal.roundToInt().toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = { viewModel.setAdjustment(selectedParam, selectedParam.defaultValue, recordUndo = true) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Reset")
                }
                TextButton(
                    onClick = { viewModel.resetAdjustments() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Reset All")
                }
            }
        }

        Slider(
            value = currentVal,
            onValueChange = { newVal ->
                if (snapshotBeforeDrag == null) {
                    snapshotBeforeDrag = editState
                }
                viewModel.setAdjustment(selectedParam, newVal, recordUndo = false)
            },
            onValueChangeFinished = {
                snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                snapshotBeforeDrag = null
            },
            valueRange = selectedParam.min..selectedParam.max,
            modifier = Modifier.testTag("adjust_slider")
        )
    }
}

@Composable
fun FiltersToolPanel(
    editState: EditState,
    filterThumbs: Map<FilterPreset, Bitmap>,
    viewModel: EditorViewModel
) {
    var snapshotBeforeDrag by remember { mutableStateOf<EditState?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(FilterPreset.entries, key = { it.id }) { preset ->
                val selected = editState.filter == preset
                val thumb = filterThumbs[preset]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(74.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.selectFilter(preset) }
                        .testTag("filter_item_${preset.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) WaveCyan else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumb != null && !thumb.isRecycled) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = preset.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(66.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (editState.filter != FilterPreset.ORIGINAL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Intensity", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(12.dp))
                Slider(
                    value = editState.filterIntensity,
                    onValueChange = {
                        if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                        viewModel.setFilterIntensity(it, recordUndo = false)
                    },
                    onValueChangeFinished = {
                        snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                        snapshotBeforeDrag = null
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(editState.filterIntensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
        }
    }
}

@Composable
fun CropTransformToolPanel(
    editState: EditState,
    viewModel: EditorViewModel
) {
    val t = editState.transform
    var subMode by remember { mutableStateOf("Aspect") }
    var resizeW by remember(t.resizeWidth) { mutableStateOf(t.resizeWidth?.toString() ?: "") }
    var resizeH by remember(t.resizeHeight) { mutableStateOf(t.resizeHeight?.toString() ?: "") }
    var snapshotBeforeDrag by remember { mutableStateOf<EditState?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Aspect", "Rotate & Flip", "Straighten", "Perspective", "Resize").forEach { tab ->
                FilterChip(
                    selected = subMode == tab,
                    onClick = { subMode = tab },
                    label = { Text(tab) }
                )
            }
        }

        when (subMode) {
            "Aspect" -> {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CropPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = t.cropPreset == preset,
                            onClick = { viewModel.applyCropPreset(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("crop_preset_${preset.name.lowercase()}")
                        )
                    }
                }
            }
            "Rotate & Flip" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutlinedButton(onClick = { viewModel.rotateLeft() }) {
                        Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("-90°")
                    }
                    OutlinedButton(onClick = { viewModel.rotateRight() }) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("+90°")
                    }
                    OutlinedButton(onClick = { viewModel.toggleFlipHorizontal() }) {
                        Icon(Icons.Rounded.Flip, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Flip H")
                    }
                    OutlinedButton(onClick = { viewModel.toggleFlipVertical() }) {
                        Text("Flip V")
                    }
                }
            }
            "Straighten" -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${t.straightenDegrees.roundToInt()}°",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = t.straightenDegrees,
                        onValueChange = { deg ->
                            if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                            viewModel.updateEditState(recordUndo = false) {
                                it.copy(transform = it.transform.copy(straightenDegrees = deg))
                            }
                        },
                        onValueChangeFinished = {
                            snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                            snapshotBeforeDrag = null
                        },
                        valueRange = -45f..45f,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        viewModel.updateEditState { it.copy(transform = it.transform.copy(straightenDegrees = 0f)) }
                    }) { Text("Reset") }
                }
            }
            "Perspective" -> {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tilt H", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(50.dp))
                        Slider(
                            value = t.perspectiveX,
                            onValueChange = { px ->
                                if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                                viewModel.updateEditState(recordUndo = false) {
                                    it.copy(transform = it.transform.copy(perspectiveX = px))
                                }
                            },
                            onValueChangeFinished = {
                                snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                                snapshotBeforeDrag = null
                            },
                            valueRange = -0.3f..0.3f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tilt V", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(50.dp))
                        Slider(
                            value = t.perspectiveY,
                            onValueChange = { py ->
                                if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                                viewModel.updateEditState(recordUndo = false) {
                                    it.copy(transform = it.transform.copy(perspectiveY = py))
                                }
                            },
                            onValueChangeFinished = {
                                snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                                snapshotBeforeDrag = null
                            },
                            valueRange = -0.3f..0.3f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            "Resize" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = resizeW,
                        onValueChange = { resizeW = it.filter(Char::isDigit) },
                        label = { Text("Width") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = resizeH,
                        onValueChange = { resizeH = it.filter(Char::isDigit) },
                        label = { Text("Height") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val w = resizeW.toIntOrNull()?.coerceIn(64, 4096)
                        val h = resizeH.toIntOrNull()?.coerceIn(64, 4096)
                        viewModel.updateEditState {
                            it.copy(transform = it.transform.copy(resizeWidth = w, resizeHeight = h))
                        }
                    }) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
fun AiInlineToolPanel(
    aiState: AiInlineState,
    viewModel: EditorViewModel,
    onOpenFullAiStudio: () -> Unit
) {
    var prompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (aiState) {
            is AiInlineState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Gemini AI editing image (may take 30–60s)...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    TextButton(onClick = { viewModel.cancelAiEdit() }) {
                        Text("Cancel")
                    }
                }
            }
            is AiInlineState.Preview -> {
                BeforeAfterComparisonView(
                    beforeBitmap = aiState.beforeBitmap,
                    afterBitmap = aiState.afterBitmap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.discardAiResult() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Discard")
                    }
                    OutlinedButton(
                        onClick = { viewModel.runAiEdit(aiState.prompt) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Retry")
                    }
                    Button(
                        onClick = { viewModel.acceptAiResult() },
                        colors = ButtonDefaults.buttonColors(containerColor = OceanTeal),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Accept")
                    }
                }
            }
            is AiInlineState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { viewModel.runAiEdit(aiState.lastPrompt) }) {
                                Text("Retry")
                            }
                            TextButton(onClick = { viewModel.discardAiResult() }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
            is AiInlineState.Idle -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AiToolPreset.entries) { tool ->
                        AssistChip(
                            onClick = {
                                if (!tool.needsDetailInput) {
                                    viewModel.runAiEdit(tool.basePrompt)
                                } else {
                                    prompt = tool.basePrompt
                                }
                            },
                            label = { Text(tool.title) },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text(AiPromptCatalog.examples.first()) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.runAiEdit(prompt) },
                        enabled = prompt.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = OceanTeal)
                    ) {
                        Text("Generate")
                    }
                }
                TextButton(
                    onClick = onOpenFullAiStudio,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Open Full AI Photo Editor Studio →")
                }
            }
        }
    }
}

@Composable
fun RetouchToolPanel(
    editState: EditState,
    selectedSpotType: RetouchSpotType,
    onSelectSpotType: (RetouchSpotType) -> Unit,
    viewModel: EditorViewModel
) {
    val r = editState.retouch
    var sliderMode by remember { mutableStateOf("Skin Smooth") }
    var snapshotBeforeDrag by remember { mutableStateOf<EditState?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Skin Smooth", "Portrait Enhance", "Teeth Whiten", "Tap Spots").forEach { mode ->
                FilterChip(
                    selected = sliderMode == mode,
                    onClick = { sliderMode = mode },
                    label = { Text(mode) }
                )
            }
        }

        when (sliderMode) {
            "Skin Smooth" -> {
                RetouchSliderRow(
                    label = "Skin Smoothing",
                    value = r.skinSmoothStrength,
                    onValueChange = { v ->
                        if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                        viewModel.updateEditState(recordUndo = false) {
                            it.copy(retouch = it.retouch.copy(skinSmoothStrength = v))
                        }
                    },
                    onFinished = {
                        snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                        snapshotBeforeDrag = null
                    }
                )
            }
            "Portrait Enhance" -> {
                RetouchSliderRow(
                    label = "Portrait Enhance",
                    value = r.portraitEnhanceStrength,
                    onValueChange = { v ->
                        if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                        viewModel.updateEditState(recordUndo = false) {
                            it.copy(retouch = it.retouch.copy(portraitEnhanceStrength = v))
                        }
                    },
                    onFinished = {
                        snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                        snapshotBeforeDrag = null
                    }
                )
            }
            "Teeth Whiten" -> {
                RetouchSliderRow(
                    label = "Teeth Whitening",
                    value = r.teethWhitenStrength,
                    onValueChange = { v ->
                        if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                        viewModel.updateEditState(recordUndo = false) {
                            it.copy(retouch = it.retouch.copy(teethWhitenStrength = v))
                        }
                    },
                    onFinished = {
                        snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                        snapshotBeforeDrag = null
                    }
                )
            }
            "Tap Spots" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RetouchSpotType.entries.forEach { st ->
                            FilterChip(
                                selected = selectedSpotType == st,
                                onClick = { onSelectSpotType(st) },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    if (r.spots.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearRetouchSpots() }) {
                            Text("Clear (${r.spots.size})")
                        }
                    }
                }
                Text(
                    text = "Tap directly on a blemish, red eye, or tooth area in the photo above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RetouchSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(110.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onFinished,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFontFamily
        )
    }
}

@Composable
fun BackgroundAndFrameToolPanel(
    editState: EditState,
    viewModel: EditorViewModel
) {
    var subMode by remember { mutableStateOf("Bg Blur") }
    var snapshotBeforeDrag by remember { mutableStateOf<EditState?>(null) }

    val overlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateEditState {
                it.copy(selective = it.selective.copy(doubleExposureUri = uri.toString()))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Bg Blur", "Double Exposure", "Bg Color", "Borders & Frames").forEach { m ->
                FilterChip(selected = subMode == m, onClick = { subMode = m }, label = { Text(m) })
            }
        }

        when (subMode) {
            "Bg Blur" -> {
                RetouchSliderRow(
                    label = "Selective Blur",
                    value = editState.selective.backgroundBlurStrength,
                    onValueChange = { v ->
                        if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                        viewModel.updateEditState(recordUndo = false) {
                            it.copy(selective = it.selective.copy(backgroundBlurStrength = v))
                        }
                    },
                    onFinished = {
                        snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                        snapshotBeforeDrag = null
                    }
                )
                RetouchSliderRow(
                    label = "Focus Radius",
                    value = editState.selective.focusRadius,
                    onValueChange = { v ->
                        if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                        viewModel.updateEditState(recordUndo = false) {
                            it.copy(selective = it.selective.copy(focusRadius = v.coerceIn(0.1f, 0.7f)))
                        }
                    },
                    onFinished = {
                        snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                        snapshotBeforeDrag = null
                    }
                )
            }
            "Double Exposure" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = {
                        overlayPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (editState.selective.doubleExposureUri == null) "Pick Overlay Photo" else "Change Overlay")
                    }
                    if (editState.selective.doubleExposureUri != null) {
                        TextButton(onClick = {
                            viewModel.updateEditState {
                                it.copy(selective = it.selective.copy(doubleExposureUri = null))
                            }
                        }) { Text("Clear") }
                    }
                }
                if (editState.selective.doubleExposureUri != null) {
                    RetouchSliderRow(
                        label = "Blend Opacity",
                        value = editState.selective.doubleExposureOpacity,
                        onValueChange = { v ->
                            if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                            viewModel.updateEditState(recordUndo = false) {
                                it.copy(selective = it.selective.copy(doubleExposureOpacity = v))
                            }
                        },
                        onFinished = {
                            snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                            snapshotBeforeDrag = null
                        }
                    )
                }
            }
            "Bg Color" -> {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        viewModel.updateEditState {
                            it.copy(selective = it.selective.copy(bgReplaceColorArgb = null, bgReplaceStrength = 0f))
                        }
                    }) { Text("Off") }
                    PaletteColors.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    2.dp,
                                    if (editState.selective.bgReplaceColorArgb == argb) WaveCyan else Color.Gray,
                                    CircleShape
                                )
                                .clickable {
                                    viewModel.updateEditState {
                                        it.copy(
                                            selective = it.selective.copy(
                                                bgReplaceColorArgb = argb,
                                                bgReplaceStrength = if (it.selective.bgReplaceStrength < 0.2f) 0.75f else it.selective.bgReplaceStrength
                                            )
                                        )
                                    }
                                }
                        )
                    }
                }
                if (editState.selective.bgReplaceColorArgb != null) {
                    RetouchSliderRow(
                        label = "Strength",
                        value = editState.selective.bgReplaceStrength,
                        onValueChange = { v ->
                            if (snapshotBeforeDrag == null) snapshotBeforeDrag = editState
                            viewModel.updateEditState(recordUndo = false) {
                                it.copy(selective = it.selective.copy(bgReplaceStrength = v))
                            }
                        },
                        onFinished = {
                            snapshotBeforeDrag?.let { viewModel.commitUndoSnapshot(it) }
                            snapshotBeforeDrag = null
                        }
                    )
                }
            }
            "Borders & Frames" -> {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrameStyle.entries.forEach { style ->
                        FilterChip(
                            selected = editState.frame.style == style,
                            onClick = { viewModel.updateFrame(editState.frame.copy(style = style)) },
                            label = { Text(style.label) }
                        )
                    }
                }
                if (editState.frame.style != FrameStyle.NONE) {
                    RetouchSliderRow(
                        label = "Border Width",
                        value = (editState.frame.borderWidthRatio / 0.14f).coerceIn(0f, 1f),
                        onValueChange = { v ->
                            viewModel.updateFrame(
                                editState.frame.copy(borderWidthRatio = (v * 0.12f + 0.02f))
                            )
                        },
                        onFinished = {}
                    )
                }
            }
        }
    }
}

@Composable
fun TextToolPanel(
    editState: EditState,
    viewModel: EditorViewModel
) {
    var draftText by remember { mutableStateOf("") }
    var selectedFont by remember { mutableStateOf(EditorFont.OUTFIT) }
    var selectedColor by remember { mutableStateOf(0xFFFFFFFFL) }
    var selectedAlign by remember { mutableStateOf(TextAlignOption.CENTER) }
    var sizeSp by remember { mutableFloatStateOf(30f) }
    var hasPill by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                placeholder = { Text("Enter text overlay...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("text_overlay_input")
            )
            Button(
                onClick = {
                    if (draftText.isNotBlank()) {
                        viewModel.addTextOverlay(
                            TextOverlay(
                                id = System.currentTimeMillis(),
                                text = draftText.trim(),
                                font = selectedFont,
                                sizeSp = sizeSp,
                                colorArgb = selectedColor,
                                alignment = selectedAlign,
                                hasBackgroundPill = hasPill
                            )
                        )
                        draftText = ""
                    }
                },
                enabled = draftText.isNotBlank(),
                modifier = Modifier.testTag("add_text_button")
            ) {
                Text("Add")
            }
        }

        // Font selector + Align + Pill
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorFont.entries.forEach { font ->
                FilterChip(
                    selected = selectedFont == font,
                    onClick = { selectedFont = font },
                    label = { Text(font.displayName) }
                )
            }
            IconButton(onClick = { selectedAlign = TextAlignOption.LEFT }) {
                Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, contentDescription = "Align left")
            }
            IconButton(onClick = { selectedAlign = TextAlignOption.CENTER }) {
                Icon(Icons.Rounded.FormatAlignCenter, contentDescription = "Align center")
            }
            IconButton(onClick = { selectedAlign = TextAlignOption.RIGHT }) {
                Icon(Icons.AutoMirrored.Rounded.FormatAlignRight, contentDescription = "Align right")
            }
            FilterChip(
                selected = hasPill,
                onClick = { hasPill = !hasPill },
                label = { Text("Badge") }
            )
        }

        // Color swatches + Size
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaletteColors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(2.dp, if (selectedColor == c) WaveCyan else Color.Gray, CircleShape)
                            .clickable { selectedColor = c }
                    )
                }
            }
            Text("${sizeSp.roundToInt()}pt", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = sizeSp,
                onValueChange = { sizeSp = it },
                valueRange = 14f..64f,
                modifier = Modifier.width(110.dp)
            )
        }

        if (editState.textOverlays.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                editState.textOverlays.forEach { t ->
                    AssistChip(
                        onClick = { viewModel.removeTextOverlay(t.id) },
                        label = { Text("${t.text.take(12)} ×") }
                    )
                }
            }
        }
    }
}

@Composable
fun StickersToolPanel(
    editState: EditState,
    viewModel: EditorViewModel
) {
    var scale by remember { mutableFloatStateOf(1.1f) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StickerCatalog) { glyph ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.addSticker(
                                StickerOverlay(
                                    id = System.currentTimeMillis(),
                                    glyph = glyph,
                                    scale = scale
                                )
                            )
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(glyph, fontSize = 24.sp)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sticker Size", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = scale,
                onValueChange = { scale = it },
                valueRange = 0.5f..2.4f,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            )
            if (editState.stickerOverlays.isNotEmpty()) {
                TextButton(onClick = {
                    editState.stickerOverlays.lastOrNull()?.let { viewModel.removeSticker(it.id) }
                }) {
                    Text("Remove Last")
                }
            }
        }
    }
}

@Composable
fun DrawToolPanel(
    brushColor: Long,
    onColorChange: (Long) -> Unit,
    brushWidth: Float,
    onWidthChange: (Float) -> Unit,
    brushStyle: BrushStyle,
    onStyleChange: (BrushStyle) -> Unit,
    strokeCount: Int,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BrushStyle.entries.forEach { st ->
                    FilterChip(
                        selected = brushStyle == st,
                        onClick = { onStyleChange(st) },
                        label = { Text(st.label) }
                    )
                }
            }
            Row {
                IconButton(onClick = onUndoStroke, enabled = strokeCount > 0) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke")
                }
                IconButton(onClick = onClearStrokes, enabled = strokeCount > 0) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear drawing")
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaletteColors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(2.5.dp, if (brushColor == c) WaveCyan else Color.Gray, CircleShape)
                            .clickable { onColorChange(c) }
                    )
                }
            }
            Slider(
                value = brushWidth,
                onValueChange = onWidthChange,
                valueRange = 0.005f..0.045f,
                modifier = Modifier.width(120.dp)
            )
        }
    }
}

@Composable
fun MoreToolsPanel(
    editState: EditState,
    viewModel: EditorViewModel
) {
    var mode by remember { mutableStateOf("Shapes") }
    var shapeColor by remember { mutableStateOf(0xFF38C9E7L) }
    var filled by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = mode == "Shapes", onClick = { mode = "Shapes" }, label = { Text("Shapes") })
            FilterChip(selected = mode == "Watermark", onClick = { mode = "Watermark" }, label = { Text("Watermark") })
        }

        if (mode == "Shapes") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = filled, onClick = { filled = !filled }, label = { Text("Filled") })
                ShapeType.entries.forEach { type ->
                    AssistChip(
                        onClick = {
                            viewModel.addShape(
                                ShapeOverlay(
                                    id = System.currentTimeMillis(),
                                    type = type,
                                    colorArgb = shapeColor,
                                    filled = filled
                                )
                            )
                        },
                        label = { Text(type.label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaletteColors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(2.dp, if (shapeColor == c) WaveCyan else Color.Gray, CircleShape)
                                .clickable { shapeColor = c }
                        )
                    }
                }
                if (editState.shapeOverlays.isNotEmpty()) {
                    TextButton(onClick = {
                        editState.shapeOverlays.lastOrNull()?.let { viewModel.removeShape(it.id) }
                    }) {
                        Text("Remove Shape")
                    }
                }
            }
        } else {
            val wm = editState.watermark
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Enable Watermark", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = wm.enabled,
                    onCheckedChange = { viewModel.updateWatermark(wm.copy(enabled = it)) }
                )
            }
            if (wm.enabled) {
                OutlinedTextField(
                    value = wm.text,
                    onValueChange = { viewModel.updateWatermark(wm.copy(text = it)) },
                    label = { Text("Watermark text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WatermarkPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = wm.position == pos,
                            onClick = { viewModel.updateWatermark(wm.copy(position = pos)) },
                            label = { Text(pos.label) }
                        )
                    }
                }
            }
        }
    }
}
