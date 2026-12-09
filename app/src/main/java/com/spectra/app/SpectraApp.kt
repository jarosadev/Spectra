package com.spectra.app

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.spectra.app.di.SpectraAppContainer
import com.spectra.app.ui.components.AuroraBackdrop
import com.spectra.app.ui.components.DockItem
import com.spectra.app.ui.components.FloatingLiquidGlassDock
import com.spectra.app.ui.history.SavedPlaceholderScreen
import com.spectra.app.ui.history.SavedViewModel
import com.spectra.app.ui.home.HomeBentoScreen
import com.spectra.app.ui.home.HomeViewModel
import com.spectra.app.ui.navigation.SpectraDestination
import com.spectra.app.ui.scanner.ScannerScreen
import com.spectra.app.ui.scanner.ScannerViewModel
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun SpectraApp(container: SpectraAppContainer) {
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
    val uiState by homeViewModel.uiState.collectAsState()

    SpectraTheme(
        themePreference = uiState.preferences.themePreference,
        auroraAccent = uiState.preferences.auroraAccent,
    ) {
        val hazeState = rememberHazeState()
        val navController = rememberNavController()
        val backStack by navController.currentBackStackEntryAsState()
        val currentRoute = backStack?.destination?.route ?: SpectraDestination.Create.route
        val selectedIndex = SpectraDestination.entries.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

        val isDark = SpectraTheme.colors.isDark
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }

        val dockItems = SpectraDestination.entries.map { DockItem(stringResource(it.labelRes), it.icon) }

        fun navigateTo(destination: SpectraDestination) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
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
                    )
                }
                composable(SpectraDestination.Scan.route) {
                    ScannerScreen(hazeState = hazeState, viewModel = scannerViewModel)
                }
                composable(SpectraDestination.Saved.route) {
                    SavedPlaceholderScreen(hazeState = hazeState, viewModel = savedViewModel)
                }
            }

            FloatingLiquidGlassDock(
                hazeState = hazeState,
                items = dockItems,
                selectedIndex = selectedIndex,
                onSelect = { navigateTo(SpectraDestination.entries[it]) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
