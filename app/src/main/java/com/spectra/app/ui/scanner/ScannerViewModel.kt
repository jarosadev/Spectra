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
import com.spectra.app.domain.scanner.BatchScanDeduplicator
import com.spectra.app.ui.home.ClipboardClassifier
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val batchModeEnabled: Boolean = false,
    val batchCount: Int = 0,
    val batchLatestItem: CodeItem? = null,
    val activeSingleItem: CodeItem? = null,
    val isAnalysisPaused: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
)

sealed interface ScannerEvent {
    data class CodeSaved(
        val item: CodeItem,
        val haptic: Boolean,
        val autoCopy: Boolean,
        val openDetailsImmediately: Boolean,
    ) : ScannerEvent
}

class ScannerViewModel(
    internal val history: CodeHistoryRepository,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val deduplicator = BatchScanDeduplicator()

    private val hasCameraPermission = MutableStateFlow(false)
    private val permissionRequestedOnce = MutableStateFlow(false)
    private val cameraError = MutableStateFlow<String?>(null)
    private val torchEnabled = MutableStateFlow(false)
    private val hasFlashUnit = MutableStateFlow(false)
    private val zoomBounds = MutableStateFlow(Triple(1f, 1f, 4f)) // current, min, max
    private val batchModeEnabled = MutableStateFlow(false)
    private val batchCount = MutableStateFlow(0)
    private val batchLatestItem = MutableStateFlow<CodeItem?>(null)
    private val activeSingleItem = MutableStateFlow<CodeItem?>(null)
    private val externalSheetOpen = MutableStateFlow(false)

    private val _events = MutableSharedFlow<ScannerEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ScannerEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val initialPrefs = preferencesRepository.preferencesFlow.first()
            batchModeEnabled.value = initialPrefs.batchScanDefault
        }
    }

    private val cameraStateFlow = combine(
        hasCameraPermission,
        permissionRequestedOnce,
        cameraError,
        torchEnabled,
        hasFlashUnit,
    ) { granted, requested, error, torch, flash ->
        CameraFlags(granted, requested, error, torch, flash)
    }

    private val scanSessionFlow = combine(
        batchModeEnabled,
        batchCount,
        batchLatestItem,
        activeSingleItem,
        externalSheetOpen,
    ) { batch, count, latest, single, sheetOpen ->
        ScanSession(
            batchModeEnabled = batch,
            batchCount = count,
            batchLatestItem = latest,
            activeSingleItem = single,
            isAnalysisPaused = (!batch && single != null) || sheetOpen,
        )
    }

    val uiState: StateFlow<ScannerUiState> = combine(
        cameraStateFlow,
        zoomBounds,
        scanSessionFlow,
        preferencesRepository.preferencesFlow,
    ) { flags, zoom, session, prefs ->
        ScannerUiState(
            hasCameraPermission = flags.granted,
            permissionRequestedOnce = flags.requested,
            cameraError = flags.error,
            torchEnabled = flags.torch,
            hasFlashUnit = flags.hasFlash,
            zoomRatio = zoom.first,
            minZoomRatio = zoom.second,
            maxZoomRatio = zoom.third,
            batchModeEnabled = session.batchModeEnabled,
            batchCount = session.batchCount,
            batchLatestItem = session.batchLatestItem,
            activeSingleItem = session.activeSingleItem,
            isAnalysisPaused = session.isAnalysisPaused,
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

    fun toggleBatchMode() {
        val next = !batchModeEnabled.value
        batchModeEnabled.value = next
        deduplicator.reset()
        batchCount.value = 0
        batchLatestItem.value = null
        activeSingleItem.value = null
    }

    fun setExternalDetailsSheetOpen(open: Boolean) {
        externalSheetOpen.value = open
        if (!open) {
            activeSingleItem.value = null
        }
    }

    fun dismissActiveSingleItem() {
        activeSingleItem.value = null
        externalSheetOpen.value = false
    }

    fun onBarcodeDetected(rawValue: String, format: CodeFormat) {
        val inBatch = batchModeEnabled.value
        if (!inBatch && (activeSingleItem.value != null || externalSheetOpen.value)) return
        if (!deduplicator.shouldAccept(rawValue)) return
        persistDetectedBarcode(rawValue = rawValue, format = format, fromGallery = false)
    }

    fun onGalleryBarcodeDetected(rawValue: String, format: CodeFormat) {
        persistDetectedBarcode(rawValue = rawValue, format = format, fromGallery = true)
    }

    private fun persistDetectedBarcode(rawValue: String, format: CodeFormat, fromGallery: Boolean) {
        val classified = ClipboardClassifier.classify(rawValue)
        val category = classified?.category ?: CodeCategory.TEXT
        val title = ClipboardClassifier.titleFor(rawValue, category)
        val prefs = uiState.value.preferences
        val inBatch = batchModeEnabled.value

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

            if (inBatch && !fromGallery) {
                batchCount.value = deduplicator.sessionCount
                batchLatestItem.value = saved
            } else {
                activeSingleItem.value = saved
            }

            _events.emit(
                ScannerEvent.CodeSaved(
                    item = saved,
                    haptic = prefs.hapticEnabled,
                    autoCopy = prefs.autoCopyEnabled,
                    openDetailsImmediately = !inBatch || fromGallery,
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

    private data class ScanSession(
        val batchModeEnabled: Boolean,
        val batchCount: Int,
        val batchLatestItem: CodeItem?,
        val activeSingleItem: CodeItem?,
        val isAnalysisPaused: Boolean,
    )
}
