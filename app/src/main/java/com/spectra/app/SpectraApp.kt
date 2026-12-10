package com.spectra.app

import android.graphics.drawable.ColorDrawable
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.spectra.app.data.actions.NativeActionExecutor
import com.spectra.app.data.export.CodeImageExporter
import com.spectra.app.di.SpectraAppContainer
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource
import com.spectra.app.domain.parser.PayloadParser
import com.spectra.app.ui.components.AuroraBackdrop
import com.spectra.app.ui.components.DockItem
import com.spectra.app.ui.components.FloatingLiquidGlassDock
import com.spectra.app.ui.components.SpectraToastBanner
import com.spectra.app.ui.components.SpectraToastData
import com.spectra.app.ui.details.CodeDetailsGlassSheet
import com.spectra.app.ui.history.SavedHistoryScreen
import com.spectra.app.ui.history.SavedViewModel
import com.spectra.app.ui.home.HomeBentoScreen
import com.spectra.app.ui.home.HomeViewModel
import com.spectra.app.ui.navigation.SpectraDestination
import com.spectra.app.ui.scanner.GalleryBarcodeDecoder
import com.spectra.app.ui.scanner.GalleryScanResult
import com.spectra.app.ui.scanner.ScannerFeedback
import com.spectra.app.ui.scanner.ScannerScreen
import com.spectra.app.ui.scanner.ScannerViewModel
import com.spectra.app.ui.settings.SettingsScreen
import com.spectra.app.ui.settings.SettingsViewModel
import com.spectra.app.ui.studio.QrStudioScreen
import com.spectra.app.ui.studio.StudioViewModel
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun SpectraApp(
    container: SpectraAppContainer,
    sharedImageUriFlow: StateFlow<Uri?> = remember { MutableStateFlow(null) },
    onSharedImageConsumed: () -> Unit = {},
    shortcutFlow: StateFlow<SpectraShortcut?> = remember { MutableStateFlow(null) },
    onShortcutConsumed: () -> Unit = {},
) {
    val homeViewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer { HomeViewModel(container.codeHistoryRepository, container.userPreferencesRepository) }
        },
    )
    val savedViewModel: SavedViewModel = viewModel(
        factory = viewModelFactory { initializer { SavedViewModel(container.codeHistoryRepository) } },
    )
    val scannerViewModel: ScannerViewModel = viewModel(
        factory = viewModelFactory {
            initializer { ScannerViewModel(container.codeHistoryRepository, container.userPreferencesRepository) }
        },
    )
    val studioViewModel: StudioViewModel = viewModel(
        factory = viewModelFactory { initializer { StudioViewModel(container.codeHistoryRepository) } },
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SettingsViewModel(container.userPreferencesRepository, container.codeHistoryRepository) }
        },
    )
    val uiState by homeViewModel.uiState.collectAsState()
    var selectedDetailsItem by remember { mutableStateOf<CodeItem?>(null) }

    LaunchedEffect(selectedDetailsItem) {
        scannerViewModel.setExternalDetailsSheetOpen(selectedDetailsItem != null)
    }

    SpectraTheme(
        themePreference = uiState.preferences.themePreference,
        auroraAccent = uiState.preferences.auroraAccent,
    ) {
        val context = LocalContext.current
        val hazeState = rememberHazeState()
        val overlayHazeState = rememberHazeState()
        val navController = rememberNavController()
        val backStack by navController.currentBackStackEntryAsState()
        val currentRoute = backStack?.destination?.route ?: SpectraDestination.Create.route
        val selectedIndex = SpectraDestination.entries.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

        val isDark = SpectraTheme.colors.isDark
        val windowBgColor = SpectraTheme.colors.background
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            window.setBackgroundDrawable(ColorDrawable(windowBgColor.toArgb()))
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }

        var activeToast by remember { mutableStateOf<SpectraToastData?>(null) }
        LaunchedEffect(activeToast?.id) {
            if (activeToast != null) {
                delay(2_400L)
                activeToast = null
            }
        }
        fun showToast(message: String, isError: Boolean = false) {
            activeToast = SpectraToastData(message = message, isError = isError)
        }

        val dockItems = SpectraDestination.entries.map { DockItem(stringResource(it.labelRes), it.icon) }
        val scope = rememberCoroutineScope()
        val appName = stringResource(R.string.app_name)
        val copiedMsg = stringResource(R.string.scanner_copied_notice)
        val deletedMsg = stringResource(R.string.details_deleted_notice)
        val savedGalleryMsg = stringResource(R.string.export_saved_gallery)
        val saveErrorMsg = stringResource(R.string.export_save_error)
        val shareTitle = stringResource(R.string.export_share_title)
        val shareErrorMsg = stringResource(R.string.export_share_error)
        val noCodeInImageMsg = stringResource(R.string.scanner_gallery_no_code)
        val imageReadErrorMsg = stringResource(R.string.scanner_gallery_error)

        val pendingSharedUri by sharedImageUriFlow.collectAsState()
        LaunchedEffect(pendingSharedUri) {
            val uri = pendingSharedUri ?: return@LaunchedEffect
            onSharedImageConsumed()
            when (val result = GalleryBarcodeDecoder.decode(context, uri)) {
                is GalleryScanResult.Found -> {
                    val raw = result.barcode.rawValue
                    val format = result.barcode.format
                    val classification = PayloadParser.classifyAndTitle(raw, format)
                    val draft = CodeItem(
                        rawValue = raw,
                        displayTitle = classification.displayTitle,
                        category = classification.category,
                        format = format,
                        source = CodeSource.SCANNED,
                        createdAtEpochMillis = System.currentTimeMillis(),
                    )
                    val savedId = container.codeHistoryRepository.saveCode(draft)
                    selectedDetailsItem = draft.copy(id = savedId)
                    if (uiState.preferences.hapticEnabled) ScannerFeedback.triggerHaptic(context)
                    if (uiState.preferences.autoCopyEnabled) {
                        ScannerFeedback.copyToClipboard(context, appName, raw)
                    }
                }
                GalleryScanResult.NotFound -> {
                    showToast(noCodeInImageMsg, isError = true)
                }
                is GalleryScanResult.Error -> {
                    showToast(imageReadErrorMsg, isError = true)
                }
            }
        }

        fun navigateTo(destination: SpectraDestination) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        val pendingShortcut by shortcutFlow.collectAsState()
        LaunchedEffect(pendingShortcut) {
            val shortcut = pendingShortcut ?: return@LaunchedEffect
            onShortcutConsumed()
            when (shortcut) {
                SpectraShortcut.SCAN_NOW -> navigateTo(SpectraDestination.Scan)
                SpectraShortcut.CREATE_QR -> {
                    studioViewModel.configureInitial(CodeCategory.URL, CodeFormat.QR_CODE, null)
                    navController.navigate("studio") { launchSingleTop = true }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize().hazeSource(overlayHazeState)) {
                AuroraBackdrop(hazeState = hazeState)

                NavHost(
                    navController = navController,
                    startDestination = SpectraDestination.Create.route,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable(SpectraDestination.Create.route) {
                        HomeBentoScreen(
                            hazeState = hazeState,
                            uiState = uiState,
                            onClipboardEvaluated = homeViewModel::onClipboardEvaluated,
                            onUseClipboard = homeViewModel::saveClipboardAsCode,
                            onDismissClipboard = homeViewModel::dismissClipboard,
                            onThemeSelected = homeViewModel::setTheme,
                            onAccentSelected = homeViewModel::setAccent,
                            onLanguageSelected = { tag ->
                                homeViewModel.setLanguage(tag)
                                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                            },
                            onViewAll = { navigateTo(SpectraDestination.Saved) },
                            onOpenSettings = { navController.navigate("settings") { launchSingleTop = true } },
                            onOpenStudio = { category, format, prefill ->
                                studioViewModel.configureInitial(category, format, prefill)
                                navController.navigate("studio") { launchSingleTop = true }
                            },
                            onRecentClick = { item -> selectedDetailsItem = item },
                            onShowToast = { msg -> showToast(msg) },
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            hazeState = hazeState,
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("studio") {
                        QrStudioScreen(
                            hazeState = hazeState,
                            viewModel = studioViewModel,
                            onBack = { navController.popBackStack() },
                            onShowToast = { msg, isErr -> showToast(msg, isErr) },
                        )
                    }
                    composable(SpectraDestination.Scan.route) {
                        ScannerScreen(
                            hazeState = hazeState,
                            viewModel = scannerViewModel,
                            onOpenCodeDetails = { item -> selectedDetailsItem = item },
                        )
                    }
                    composable(SpectraDestination.Saved.route) {
                        SavedHistoryScreen(
                            hazeState = hazeState,
                            viewModel = savedViewModel,
                            onItemClick = { item -> selectedDetailsItem = item },
                        )
                    }
                }
            }

            if (SpectraDestination.entries.any { it.route == currentRoute }) {
                FloatingLiquidGlassDock(
                    hazeState = overlayHazeState,
                    items = dockItems,
                    selectedIndex = selectedIndex,
                    onSelect = { navigateTo(SpectraDestination.entries[it]) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            CodeDetailsGlassSheet(
                item = selectedDetailsItem,
                hazeState = overlayHazeState,
                onDismiss = { selectedDetailsItem = null },
                onToggleFavorite = { item ->
                    savedViewModel.toggleFavorite(item)
                    selectedDetailsItem = item.copy(isFavorite = !item.isFavorite)
                },
                onPrimaryAction = { _, parsed ->
                    NativeActionExecutor.execute(context, parsed)
                },
                onCopy = { item ->
                    ScannerFeedback.copyToClipboard(context, appName, item.rawValue)
                    showToast(copiedMsg)
                },
                onSharePng = { item ->
                    scope.launch {
                        CodeImageExporter.createSharePngIntent(context, item, shareTitle)
                            .onSuccess { chooserIntent ->
                                runCatching { context.startActivity(chooserIntent) }
                                    .onFailure {
                                        showToast(shareErrorMsg, isError = true)
                                    }
                            }
                            .onFailure {
                                showToast(shareErrorMsg, isError = true)
                            }
                    }
                },
                onSavePng = { item ->
                    scope.launch {
                        CodeImageExporter.savePngToGallery(context, item)
                            .onSuccess {
                                showToast(savedGalleryMsg)
                            }
                            .onFailure {
                                showToast(saveErrorMsg, isError = true)
                            }
                    }
                },
                onDelete = { item ->
                    savedViewModel.delete(item)
                    selectedDetailsItem = null
                    showToast(deletedMsg)
                },
            )

            SpectraToastBanner(
                toast = activeToast,
                hazeState = overlayHazeState,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}
