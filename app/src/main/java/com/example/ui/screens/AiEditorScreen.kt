package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ai.AiPromptCatalog
import com.example.ai.AiToolPreset
import com.example.ui.components.BeforeAfterComparisonView
import com.example.ui.theme.DeepOceanBlue
import com.example.ui.theme.OceanTeal
import com.example.ui.theme.WaveCyan
import com.example.viewmodel.AiStudioStatus
import com.example.viewmodel.AiStudioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiEditorScreen(
    initialSourcePath: String?,
    confirmBeforeUpload: Boolean,
    onBack: () -> Unit,
    onRequestPhotoSource: () -> Unit,
    onOpenInFullEditor: (String, Long?) -> Unit,
    aiViewModel: AiStudioViewModel = viewModel()
) {
    LaunchedEffect(initialSourcePath) {
        if (!initialSourcePath.isNullOrBlank()) {
            aiViewModel.setSourcePhoto(initialSourcePath)
        }
    }

    val sourceBitmap by aiViewModel.sourceBitmap.collectAsStateWithLifecycle()
    val promptText by aiViewModel.promptText.collectAsStateWithLifecycle()
    val selectedTool by aiViewModel.selectedTool.collectAsStateWithLifecycle()
    val status by aiViewModel.status.collectAsStateWithLifecycle()
    val savedMsg by aiViewModel.savedMessage.collectAsStateWithLifecycle()

    var extraDetail by remember { mutableStateOf("") }
    var showPrivacyConfirmDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(savedMsg) {
        savedMsg?.let {
            snackbarHostState.showSnackbar(it)
            aiViewModel.clearSavedMessage()
        }
    }

    fun startGeneration() {
        if (confirmBeforeUpload) {
            showPrivacyConfirmDialog = true
        } else {
            aiViewModel.generate(extraDetail)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = OceanTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("AI Photo Editor", fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ai_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = onRequestPhotoSource,
                        modifier = Modifier.testTag("ai_change_photo_button")
                    ) {
                        Text(if (sourceBitmap == null) "Select Photo" else "Change Photo")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Image Canvas / Before-After Preview
                item {
                    when (val st = status) {
                        is AiStudioStatus.ResultReady -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                BeforeAfterComparisonView(
                                    beforeBitmap = st.before,
                                    afterBitmap = st.after,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(310.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { aiViewModel.cancelGeneration() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ai_cancel_result_button")
                                    ) {
                                        Text("Cancel")
                                    }
                                    OutlinedButton(
                                        onClick = { aiViewModel.generate(extraDetail) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ai_retry_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Retry")
                                    }
                                    Button(
                                        onClick = { aiViewModel.saveAiResultToGallery() },
                                        colors = ButtonDefaults.buttonColors(containerColor = OceanTeal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ai_save_button")
                                    ) {
                                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Save")
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { aiViewModel.shareAiResult() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                    Button(
                                        onClick = {
                                            aiViewModel.acceptAndContinueEditing { src, pid ->
                                                onOpenInFullEditor(src, pid)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepOceanBlue),
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .testTag("ai_continue_editing_button")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Accept & Edit More")
                                    }
                                }
                            }
                        }

                        is AiStudioStatus.Generating -> {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(color = OceanTeal, modifier = Modifier.size(44.dp))
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        text = "Applying Gemini AI Edit...",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "High-detail image synthesis usually takes 20–60 seconds.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    OutlinedButton(
                                        onClick = { aiViewModel.cancelGeneration() },
                                        modifier = Modifier.testTag("ai_cancel_loading_button")
                                    ) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Cancel Generation")
                                    }
                                }
                            }
                        }

                        else -> {
                            val bmp = sourceBitmap
                            if (bmp != null && !bmp.isRecycled) {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(250.dp)
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Selected photo for AI editing",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.9f))
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable(onClick = onRequestPhotoSource)
                                        .testTag("ai_pick_photo_box")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = "Select Photo",
                                            tint = OceanTeal,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = "Tap to Select or Capture a Photo",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Original photo is always preserved safely",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Error Banner (transparent real error feedback)
                if (status is AiStudioStatus.Error) {
                    item {
                        val err = status as AiStudioStatus.Error
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = err.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                // Text-to-Photo Prompt Box + Generate CTA
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Describe Your Edit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { aiViewModel.updatePrompt(it) },
                            placeholder = {
                                Text("e.g., Change the background to a beautiful sunset beach...")
                            },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_prompt_input")
                        )

                        if (selectedTool?.needsDetailInput == true) {
                            OutlinedTextField(
                                value = extraDetail,
                                onValueChange = { extraDetail = it },
                                label = { Text("Specific details") },
                                placeholder = { Text(selectedTool?.detailHint.orEmpty()) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Button(
                            onClick = { startGeneration() },
                            enabled = sourceBitmap != null && promptText.isNotBlank() && status !is AiStudioStatus.Generating,
                            colors = ButtonDefaults.buttonColors(containerColor = OceanTeal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("ai_generate_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate AI Edit", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 13 AI Tools Carousel
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "AI Editing Controls (13 Tools)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AiToolPreset.entries) { tool ->
                                val isSelected = selectedTool == tool
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier
                                        .width(168.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { aiViewModel.selectTool(tool) }
                                        .testTag("ai_tool_${tool.name.lowercase()}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = tool.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = tool.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 12 Prompt Examples
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Prompt Inspiration",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AiPromptCatalog.examples) { example ->
                                AssistChip(
                                    onClick = { aiViewModel.updatePrompt(example) },
                                    label = { Text(example) }
                                )
                            }
                        }
                    }
                }

                // Privacy Notice
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.ai_privacy_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyConfirmDialog = false },
            title = { Text("Send Photo to Gemini AI?") },
            text = {
                Text(stringResource(R.string.ai_privacy_notice))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPrivacyConfirmDialog = false
                        aiViewModel.generate(extraDetail)
                    }
                ) {
                    Text("Continue & Generate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
