package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.upscale.BackdropMode
import com.example.core.upscale.BuiltInSamplePhotos
import com.example.core.upscale.MediaExportHelper
import com.example.core.upscale.OnDeviceUpscaleEngine
import com.example.core.upscale.OutputDimensionEstimate
import com.example.core.upscale.OutputFormat
import com.example.core.upscale.SamplePhoto
import com.example.core.upscale.SourceImage
import com.example.core.upscale.StudioToolMode
import com.example.core.upscale.UpscaleEngine
import com.example.core.upscale.UpscaleEngineMode
import com.example.core.upscale.UpscaleFactor
import com.example.core.upscale.UpscaleProgress
import com.example.core.upscale.UpscaleRequest
import com.example.core.upscale.estimateOutputDimensions
import com.example.data.local.AtelierDatabase
import com.example.data.local.AtelierSettings
import com.example.data.local.HistoryRepository
import com.example.data.local.SettingsRepository
import com.example.data.local.UpscaleHistoryEntity
import com.example.ui.theme.AccentThemePreset
import com.example.ui.theme.BackdropPaletteColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AtelierTab(val route: String) {
    STUDIO("studio"),
    GALLERY("gallery"),
    SETTINGS("settings")
}

data class StudioUiState(
    val selectedSource: SourceImage? = null,
    val toolMode: StudioToolMode = StudioToolMode.UPSCALE,
    val engineMode: UpscaleEngineMode = UpscaleEngineMode.LANCZOS_CLARITY,
    val factor: UpscaleFactor = UpscaleFactor.X2,
    val sharpenLevel: Float = 0.72f,
    val portraitEnhance: Boolean = false,
    val bgSensitivity: Float = 0.55f,
    val backdropMode: BackdropMode = BackdropMode.TRANSPARENT,
    val solidBackdropColor: Long = BackdropPaletteColors.first().second,
    val outputFormat: OutputFormat = OutputFormat.PNG,
    val quality: Int = 92,
    val isProcessing: Boolean = false,
    val progress: UpscaleProgress? = null,
    val errorMessage: String? = null
) {
    val requiresTransparencyFormat: Boolean
        get() = toolMode == StudioToolMode.REMOVE_BG && backdropMode == BackdropMode.TRANSPARENT

    val effectiveFormat: OutputFormat
        get() = if (requiresTransparencyFormat && !outputFormat.supportsTransparency) {
            OutputFormat.PNG
        } else {
            outputFormat
        }

    val dimensionEstimate: OutputDimensionEstimate?
        get() = selectedSource?.let { src ->
            estimateOutputDimensions(
                sourceWidth = src.width,
                sourceHeight = src.height,
                factor = factor,
                format = effectiveFormat,
                quality = quality
            )
        }
}

class AtelierViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val historyRepo = HistoryRepository(AtelierDatabase.getInstance(application).upscaleHistoryDao())

    private val offlineEngine: UpscaleEngine = OnDeviceUpscaleEngine(application)

    val settings: StateFlow<AtelierSettings> = settingsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AtelierSettings()
        )

    val history: StateFlow<List<UpscaleHistoryEntity>> = historyRepo.historyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private val _activeTab = MutableStateFlow(AtelierTab.STUDIO)
    val activeTab: StateFlow<AtelierTab> = _activeTab.asStateFlow()

    private val _comparingItem = MutableStateFlow<UpscaleHistoryEntity?>(null)
    val comparingItem: StateFlow<UpscaleHistoryEntity?> = _comparingItem.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            val initialSettings = settingsRepo.settingsFlow.first()
            _studioState.update { state ->
                state.copy(
                    engineMode = initialSettings.defaultEngineMode,
                    outputFormat = initialSettings.defaultFormat,
                    quality = initialSettings.defaultQuality
                )
            }
            selectSamplePhoto(BuiltInSamplePhotos.first(), autoSetPortrait = true)
        }
    }

    fun activeEngineName(mode: UpscaleEngineMode): String = when (mode) {
        UpscaleEngineMode.LANCZOS_CLARITY -> "Lanczos-3 + 3-Scale Clarity"
        UpscaleEngineMode.ITERATIVE_BACK_PROJECTION -> "Iterative Back-Projection (IBP SR)"
        UpscaleEngineMode.DENOISE_RESTORE -> "Bilateral De-Artifact & Restore"
    }

    fun activeEngineDescription(mode: UpscaleEngineMode): String = when (mode) {
        UpscaleEngineMode.LANCZOS_CLARITY ->
            "100% offline 6-tap windowed-sinc Lanczos-3 resampling paired with 3-scale luminance High-Pass Clarity (r1, r3, r8) and anti-halo protection."
        UpscaleEngineMode.ITERATIVE_BACK_PROJECTION ->
            "100% offline mathematical super-resolution that downsamples the high-res estimate, measures pixel residual error vs. original, and back-projects it iteratively."
        UpscaleEngineMode.DENOISE_RESTORE ->
            "100% offline edge-preserving bilateral pre-denoise for compressed JPEGs and older photos, followed by Lanczos-3 + 3-scale clarity."
    }

    fun selectTab(tab: AtelierTab) {
        _activeTab.value = tab
    }

    fun selectSamplePhoto(sample: SamplePhoto, autoSetPortrait: Boolean = true) {
        viewModelScope.launch {
            val (w, h) = withContext(Dispatchers.IO) {
                MediaExportHelper.readDrawableDimensions(getApplication(), sample.resId)
            }
            _studioState.update {
                it.copy(
                    selectedSource = SourceImage.LocalDrawable(
                        resId = sample.resId,
                        label = sample.label,
                        width = w,
                        height = h
                    ),
                    portraitEnhance = if (autoSetPortrait) sample.defaultPortraitEnhance else it.portraitEnhance,
                    errorMessage = null
                )
            }
        }
    }

    fun selectPickerUri(uri: Uri) {
        viewModelScope.launch {
            val dims = withContext(Dispatchers.IO) {
                MediaExportHelper.readImageDimensions(getApplication(), uri)
            }
            if (dims == null) {
                _messages.tryEmit("Could not read image dimensions. Please choose another photo.")
                return@launch
            }
            _studioState.update {
                it.copy(
                    selectedSource = SourceImage.PickerUri(
                        uri = uri,
                        label = "Selected Photo",
                        width = dims.first,
                        height = dims.second
                    ),
                    errorMessage = null
                )
            }
        }
    }

    fun setToolMode(mode: StudioToolMode) {
        _studioState.update { current ->
            val updatedFormat = if (mode == StudioToolMode.REMOVE_BG &&
                current.backdropMode == BackdropMode.TRANSPARENT &&
                !current.outputFormat.supportsTransparency
            ) {
                OutputFormat.PNG
            } else {
                current.outputFormat
            }
            current.copy(
                toolMode = mode,
                outputFormat = updatedFormat,
                errorMessage = null
            )
        }
    }

    fun setEngineMode(mode: UpscaleEngineMode) {
        _studioState.update { it.copy(engineMode = mode, errorMessage = null) }
    }

    fun setFactor(factor: UpscaleFactor) {
        _studioState.update { it.copy(factor = factor) }
    }

    fun setSharpenLevel(level: Float) {
        _studioState.update { it.copy(sharpenLevel = level.coerceIn(0.15f, 1.0f)) }
    }

    fun setPortraitEnhance(enabled: Boolean) {
        _studioState.update { it.copy(portraitEnhance = enabled) }
    }

    fun setBgSensitivity(level: Float) {
        _studioState.update { it.copy(bgSensitivity = level.coerceIn(0.15f, 0.95f)) }
    }

    fun setBackdropMode(mode: BackdropMode) {
        _studioState.update { current ->
            val updatedFormat = if (current.toolMode == StudioToolMode.REMOVE_BG &&
                mode == BackdropMode.TRANSPARENT &&
                !current.outputFormat.supportsTransparency
            ) {
                OutputFormat.PNG
            } else {
                current.outputFormat
            }
            current.copy(
                backdropMode = mode,
                outputFormat = updatedFormat
            )
        }
    }

    fun setSolidBackdropColor(argb: Long) {
        _studioState.update { it.copy(solidBackdropColor = argb) }
    }

    fun setOutputFormat(format: OutputFormat) {
        _studioState.update { current ->
            if (current.requiresTransparencyFormat && !format.supportsTransparency) {
                _messages.tryEmit("PNG, WebP, or TIFF is required for transparent cutouts.")
                return@update current
            }
            current.copy(outputFormat = format)
        }
    }

    fun setQuality(quality: Int) {
        _studioState.update { it.copy(quality = quality.coerceIn(1, 100)) }
    }

    fun dismissError() {
        _studioState.update { it.copy(errorMessage = null) }
    }

    fun startUpscale() {
        val current = _studioState.value
        val source = current.selectedSource ?: run {
            _messages.tryEmit("Select or pick a photo first.")
            return
        }
        if (current.isProcessing) return

        val engine = offlineEngine

        val isBgMode = current.toolMode == StudioToolMode.REMOVE_BG
        val request = UpscaleRequest(
            source = source,
            toolMode = current.toolMode,
            factor = current.factor,
            engineMode = current.engineMode,
            sharpenLevel = current.sharpenLevel,
            bgSensitivity = current.bgSensitivity,
            portraitEnhance = if (isBgMode) false else current.portraitEnhance,
            removeBackground = isBgMode,
            backdropMode = current.backdropMode,
            solidBackdropColor = current.solidBackdropColor,
            outputFormat = current.effectiveFormat,
            quality = current.quality
        )

        activeJob = viewModelScope.launch {
            _studioState.update {
                it.copy(
                    isProcessing = true,
                    errorMessage = null,
                    progress = UpscaleProgress(
                        fraction = 0.03f,
                        stageTitle = if (isBgMode) "Removing Background" else "Starting ${current.engineMode.label}",
                        stageDetail = if (isBgMode) "Analyzing subject & edges…" else "Preparing ${request.factor.badge} restoration…"
                    )
                )
            }
            try {
                val result = engine.process(request) { progress ->
                    _studioState.update { it.copy(progress = progress) }
                }

                val entity = UpscaleHistoryEntity(
                    title = source.label,
                    outputPath = result.outputPath,
                    originalCopyPath = result.originalCopyPath,
                    sourceWidth = result.sourceWidth,
                    sourceHeight = result.sourceHeight,
                    outputWidth = result.outputWidth,
                    outputHeight = result.outputHeight,
                    scaleMultiplier = result.scaleFactor.multiplier,
                    formatLabel = result.format.label,
                    fileSizeBytes = result.fileSizeBytes,
                    durationMs = result.durationMs,
                    portraitEnhanced = result.portraitEnhanced,
                    backgroundRemoved = result.backgroundRemoved,
                    backdropModeId = result.backdropMode.id,
                    solidBackdropColor = result.solidBackdropColor,
                    isMemoryCapped = result.isMemoryCapped,
                    engineBadge = result.engineBadge
                )
                val insertedId = historyRepo.recordResult(entity)
                val savedEntity = entity.copy(id = insertedId)

                _studioState.update {
                    it.copy(
                        isProcessing = false,
                        progress = null
                    )
                }
                _comparingItem.value = savedEntity
            } catch (_: CancellationException) {
                _studioState.update {
                    it.copy(
                        isProcessing = false,
                        progress = null
                    )
                }
                _messages.tryEmit("Upscaling canceled.")
            } catch (t: Throwable) {
                _studioState.update {
                    it.copy(
                        isProcessing = false,
                        progress = null,
                        errorMessage = t.message ?: "Unable to enhance image."
                    )
                }
            }
        }
    }

    fun cancelProcessing() {
        activeJob?.cancel()
        activeJob = null
    }

    fun openComparison(item: UpscaleHistoryEntity) {
        _comparingItem.value = item
    }

    fun closeComparison() {
        _comparingItem.value = null
    }

    fun saveToPhotos(item: UpscaleHistoryEntity) {
        viewModelScope.launch {
            val folder = settings.value.saveFolderName
            val res = MediaExportHelper.saveToDeviceGallery(
                context = getApplication(),
                filePath = item.outputPath,
                format = item.format,
                folderName = folder
            )
            res.onSuccess {
                _messages.tryEmit("Saved to Pictures/$folder")
            }.onFailure { err ->
                _messages.tryEmit("Save failed: ${err.message ?: "Unknown error"}")
            }
        }
    }

    fun shareItem(item: UpscaleHistoryEntity) {
        runCatching {
            MediaExportHelper.shareImage(
                context = getApplication(),
                filePath = item.outputPath,
                format = item.format,
                title = "${item.title} (${item.engineBadge} ${item.format.label})"
            )
        }.onFailure {
            _messages.tryEmit("Unable to open share sheet.")
        }
    }

    fun deleteItem(item: UpscaleHistoryEntity) {
        viewModelScope.launch {
            if (_comparingItem.value?.id == item.id) {
                _comparingItem.value = null
            }
            historyRepo.deleteItem(item)
            _messages.tryEmit("Removed from archive.")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            val items = history.value
            historyRepo.clearAll(items)
            _messages.tryEmit("Cleared ${items.size} archived items.")
        }
    }

    // Settings mutations
    fun setAccentTheme(preset: AccentThemePreset) {
        viewModelScope.launch { settingsRepo.setAccentPreset(preset, settings.value.darkCanvas) }
    }

    fun setDarkCanvas(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDarkCanvas(enabled) }
    }

    fun setUseCustomColors(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setUseCustomColors(enabled) }
    }

    fun setCustomPrimaryColor(argb: Long) {
        viewModelScope.launch { settingsRepo.setCustomPrimaryColor(argb) }
    }

    fun setCustomSecondaryColor(argb: Long) {
        viewModelScope.launch { settingsRepo.setCustomSecondaryColor(argb) }
    }

    fun setDefaultEngineMode(mode: UpscaleEngineMode) {
        viewModelScope.launch {
            settingsRepo.setDefaultEngineMode(mode)
            _studioState.update { it.copy(engineMode = mode, errorMessage = null) }
        }
    }

    fun setDefaultFormat(format: OutputFormat) {
        viewModelScope.launch {
            settingsRepo.setDefaultFormat(format)
            _studioState.update { state ->
                if (state.requiresTransparencyFormat && !format.supportsTransparency) state
                else state.copy(outputFormat = format)
            }
        }
    }

    fun setDefaultQuality(quality: Int) {
        viewModelScope.launch {
            settingsRepo.setDefaultQuality(quality)
            _studioState.update { it.copy(quality = quality.coerceIn(1, 100)) }
        }
    }

    fun setSaveFolderName(folder: String) {
        viewModelScope.launch { settingsRepo.setSaveFolderName(folder) }
    }
}
