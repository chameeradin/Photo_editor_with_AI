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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ExportFormat
import com.example.data.prefs.ExportResolution
import com.example.data.prefs.UserPreferences
import com.example.imaging.CollageAspect
import com.example.imaging.CollageLayout
import com.example.imaging.CollageRenderer
import com.example.imaging.ExportConfig
import com.example.imaging.MemoryManager
import com.example.imaging.PhotoExporter
import com.example.ui.theme.DeepOceanBlue
import com.example.ui.theme.OceanTeal
import com.example.ui.theme.WaveCyan
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

private val CollageBgColors = listOf(
    0xFFFFFFFF.toInt(),
    0xFF101820.toInt(),
    0xFF123B5D.toInt(),
    0xFF00A6A6.toInt(),
    0xFFF5F8FC.toInt()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollageScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenInEditor: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedLayout by remember { mutableStateOf(CollageLayout.FOUR_GRID) }
    var selectedAspect by remember { mutableStateOf(CollageAspect.SQUARE) }
    var spacingRatio by remember { mutableFloatStateOf(0.025f) }
    var cornerRatio by remember { mutableFloatStateOf(0.025f) }
    var bgColor by remember { mutableIntStateOf(0xFFFFFFFF.toInt()) }
    val slotUris = remember { mutableStateListOf<String?>(null, null, null, null, null, null) }
    var activeSlotIndex by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && activeSlotIndex in slotUris.indices) {
            slotUris[activeSlotIndex] = uri.toString()
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        uris.forEachIndexed { idx, uri ->
            if (idx < slotUris.size) {
                slotUris[idx] = uri.toString()
            }
        }
    }

    val snapshotList = slotUris.toList()
    LaunchedEffect(selectedLayout, selectedAspect, spacingRatio, cornerRatio, bgColor, snapshotList) {
        isRendering = true
        val mem = MemoryManager.getMemoryProfile(context, preferences.lowMemoryOptimization)
        val bmp = CollageRenderer.renderCollage(
            context = context,
            layout = selectedLayout,
            aspect = selectedAspect,
            photoUris = snapshotList,
            spacingRatio = spacingRatio,
            cornerRadiusRatio = cornerRatio,
            backgroundColorArgb = bgColor,
            maxEdgePx = mem.maxPreviewEdgePx
        )
        val old = renderedBitmap
        renderedBitmap = bmp
        if (old != null && !old.isRecycled) old.recycle()
        isRendering = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Collage Maker", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("collage_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            multiPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("collage_pick_multiple_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Select multiple photos")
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
            // Collage Preview Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = renderedBitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Collage preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (isRendering) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }

            // Slot Selector Row
            Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until selectedLayout.slotCount) {
                            val hasPhoto = !slotUris[i].isNullOrBlank()
                            FilterChip(
                                selected = hasPhoto,
                                onClick = {
                                    activeSlotIndex = i
                                    singlePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(if (hasPhoto) "Slot ${i + 1} ✓" else "Add #${i + 1}") },
                                modifier = Modifier.testTag("collage_slot_$i")
                            )
                        }
                    }

                    // Layouts
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CollageLayout.entries.forEach { layout ->
                            FilterChip(
                                selected = selectedLayout == layout,
                                onClick = { selectedLayout = layout },
                                label = { Text(layout.title) }
                            )
                        }
                    }

                    // Aspect + Colors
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
                            CollageAspect.entries.forEach { aspect ->
                                FilterChip(
                                    selected = selectedAspect == aspect,
                                    onClick = { selectedAspect = aspect },
                                    label = { Text(aspect.label) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CollageBgColors.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .border(2.dp, if (bgColor == c) WaveCyan else Color.Gray, CircleShape)
                                        .clickable { bgColor = c }
                                )
                            }
                        }
                    }

                    // Spacing & Radius Sliders
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gap", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = spacingRatio,
                                onValueChange = { spacingRatio = it },
                                valueRange = 0f..0.06f
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Corners", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = cornerRatio,
                                onValueChange = { cornerRatio = it },
                                valueRange = 0f..0.07f
                            )
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val mem = MemoryManager.getMemoryProfile(context, preferences.lowMemoryOptimization)
                                    val highRes = CollageRenderer.renderCollage(
                                        context, selectedLayout, selectedAspect, slotUris.toList(),
                                        spacingRatio, cornerRatio, bgColor, mem.maxCollageEdgePx
                                    )
                                    val dir = File(context.filesDir, "projects_media").apply { mkdirs() }
                                    val outFile = File(dir, "collage_${System.currentTimeMillis()}.jpg")
                                    FileOutputStream(outFile).use { out ->
                                        highRes.compress(Bitmap.CompressFormat.JPEG, 95, out)
                                    }
                                    highRes.recycle()
                                    onOpenInEditor(outFile.absolutePath)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Further")
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    val mem = MemoryManager.getMemoryProfile(context, preferences.lowMemoryOptimization)
                                    val highRes = CollageRenderer.renderCollage(
                                        context, selectedLayout, selectedAspect, slotUris.toList(),
                                        spacingRatio, cornerRatio, bgColor, mem.maxCollageEdgePx
                                    )
                                    val res = PhotoExporter.saveToGallery(
                                        context,
                                        highRes,
                                        ExportConfig(
                                            fileName = "WaveCollage_${System.currentTimeMillis()}",
                                            format = ExportFormat.JPEG,
                                            qualityPercent = 94,
                                            resolution = ExportResolution.ORIGINAL,
                                            folderPath = preferences.defaultSaveFolder
                                        )
                                    )
                                    highRes.recycle()
                                    snackbarHostState.showSnackbar("Saved ${res.displayName} to Gallery")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OceanTeal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("collage_save_button")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Collage", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
