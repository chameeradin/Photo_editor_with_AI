package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.prefs.ThemeMode
import com.example.ui.components.PhotoSourcePickerDialog
import com.example.ui.screens.AiEditorScreen
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.CollageScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.WavePhotoTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

object WaveRoutes {
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val AI_STUDIO = "ai_studio"
    const val SETTINGS = "settings"
    const val CAMERA = "camera"
    const val COLLAGE = "collage"
    const val EDITOR = "editor"

    fun editorRoute(sourcePath: String?, projectId: Long? = null): String {
        val encodedSrc = Uri.encode(sourcePath.orEmpty())
        val pid = projectId ?: -1L
        return "$EDITOR?src=$encodedSrc&pid=$pid"
    }

    fun aiStudioRoute(sourcePath: String? = null): String {
        val encodedSrc = Uri.encode(sourcePath.orEmpty())
        return "$AI_STUDIO?src=$encodedSrc"
    }
}

private enum class TopNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(WaveRoutes.HOME, "Studio", Icons.Rounded.Home),
    PROJECTS(WaveRoutes.PROJECTS, "Projects", Icons.Rounded.Collections),
    AI_STUDIO(WaveRoutes.AI_STUDIO, "AI Studio", Icons.Rounded.AutoAwesome),
    SETTINGS(WaveRoutes.SETTINGS, "Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            WavePhotoApp()
        }
    }
}

private enum class PickerPurpose {
    EDITOR,
    AI_STUDIO
}

