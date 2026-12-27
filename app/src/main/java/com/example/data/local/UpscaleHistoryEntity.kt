package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.upscale.BackdropMode
import com.example.core.upscale.OutputFormat
import com.example.core.upscale.UpscaleFactor

@Entity(tableName = "upscale_history")
data class UpscaleHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val outputPath: String,
    val originalCopyPath: String,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val scaleMultiplier: Int,
    val formatLabel: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val portraitEnhanced: Boolean,
    val backgroundRemoved: Boolean,
    val backdropModeId: String,
    val solidBackdropColor: Long?,
    val isMemoryCapped: Boolean,
    val engineBadge: String = "AI",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val factor: UpscaleFactor
        get() = UpscaleFactor.fromMultiplier(scaleMultiplier)

    val format: OutputFormat
        get() = OutputFormat.fromLabel(formatLabel)

    val backdropMode: BackdropMode
        get() = BackdropMode.fromId(backdropModeId)
}
