package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "export_history")
data class ExportRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long? = null,
    val fileName: String,
    val outputUri: String,
    val format: String,
    val qualityLabel: String,
    val resolutionLabel: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val exportedAt: Long = System.currentTimeMillis()
)
