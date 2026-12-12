package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.db.ExportRecordEntity
import com.example.data.db.ProjectEntity
import com.example.data.db.WaveDao
import com.example.imaging.ImageDecoder
import com.example.model.EditState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ProjectRepository(
    private val context: Context,
    private val dao: WaveDao
) {
    val allProjects: Flow<List<ProjectEntity>> = dao.observeAllProjects()
    val draftProjects: Flow<List<ProjectEntity>> = dao.observeDraftProjects()
    val savedProjects: Flow<List<ProjectEntity>> = dao.observeSavedProjects()
    val exportHistory: Flow<List<ExportRecordEntity>> = dao.observeExportHistory()

    private val projectsMediaDir: File
        get() = File(context.filesDir, "projects_media").apply { mkdirs() }

    private val thumbnailsDir: File
        get() = File(context.filesDir, "project_thumbs").apply { mkdirs() }

    suspend fun getProject(id: Long): ProjectEntity? = dao.getProjectById(id)

    suspend fun persistImportedPhoto(sourceUri: Uri): String = withContext(Dispatchers.IO) {
        val destFile = File(projectsMediaDir, "src_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext sourceUri.toString()
        destFile.absolutePath
    }

    suspend fun saveBitmapToProjectMedia(bitmap: Bitmap, prefix: String = "ai"): String =
        withContext(Dispatchers.IO) {
            val destFile = File(projectsMediaDir, "${prefix}_${System.currentTimeMillis()}.png")
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            destFile.absolutePath
        }

    suspend fun saveProject(
        existingId: Long?,
        name: String,
        sourceUri: String,
        editState: EditState,
        previewBitmap: Bitmap?,
        isDraft: Boolean
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { dao.getProjectById(it) }
        val thumbFile = existing?.thumbnailPath?.let { File(it) }
            ?: File(thumbnailsDir, "thumb_$now.jpg")

        if (previewBitmap != null && !previewBitmap.isRecycled) {
            val thumb = Bitmap.createScaledBitmap(
                previewBitmap,
                320.coerceAtMost(previewBitmap.width),
                ((320f / previewBitmap.width.coerceAtLeast(1)) * previewBitmap.height)
                    .toInt().coerceIn(80, 480),
                true
            )
            FileOutputStream(thumbFile).use { out ->
                thumb.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (thumb !== previewBitmap) thumb.recycle()
        }

        val bounds = ImageDecoder.readImageBounds(context, sourceUri)
        val entity = ProjectEntity(
            id = existing?.id ?: 0L,
            name = name.ifBlank { "Wave Edit" },
            sourceUri = sourceUri,
            thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null,
            editStateJson = editState.toJsonString(),
            isDraft = isDraft,
            sourceWidth = bounds?.width ?: existing?.sourceWidth ?: 0,
            sourceHeight = bounds?.height ?: existing?.sourceHeight ?: 0,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertProject(entity)
    }

    suspend fun renameProject(id: Long, newName: String) {
        if (newName.isNotBlank()) {
            dao.renameProject(id, newName.trim())
        }
    }

    suspend fun deleteProject(project: ProjectEntity) = withContext(Dispatchers.IO) {
        project.thumbnailPath?.let { File(it).delete() }
        // Only delete copied source if inside our private projectsMediaDir and not referenced elsewhere
        if (project.sourceUri.startsWith(projectsMediaDir.absolutePath)) {
            File(project.sourceUri).delete()
        }
        dao.deleteProjectById(project.id)
    }

    suspend fun recordExport(record: ExportRecordEntity): Long = dao.insertExportRecord(record)

    suspend fun deleteExportRecord(id: Long) = dao.deleteExportRecordById(id)

    fun getProjectsStorageBytes(): Long {
        val mediaSize = projectsMediaDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val thumbSize = thumbnailsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return mediaSize + thumbSize
    }
}
