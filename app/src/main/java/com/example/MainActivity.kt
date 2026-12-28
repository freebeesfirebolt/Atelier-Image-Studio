package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AtelierTab
import com.example.ui.AtelierViewModel
import com.example.ui.components.ProcessingOverlayDialog
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.AccentThemePreset
import com.example.ui.theme.AtelierTheme
import com.example.ui.theme.AtelierThemeTokens

class MainActivity : ComponentActivity() {

    private val viewModel: AtelierViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val view = LocalView.current

            AtelierTheme(
                accentPreset = settings.accentPreset,
                darkTheme = settings.darkCanvas,
                useCustomColors = settings.useCustomColors,
                customPrimaryColor = settings.customPrimaryColor,
                customSecondaryColor = settings.customSecondaryColor
            ) {
                val isEffectivelyDark = AtelierThemeTokens.colors.isDark
                LaunchedEffect(isEffectivelyDark) {
                    val barStyle = if (isEffectivelyDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = barStyle,
                        navigationBarStyle = barStyle
                    )
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !isEffectivelyDark
                        isAppearanceLightNavigationBars = !isEffectivelyDark
                    }
                }
                AtelierAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AtelierAppShell(viewModel: AtelierViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val comparingItem by viewModel.comparingItem.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navIndicatorColor = MaterialTheme.colorScheme.primaryContainer
    val navSelectedColor = MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = AtelierThemeTokens.colors.elevatedCard,
                            tonalElevation = 3.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AtelierTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel(tab),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = navSelectedColor,
                                        selectedTextColor = navSelectedColor,
                                        indicatorColor = navIndicatorColor,
                                        unselectedIconColor = AtelierThemeTokens.colors.secondaryText,
                                        unselectedTextColor = AtelierThemeTokens.colors.secondaryText
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = AtelierThemeTokens.colors.elevatedCard,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            AtelierTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = { Text(tabLabel(tab)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = navSelectedColor,
                                        selectedTextColor = navSelectedColor,
                                        indicatorColor = navIndicatorColor,
                                        unselectedIconColor = AtelierThemeTokens.colors.secondaryText,
                                        unselectedTextColor = AtelierThemeTokens.colors.secondaryText
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Crossfade(
                        targetState = activeTab,
                        label = "tab_crossfade",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            AtelierTab.STUDIO -> StudioScreen(
                                uiState = studioState,
                                onPickImageUri = viewModel::selectPickerUri,
                                onSelectSample = viewModel::selectSamplePhoto,
                                onToolModeSelected = viewModel::setToolMode,
                                onEngineModeSelected = viewModel::setEngineMode,
                                onFactorSelected = viewModel::setFactor,
                                onSharpenLevelChanged = viewModel::setSharpenLevel,
                                onPortraitToggle = viewModel::setPortraitEnhance,
                                onBgSensitivityChanged = viewModel::setBgSensitivity,
                                onBackdropModeSelected = viewModel::setBackdropMode,
                                onSolidBackdropSelected = viewModel::setSolidBackdropColor,
                                onFormatSelected = viewModel::setOutputFormat,
                                onQualityChanged = viewModel::setQuality,
                                onStartAction = viewModel::startUpscale,
                                onOpenThemeSettings = { viewModel.selectTab(AtelierTab.SETTINGS) },
                                onDismissError = viewModel::dismissError
                            )

                            AtelierTab.GALLERY -> GalleryScreen(
                                items = history,
                                isWideScreen = useRail,
                                onCompare = viewModel::openComparison,
                                onSaveToPhotos = viewModel::saveToPhotos,
                                onShare = viewModel::shareItem,
                                onDelete = viewModel::deleteItem,
                                onOpenStudio = { viewModel.selectTab(AtelierTab.STUDIO) }
                            )

                            AtelierTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                historyCount = history.size,
                                engineName = viewModel.activeEngineName(settings.defaultEngineMode),
                                engineDescription = viewModel.activeEngineDescription(settings.defaultEngineMode),
                                onSelectAccentTheme = viewModel::setAccentTheme,
                                onToggleDarkCanvas = viewModel::setDarkCanvas,
                                onSetCustomPrimaryColor = viewModel::setCustomPrimaryColor,
                                onSetCustomSecondaryColor = viewModel::setCustomSecondaryColor,
                                onSelectDefaultEngine = viewModel::setDefaultEngineMode,
                                onSelectDefaultFormat = viewModel::setDefaultFormat,
                                onChangeDefaultQuality = viewModel::setDefaultQuality,
                                onSaveFolderChanged = viewModel::setSaveFolderName,
                                onClearHistory = viewModel::clearAllHistory
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen Interactive Before & After Comparison Overlay
        AnimatedVisibility(
            visible = comparingItem != null,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 }
        ) {
            comparingItem?.let { item ->
                CompareScreen(
                    item = item,
                    onBack = viewModel::closeComparison,
                    onSaveToPhotos = { viewModel.saveToPhotos(item) },
                    onShare = { viewModel.shareItem(item) },
                    onDelete = { viewModel.deleteItem(item) }
                )
            }
        }

        // Live Tiled Progress Dialog
        studioState.progress?.takeIf { studioState.isProcessing }?.let { progress ->
            ProcessingOverlayDialog(
                progress = progress,
                onCancel = viewModel::cancelProcessing
            )
        }
    }
}

private fun tabLabel(tab: AtelierTab): String = when (tab) {
    AtelierTab.STUDIO -> "Studio"
    AtelierTab.GALLERY -> "Gallery"
    AtelierTab.SETTINGS -> "Settings"
}

private fun tabIcon(tab: AtelierTab, selected: Boolean) = when (tab) {
    AtelierTab.STUDIO -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    AtelierTab.GALLERY -> if (selected) Icons.Rounded.Collections else Icons.Outlined.Collections
    AtelierTab.SETTINGS -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
}
