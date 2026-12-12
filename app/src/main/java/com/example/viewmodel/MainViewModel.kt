package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ProjectRepository
import com.example.data.db.ExportRecordEntity
import com.example.data.db.ProjectEntity
import com.example.data.db.WaveDatabase
import com.example.data.prefs.CameraFlashPreference
import com.example.data.prefs.ExportFormat
import com.example.data.prefs.ExportQuality
import com.example.data.prefs.ExportResolution
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.imaging.MemoryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StorageStats(
    val cacheBytes: Long = 0L,
    val projectsBytes: Long = 0L,
    val totalRamMb: Long = 0L,
    val isLowRamMode: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = UserPreferencesRepository(application)
    private val db = WaveDatabase.getInstance(application)
    val projectRepo = ProjectRepository(application, db.waveDao())

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    val allProjects: StateFlow<List<ProjectEntity>> = projectRepo.allProjects.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val exportHistory: StateFlow<List<ExportRecordEntity>> = projectRepo.exportHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val mem = MemoryManager.getMemoryProfile(ctx, preferences.value.lowMemoryOptimization)
            _storageStats.value = StorageStats(
                cacheBytes = MemoryManager.calculateDirectorySizeBytes(ctx.cacheDir),
                projectsBytes = projectRepo.getProjectsStorageBytes(),
                totalRamMb = mem.totalRamMb,
                isLowRamMode = mem.isLowRamDevice || preferences.value.lowMemoryOptimization
            )
        }
    }

    fun clearTempCache(onCleared: (Long) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleared = MemoryManager.clearTemporaryCache(getApplication())
            refreshStorageStats()
            launch(Dispatchers.Main) { onCleared(cleared) }
        }
    }

    suspend fun importUriToPrivateCopy(uri: Uri): String {
        val path = projectRepo.persistImportedPhoto(uri)
        refreshStorageStats()
        return path
    }

    fun renameProject(id: Long, newName: String) {
        viewModelScope.launch { projectRepo.renameProject(id, newName) }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            projectRepo.deleteProject(project)
            refreshStorageStats()
        }
    }

    fun deleteExportRecord(id: Long) {
        viewModelScope.launch { projectRepo.deleteExportRecord(id) }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setDefaultFormat(format: ExportFormat) = viewModelScope.launch { prefsRepo.setDefaultFormat(format) }
    fun setDefaultQuality(quality: ExportQuality) = viewModelScope.launch { prefsRepo.setDefaultQuality(quality) }
    fun setDefaultResolution(res: ExportResolution) = viewModelScope.launch { prefsRepo.setDefaultResolution(res) }
    fun setDefaultSaveFolder(folder: String) = viewModelScope.launch { prefsRepo.setDefaultSaveFolder(folder) }
    fun setCameraMirrorSelfie(v: Boolean) = viewModelScope.launch { prefsRepo.setCameraMirrorSelfie(v) }
    fun setCameraGridLines(v: Boolean) = viewModelScope.launch { prefsRepo.setCameraGridLines(v) }
    fun setCameraTimerSeconds(sec: Int) = viewModelScope.launch { prefsRepo.setCameraTimerSeconds(sec) }
    fun setCameraFlash(flash: CameraFlashPreference) = viewModelScope.launch { prefsRepo.setCameraFlash(flash) }
    fun setAiConfirmUpload(v: Boolean) = viewModelScope.launch { prefsRepo.setAiConfirmUpload(v) }
    fun setAiOutputResolution(res: String) = viewModelScope.launch { prefsRepo.setAiOutputResolution(res) }
    fun setLowMemoryOptimization(v: Boolean) = viewModelScope.launch {
        prefsRepo.setLowMemoryOptimization(v)
        refreshStorageStats()
    }
}