@Composable
fun WavePhotoApp(mainViewModel: MainViewModel = viewModel()) {
    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val allProjects by mainViewModel.allProjects.collectAsStateWithLifecycle()
    val exportHistory by mainViewModel.exportHistory.collectAsStateWithLifecycle()
    val storageStats by mainViewModel.storageStats.collectAsStateWithLifecycle()

    val isDarkTheme = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    WavePhotoTheme(darkTheme = isDarkTheme) {
        val navController = rememberNavController()
        val scope = rememberCoroutineScope()
        val navBackStack by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStack?.destination?.route.orEmpty()

        var showSourcePicker by remember { mutableStateOf(false) }
        var pickerPurpose by remember { mutableStateOf(PickerPurpose.EDITOR) }
        var cameraDestinationPurpose by remember { mutableStateOf(PickerPurpose.EDITOR) }

        fun handlePickedUri(uri: Uri) {
            scope.launch {
                val persistedPath = mainViewModel.importUriToPrivateCopy(uri)
                when (pickerPurpose) {
                    PickerPurpose.EDITOR -> navController.navigate(WaveRoutes.editorRoute(persistedPath))
                    PickerPurpose.AI_STUDIO -> navController.navigate(WaveRoutes.aiStudioRoute(persistedPath)) {
                        launchSingleTop = true
                    }
                }
            }
        }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) handlePickedUri(uri)
        }

        val fileBrowserLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) handlePickedUri(uri)
        }

        val isTopLevelRoute = currentRoute == WaveRoutes.HOME ||
            currentRoute == WaveRoutes.PROJECTS ||
            currentRoute.startsWith(WaveRoutes.AI_STUDIO) ||
            currentRoute == WaveRoutes.SETTINGS

        Surface(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    bottomBar = {
                        if (isTopLevelRoute && !useNavRail) {
                            NavigationBar {
                                TopNavTab.entries.forEach { tab ->
                                    val selected = if (tab == TopNavTab.AI_STUDIO) {
                                        currentRoute.startsWith(WaveRoutes.AI_STUDIO)
                                    } else {
                                        currentRoute == tab.route
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            val target = if (tab == TopNavTab.AI_STUDIO) {
                                                WaveRoutes.aiStudioRoute()
                                            } else tab.route
                                            navController.navigate(target) {
                                                popUpTo(WaveRoutes.HOME) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        if (isTopLevelRoute && useNavRail) {
                            NavigationRail {
                                TopNavTab.entries.forEach { tab ->
                                    val selected = if (tab == TopNavTab.AI_STUDIO) {
                                        currentRoute.startsWith(WaveRoutes.AI_STUDIO)
                                    } else {
                                        currentRoute == tab.route
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            val target = if (tab == TopNavTab.AI_STUDIO) {
                                                WaveRoutes.aiStudioRoute()
                                            } else tab.route
                                            navController.navigate(target) {
                                                popUpTo(WaveRoutes.HOME) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = WaveRoutes.HOME,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(WaveRoutes.HOME) {
                                HomeScreen(
                                    recentProjects = allProjects,
                                    creations = exportHistory,
                                    onEditPhotoClick = {
                                        pickerPurpose = PickerPurpose.EDITOR
                                        showSourcePicker = true
                                    },
                                    onBrowseFilesClick = {
                                        pickerPurpose = PickerPurpose.EDITOR
                                        fileBrowserLauncher.launch(arrayOf("image/*"))
                                    },
                                    onOpenCameraClick = {
                                        cameraDestinationPurpose = PickerPurpose.EDITOR
                                        navController.navigate(WaveRoutes.CAMERA)
                                    },
                                    onOpenAiEditorClick = {
                                        navController.navigate(WaveRoutes.aiStudioRoute()) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenCollageClick = {
                                        navController.navigate(WaveRoutes.COLLAGE)
                                    },
                                    onOpenProjectsClick = {
                                        navController.navigate(WaveRoutes.PROJECTS) {
                                            popUpTo(WaveRoutes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenSettingsClick = {
                                        navController.navigate(WaveRoutes.SETTINGS) {
                                            popUpTo(WaveRoutes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenProject = { project ->
                                        navController.navigate(WaveRoutes.editorRoute(project.sourceUri, project.id))
                                    }
                                )
                            }

                            composable(WaveRoutes.PROJECTS) {
                                ProjectsScreen(
                                    allProjects = allProjects,
                                    exportHistory = exportHistory,
                                    onOpenProject = { project ->
                                        navController.navigate(WaveRoutes.editorRoute(project.sourceUri, project.id))
                                    },
                                    onRenameProject = { id, newName ->
                                        mainViewModel.renameProject(id, newName)
                                    },
                                    onDeleteProject = { project ->
                                        mainViewModel.deleteProject(project)
                                    },
                                    onDeleteExportRecord = { id ->
                                        mainViewModel.deleteExportRecord(id)
                                    },
                                    onStartNewEdit = {
                                        pickerPurpose = PickerPurpose.EDITOR
                                        showSourcePicker = true
                                    }
                                )
                            }

                            composable(
                                route = "${WaveRoutes.AI_STUDIO}?src={src}",
                                arguments = listOf(
                                    navArgument("src") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val src = entry.arguments?.getString("src")?.takeIf { it.isNotBlank() }
                                AiEditorScreen(
                                    initialSourcePath = src,
                                    confirmBeforeUpload = prefs.aiConfirmUpload,
                                    onBack = { navController.popBackStack() },
                                    onRequestPhotoSource = {
                                        pickerPurpose = PickerPurpose.AI_STUDIO
                                        showSourcePicker = true
                                    },
                                    onOpenInFullEditor = { sourcePath, projectId ->
                                        navController.navigate(WaveRoutes.editorRoute(sourcePath, projectId))
                                    }
                                )
                            }

                            composable(WaveRoutes.SETTINGS) {
                                SettingsScreen(
                                    preferences = prefs,
                                    storageStats = storageStats,
                                    mainViewModel = mainViewModel
                                )
                            }

                            composable(WaveRoutes.CAMERA) {
                                CameraScreen(
                                    initialMirrorSelfie = prefs.cameraMirrorSelfie,
                                    initialGridLines = prefs.cameraGridLines,
                                    initialTimerSeconds = prefs.cameraTimerSeconds,
                                    initialFlash = prefs.cameraFlash,
                                    onBack = { navController.popBackStack() },
                                    onUseInEditor = { path ->
                                        navController.popBackStack()
                                        navController.navigate(WaveRoutes.editorRoute(path))
                                    },
                                    onUseInAiEditor = { path ->
                                        navController.popBackStack()
                                        navController.navigate(WaveRoutes.aiStudioRoute(path))
                                    }
                                )
                            }

                            composable(WaveRoutes.COLLAGE) {
                                CollageScreen(
                                    preferences = prefs,
                                    onBack = { navController.popBackStack() },
                                    onOpenInEditor = { path ->
                                        navController.navigate(WaveRoutes.editorRoute(path))
                                    }
                                )
                            }

                            composable(
                                route = "${WaveRoutes.EDITOR}?src={src}&pid={pid}",
                                arguments = listOf(
                                    navArgument("src") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("pid") {
                                        type = NavType.LongType
                                        defaultValue = -1L
                                    }
                                )
                            ) { entry ->
                                val src = entry.arguments?.getString("src")?.takeIf { it.isNotBlank() }
                                val pid = entry.arguments?.getLong("pid")?.takeIf { it > 0L }
                                EditorScreen(
                                    sourceUriOrPath = src,
                                    projectId = pid,
                                    preferences = prefs,
                                    onBack = { navController.popBackStack() },
                                    onOpenFullAiStudio = { currentSrc ->
                                        navController.navigate(WaveRoutes.aiStudioRoute(currentSrc))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showSourcePicker) {
            PhotoSourcePickerDialog(
                onDismiss = { showSourcePicker = false },
                onPickPhotoPicker = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onBrowseFiles = {
                    fileBrowserLauncher.launch(arrayOf("image/*"))
                },
                onOpenCamera = {
                    cameraDestinationPurpose = pickerPurpose
                    navController.navigate(WaveRoutes.CAMERA)
                }
            )
        }
    }
}
