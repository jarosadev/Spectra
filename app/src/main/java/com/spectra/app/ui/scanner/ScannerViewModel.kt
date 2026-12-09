package com.spectra.app.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spectra.app.data.preferences.UserPreferencesRepository
import com.spectra.app.data.repository.CodeHistoryRepository
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource
import com.spectra.app.domain.model.UserPreferences
import com.spectra.app.ui.home.ClipboardClassifier
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScannerUiState(
    val hasCameraPermission: Boolean = false,
    val permissionRequestedOnce: Boolean = false,
    val cameraError: String? = null,
    val torchEnabled: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val zoomRatio: Float = 1f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 4f,
    val latestItem: CodeItem? = null,
    val preferences: UserPreferences = UserPreferences(),
)

sealed interface ScannerEvent {
    data class CodeSaved(
        val item: CodeItem,
        val haptic: Boolean,
        val autoCopy: Boolean,
    ) : ScannerEvent
}

class ScannerViewModel(
    internal val history: CodeHistoryRepository,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val hasCameraPermission = MutableStateFlow(false)
    private val permissionRequestedOnce = MutableStateFlow(false)
    private val cameraError = MutableStateFlow<String?>(null)
    private val torchEnabled = MutableStateFlow(false)
    private val hasFlashUnit = MutableStateFlow(false)
    private val zoomBounds = MutableStateFlow(Triple(1f, 1f, 4f)) // current, min, max
    private val latestItem = MutableStateFlow<CodeItem?>(null)

    private val _events = MutableSharedFlow<ScannerEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ScannerEvent> = _events.asSharedFlow()

    @Volatile
    private var lastRawValue: String? = null
    @Volatile
    private var lastDetectedAtMs: Long = 0L

    private val cameraStateFlow = combine(
        hasCameraPermission,
        permissionRequestedOnce,
        cameraError,
        torchEnabled,
        hasFlashUnit,
    ) { granted, requested, error, torch, flash ->
        CameraFlags(granted, requested, error, torch, flash)
    }

    val uiState: StateFlow<ScannerUiState> = combine(
        cameraStateFlow,
        zoomBounds,
        latestItem,
        preferencesRepository.preferencesFlow,
    ) { flags, zoom, latest, prefs ->
        ScannerUiState(
            hasCameraPermission = flags.granted,
            permissionRequestedOnce = flags.requested,
            cameraError = flags.error,
            torchEnabled = flags.torch,
            hasFlashUnit = flags.hasFlash,
            zoomRatio = zoom.first,
            minZoomRatio = zoom.second,
            maxZoomRatio = zoom.third,
            latestItem = latest,
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScannerUiState())

    fun onPermissionStatusChanged(granted: Boolean, fromUserRequest: Boolean = false) {
        hasCameraPermission.value = granted
        if (fromUserRequest) permissionRequestedOnce.value = true
        if (granted) cameraError.value = null
    }

    fun onCameraError(message: String?) {
        cameraError.value = message
    }

    fun onCameraCapabilities(flashAvailable: Boolean, currentZoom: Float, minZoom: Float, maxZoom: Float) {
        hasFlashUnit.value = flashAvailable
        if (!flashAvailable) torchEnabled.value = false
        zoomBounds.value = Triple(currentZoom, minZoom, maxZoom)
    }

    fun onZoomRatioUpdated(ratio: Float) {
        val (_, min, max) = zoomBounds.value
        zoomBounds.value = Triple(ratio.coerceIn(min, max), min, max)
    }

    fun toggleTorch(): Boolean {
        if (!hasFlashUnit.value) return false
        val next = !torchEnabled.value
        torchEnabled.value = next
        return next
    }

    fun setTorchEnabled(enabled: Boolean) {
        torchEnabled.value = enabled
    }

    fun onBarcodeDetected(rawValue: String, format: CodeFormat) {
        val now = System.currentTimeMillis()
        if (rawValue == lastRawValue && (now - lastDetectedAtMs) < 2_500L) return
        lastRawValue = rawValue
        lastDetectedAtMs = now
        persistDetectedBarcode(rawValue, format)
    }

    fun onGalleryBarcodeDetected(rawValue: String, format: CodeFormat) {
        persistDetectedBarcode(rawValue, format)
    }

    internal fun persistDetectedBarcode(rawValue: String, format: CodeFormat) {
        val classified = ClipboardClassifier.classify(rawValue)
        val category = classified?.category ?: CodeCategory.TEXT
        val title = ClipboardClassifier.titleFor(rawValue, category)
        val prefs = uiState.value.preferences

        viewModelScope.launch {
            val draft = CodeItem(
                rawValue = rawValue,
                displayTitle = title,
                category = category,
                format = format,
                source = CodeSource.SCANNED,
                createdAtEpochMillis = System.currentTimeMillis(),
            )
            val id = history.saveCode(draft)
            val saved = draft.copy(id = id)
            latestItem.value = saved
            _events.emit(
                ScannerEvent.CodeSaved(
                    item = saved,
                    haptic = prefs.hapticEnabled,
                    autoCopy = prefs.autoCopyEnabled,
                ),
            )
        }
    }

    private data class CameraFlags(
        val granted: Boolean,
        val requested: Boolean,
        val error: String?,
        val torch: Boolean,
        val hasFlash: Boolean,
    )
}
