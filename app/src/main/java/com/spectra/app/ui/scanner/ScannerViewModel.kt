package com.spectra.app.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spectra.app.data.preferences.UserPreferencesRepository
import com.spectra.app.data.repository.CodeHistoryRepository
import com.spectra.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ScannerUiState(
    val hasCameraPermission: Boolean = false,
    val permissionRequestedOnce: Boolean = false,
    val cameraError: String? = null,
    val preferences: UserPreferences = UserPreferences(),
)

class ScannerViewModel(
    internal val history: CodeHistoryRepository,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val hasCameraPermission = MutableStateFlow(false)
    private val permissionRequestedOnce = MutableStateFlow(false)
    private val cameraError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ScannerUiState> = combine(
        hasCameraPermission,
        permissionRequestedOnce,
        cameraError,
        preferencesRepository.preferencesFlow,
    ) { granted, requested, error, prefs ->
        ScannerUiState(
            hasCameraPermission = granted,
            permissionRequestedOnce = requested,
            cameraError = error,
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScannerUiState())

    fun onPermissionStatusChanged(granted: Boolean, fromUserRequest: Boolean = false) {
        hasCameraPermission.value = granted
        if (fromUserRequest) {
            permissionRequestedOnce.value = true
        }
        if (granted) {
            cameraError.value = null
        }
    }

    fun onCameraError(message: String?) {
        cameraError.value = message
    }
}
