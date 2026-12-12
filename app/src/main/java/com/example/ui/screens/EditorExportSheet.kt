package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ExportFormat
import com.example.data.prefs.ExportQuality
import com.example.data.prefs.ExportResolution
import com.example.data.prefs.UserPreferences
import com.example.imaging.ExportConfig
import com.example.imaging.ImageBounds
import com.example.imaging.MemoryManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OceanTeal
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorExportSheet(
    projectName: String,
    sourceBounds: ImageBounds?,
    preferences: UserPreferences,
    isExporting: Boolean,
    estimatedSizeBytes: Long?,
    onEstimateSize: (ExportFormat, Int) -> Unit,
    onDismiss: () -> Unit,
    onSaveToGallery: (ExportConfig) -> Unit,
    onSaveToCustomUri: (android.net.Uri, ExportConfig) -> Unit,
    onShare: (ExportConfig) -> Unit,
    onCopyToClipboard: (ExportConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var fileName by remember { mutableStateOf(projectName.ifBlank { "WavePhoto_${System.currentTimeMillis() / 1000}" }) }
    var format by remember { mutableStateOf(preferences.defaultFormat) }
    var qualityPreset by remember { mutableStateOf(preferences.defaultQuality) }
    var qualityPercent by remember { mutableFloatStateOf(preferences.defaultQuality.percent.toFloat()) }
    var resolution by remember { mutableStateOf(preferences.defaultResolution) }
    var customWidthText by remember { mutableStateOf((sourceBounds?.width ?: 1920).toString()) }
    var customHeightText by remember { mutableStateOf((sourceBounds?.height ?: 1080).toString()) }

    val customFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(format.mimeType)
    ) { uri ->
        if (uri != null) {
            onSaveToCustomUri(
                uri,
                ExportConfig(
                    fileName = fileName,
                    format = format,
                    qualityPercent = qualityPercent.roundToInt(),
                    resolution = resolution,
                    customWidth = customWidthText.toIntOrNull(),
                    customHeight = customHeightText.toIntOrNull(),
                    folderPath = preferences.defaultSaveFolder
                )
            )
        }
    }

    LaunchedEffect(format, qualityPercent) {
        onEstimateSize(format, qualityPercent.roundToInt())
    }

    val currentConfig = ExportConfig(
        fileName = fileName,
        format = format,
        qualityPercent = qualityPercent.roundToInt(),
        resolution = resolution,
        customWidth = customWidthText.toIntOrNull(),
        customHeight = customHeightText.toIntOrNull(),
        folderPath = preferences.defaultSaveFolder
    )

    val sourceLongest = sourceBounds?.let { max(it.width, it.height) } ?: 0
    val supports4K = sourceLongest >= 3200

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Export & Save",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Folder: ${preferences.defaultSaveFolder}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (estimatedSizeBytes != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "~${MemoryManager.formatBytes(estimatedSizeBytes)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("Filename") },
                singleLine = true,
                suffix = { Text(".${format.extension}") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_filename_input")
            )

            // Format Selection
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Format", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt.label) },
                            modifier = Modifier.testTag("export_format_${fmt.extension}")
                        )
                    }
                }
            }

            // Quality Presets + Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Quality", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = if (format == ExportFormat.PNG) "Lossless" else "${qualityPercent.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportQuality.entries.forEach { q ->
                        FilterChip(
                            selected = qualityPreset == q,
                            onClick = {
                                qualityPreset = q
                                qualityPercent = q.percent.toFloat()
                            },
                            label = { Text(q.label.substringBefore(" ")) }
                        )
                    }
                }
                if (format != ExportFormat.PNG) {
                    Slider(
                        value = qualityPercent,
                        onValueChange = { qualityPercent = it },
                        valueRange = 20f..100f,
                        modifier = Modifier.testTag("export_quality_slider")
                    )
                }
            }

            // Resolution Selection
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Resolution", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportResolution.entries.forEach { res ->
                        val enabled = res != ExportResolution.RES_4K || supports4K || sourceBounds == null
                        FilterChip(
                            selected = resolution == res,
                            enabled = enabled,
                            onClick = { resolution = res },
                            label = { Text(res.label) },
                            modifier = Modifier.testTag("export_res_${res.name.lowercase()}")
                        )
                    }
                }
                if (!supports4K && sourceBounds != null) {
                    Text(
                        text = "Source is ${sourceBounds.width}×${sourceBounds.height}; 4K is shown when source supports ≥3200px without artificial upscaling.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (resolution == ExportResolution.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customWidthText,
                            onValueChange = { customWidthText = it.filter(Char::isDigit) },
                            label = { Text("Width (px)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customHeightText,
                            onValueChange = { customHeightText = it.filter(Char::isDigit) },
                            label = { Text("Height (px)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (isExporting) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Rendering & exporting photo...")
                }
            } else {
                // Action Buttons
                Button(
                    onClick = { onSaveToGallery(currentConfig) },
                    colors = ButtonDefaults.buttonColors(containerColor = OceanTeal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_save_gallery_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save to Gallery", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { customFolderLauncher.launch("${fileName}.${format.extension}") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_pick_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save As")
                    }
                    OutlinedButton(
                        onClick = { onShare(currentConfig) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                    OutlinedButton(
                        onClick = { onCopyToClipboard(currentConfig) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_copy_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
