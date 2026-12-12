package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.prefs.CameraFlashPreference
import com.example.data.prefs.ExportFormat
import com.example.data.prefs.ExportQuality
import com.example.data.prefs.ExportResolution
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.imaging.MemoryManager
import com.example.ui.components.WaveLogoMark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OceanTeal
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StorageStats
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    storageStats: StorageStats,
    mainViewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showFolderDialog by remember { mutableStateOf(false) }
    var folderInput by remember(preferences.defaultSaveFolder) { mutableStateOf(preferences.defaultSaveFolder) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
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
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 1. Appearance / App Theme
                item {
                    SettingsSectionCard(title = "Appearance", icon = Icons.Rounded.Palette) {
                        Text("App Theme", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.themeMode == mode,
                                    onClick = { mainViewModel.setThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // 2. Export & Save Defaults
                item {
                    SettingsSectionCard(title = "Export & Save Defaults", icon = Icons.Rounded.Save) {
                        Text("Default Image Format", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExportFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = preferences.defaultFormat == fmt,
                                    onClick = { mainViewModel.setDefaultFormat(fmt) },
                                    label = { Text(fmt.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Default Image Quality", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExportQuality.entries.forEach { q ->
                                FilterChip(
                                    selected = preferences.defaultQuality == q,
                                    onClick = { mainViewModel.setDefaultQuality(q) },
                                    label = { Text(q.label.substringBefore(" ")) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Default Export Resolution", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExportResolution.entries.filter { it != ExportResolution.CUSTOM }.forEach { res ->
                                FilterChip(
                                    selected = preferences.defaultResolution == res,
                                    onClick = { mainViewModel.setDefaultResolution(res) },
                                    label = { Text(res.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showFolderDialog = true }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = OceanTeal)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Default Save Location", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = preferences.defaultSaveFolder,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(onClick = { showFolderDialog = true }) { Text("Change") }
                        }
                    }
                }

                // 3. Camera Settings
                item {
                    SettingsSectionCard(title = "Camera Settings", icon = Icons.Rounded.CameraAlt) {
                        SettingsSwitchRow(
                            title = "Mirror Front Selfie",
                            subtitle = "Save natural mirrored orientation for selfies",
                            checked = preferences.cameraMirrorSelfie,
                            onCheckedChange = { mainViewModel.setCameraMirrorSelfie(it) }
                        )
                        SettingsSwitchRow(
                            title = "Show Rule-of-Thirds Grid",
                            subtitle = "Display composition guidelines in viewfinder",
                            checked = preferences.cameraGridLines,
                            onCheckedChange = { mainViewModel.setCameraGridLines(it) }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Default Camera Timer", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 3, 5, 10).forEach { sec ->
                                FilterChip(
                                    selected = preferences.cameraTimerSeconds == sec,
                                    onClick = { mainViewModel.setCameraTimerSeconds(sec) },
                                    label = { Text(if (sec == 0) "Off" else "${sec}s") }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Default Flash Mode", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CameraFlashPreference.entries.forEach { fl ->
                                FilterChip(
                                    selected = preferences.cameraFlash == fl,
                                    onClick = { mainViewModel.setCameraFlash(fl) },
                                    label = { Text(fl.label) }
                                )
                            }
                        }
                    }
                }

                // 4. AI Editing Preferences
                item {
                    SettingsSectionCard(title = "AI Editing Preferences", icon = Icons.Rounded.AutoAwesome) {
                        SettingsSwitchRow(
                            title = "Confirm Before Sending Photo",
                            subtitle = "Ask permission before sending a compressed preview to Gemini AI",
                            checked = preferences.aiConfirmUpload,
                            onCheckedChange = { mainViewModel.setAiConfirmUpload(it) }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("AI Detail Target", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1K", "2K").forEach { res ->
                                FilterChip(
                                    selected = preferences.aiOutputResolution == res,
                                    onClick = { mainViewModel.setAiOutputResolution(res) },
                                    label = { Text(if (res == "1K") "1K (Fast)" else "2K (High Detail)") }
                                )
                            }
                        }
                    }
                }

                // 5. Storage & Low-RAM Optimization
                item {
                    SettingsSectionCard(title = "Storage & Performance", icon = Icons.Rounded.Memory) {
                        SettingsSwitchRow(
                            title = "Low-RAM Optimization (2–4 GB)",
                            subtitle = "Adaptive preview downsampling (${storageStats.totalRamMb} MB device RAM)",
                            checked = preferences.lowMemoryOptimization,
                            onCheckedChange = { mainViewModel.setLowMemoryOptimization(it) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Projects & Thumbnails", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = MemoryManager.formatBytes(storageStats.projectsBytes),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Temporary Cache", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = MemoryManager.formatBytes(storageStats.cacheBytes),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                mainViewModel.clearTempCache { cleared ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Cleared ${MemoryManager.formatBytes(cleared)} of temporary cache"
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_clear_cache_button")
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Clear Temporary Cache")
                        }
                    }
                }

                // 6. Legal, Support & App Info
                item {
                    SettingsSectionCard(title = "Wave Photo Info & Support", icon = Icons.Rounded.Info) {
                        SettingsActionRow(
                            icon = Icons.Rounded.PrivacyTip,
                            title = "Privacy Policy",
                            onClick = {
                                infoDialogTitle = "Wave Photo Privacy Policy"
                                infoDialogBody =
                                    "Wave Photo accesses only the photos you explicitly select via the Android Photo Picker or system file browser. Camera permission is requested strictly when you open the in-app camera.\n\nPhotos are processed locally on your device unless you actively tap Generate in the AI Photo Editor. When using AI tools, a compressed preview is transmitted over HTTPS via Firebase AI Logic exclusively to perform your requested edit and is never retained on our servers."
                            }
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Description,
                            title = "Terms & Conditions",
                            onClick = {
                                infoDialogTitle = "Terms & Conditions"
                                infoDialogBody =
                                    "Wave Photo is developed by Chameera Dinesh (Waves IT). You retain full ownership of all photographs you import, edit, and export. Ensure you have permission to edit photos containing other individuals and use AI photo generation responsibly."
                            }
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Info,
                            title = "About Wave Photo",
                            subtitle = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            onClick = {
                                infoDialogTitle = "About Wave Photo"
                                infoDialogBody =
                                    "Wave Photo v${BuildConfig.VERSION_NAME}\n\nA fast, lightweight creative studio built for beginners and professionals alike—featuring 20 filters, 19 tonal adjustments, CameraX capture, collage maker, and Gemini AI photo editing.\n\nPowered by Waves IT\nDeveloper: Chameera Dinesh"
                            }
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.StarRate,
                            title = "Rate the App",
                            onClick = {
                                val pkg = context.packageName
                                val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                                runCatching { context.startActivity(marketIntent) }
                                    .onFailure {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Thank you for supporting Wave Photo!")
                                        }
                                    }
                            }
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Share,
                            title = "Share Wave Photo",
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Check out Wave Photo — fast studio & AI photo editor powered by Waves IT!"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Wave Photo"))
                            }
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Email,
                            title = "Contact Developer",
                            subtitle = stringResource(R.string.developer_email),
                            onClick = {
                                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:chameeragamage2020@gmail.com")
                                    putExtra(Intent.EXTRA_SUBJECT, "Wave Photo Feedback")
                                }
                                runCatching { context.startActivity(emailIntent) }
                                    .onFailure {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Email: chameeragamage2020@gmail.com")
                                        }
                                    }
                            }
                        )
                    }
                }

                // Required Waves IT Footer
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        WaveLogoMark(size = 38.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.brand_powered_by),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.brand_developer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Wave Photo v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("Default Save Folder") },
            text = {
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    label = { Text("Relative Pictures folder") },
                    placeholder = { Text("Pictures/WavePhoto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (folderInput.isNotBlank()) {
                        mainViewModel.setDefaultSaveFolder(folderInput.trim())
                    }
                    showFolderDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(infoDialogTitle!!) },
            text = { Text(infoDialogBody) },
            confirmButton = {
                Button(onClick = { infoDialogTitle = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = OceanTeal, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
