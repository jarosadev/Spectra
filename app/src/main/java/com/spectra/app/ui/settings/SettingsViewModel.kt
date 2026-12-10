package com.spectra.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spectra.app.data.preferences.UserPreferencesRepository
import com.spectra.app.data.repository.CodeHistoryRepository
import com.spectra.app.domain.model.AuroraAccent
import com.spectra.app.domain.model.ThemePreference
import com.spectra.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val savedCount: Int = 0,
)

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val historyRepository: CodeHistoryRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferencesFlow,
        historyRepository.observeFiltered(),
    ) { prefs, items ->
        SettingsUiState(
            preferences = prefs,
            savedCount = items.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(value: ThemePreference) {
        viewModelScope.launch { preferencesRepository.setThemePreference(value) }
    }

    fun setAccent(value: AuroraAccent) {
        viewModelScope.launch { preferencesRepository.setAuroraAccent(value) }
    }

    fun setLanguageTag(tag: String) {
        viewModelScope.launch { preferencesRepository.setLanguageTag(tag) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticEnabled(enabled) }
    }

    fun setAutoCopyEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoCopyEnabled(enabled) }
    }

    fun setBatchScanDefault(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBatchScanDefault(enabled) }
    }

    fun clearHistory(onCleared: () -> Unit = {}) {
        viewModelScope.launch {
            historyRepository.clearAll()
            onCleared()
        }
    }
}
