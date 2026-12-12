package com.example.imaging

import android.app.ActivityManager
import android.content.Context
import java.io.File

data class DeviceMemoryProfile(
    val totalRamMb: Long,
    val isLowRamDevice: Boolean,
    val maxPreviewEdgePx: Int,
    val maxAiUploadEdgePx: Int,
    val maxCollageEdgePx: Int
)

object MemoryManager {

    fun getMemoryProfile(context: Context, conservativeMode: Boolean = true): DeviceMemoryProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1024L)
        val lowRamFlag = am?.isLowRamDevice == true

        return when {
            lowRamFlag || totalMb <= 2400L -> DeviceMemoryProfile(
                totalRamMb = totalMb,
                isLowRamDevice = true,
                maxPreviewEdgePx = if (conservativeMode) 840 else 960,
                maxAiUploadEdgePx = 1024,
                maxCollageEdgePx = 1600
            )
            totalMb <= 3800L -> DeviceMemoryProfile(
                totalRamMb = totalMb,
                isLowRamDevice = false,
                maxPreviewEdgePx = if (conservativeMode) 1080 else 1280,
                maxAiUploadEdgePx = 1280,
                maxCollageEdgePx = 2048
            )
            else -> DeviceMemoryProfile(
                totalRamMb = totalMb,
                isLowRamDevice = false,
                maxPreviewEdgePx = if (conservativeMode) 1280 else 1536,
                maxAiUploadEdgePx = 1536,
                maxCollageEdgePx = 2400
            )
        }
    }

    fun calculateDirectorySizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += calculateDirectorySizeBytes(child)
        }
        return total
    }

    fun clearTemporaryCache(context: Context): Long {
        val cacheSizeBefore = calculateDirectorySizeBytes(context.cacheDir)
        context.cacheDir?.listFiles()?.forEach { file ->
            if (file.name != "image_manager_disk_cache") {
                file.deleteRecursively()
            } else {
                file.deleteRecursively()
            }
        }
        return cacheSizeBefore
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format("%.1f MB", mb)
        return String.format("%.2f GB", mb / 1024.0)
    }
}
