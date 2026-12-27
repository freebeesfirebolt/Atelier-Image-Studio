package com.example.core.upscale

/**
 * Abstraction layer for on-device image upscaling and studio restoration.
 *
 * Designed so a TensorFlow Lite (Real-ESRGAN / ESRGAN) super-resolution runtime
 * or ML Kit Subject Segmentation engine can be plugged in seamlessly without
 * modifying any ViewModel or UI code.
 */
interface UpscaleEngine {
    val engineName: String
    val engineDescription: String
    val isOfflineReady: Boolean

    suspend fun process(
        request: UpscaleRequest,
        onProgress: (UpscaleProgress) -> Unit
    ): UpscaleResult
}
