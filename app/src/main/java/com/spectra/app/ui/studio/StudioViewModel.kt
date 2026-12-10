package com.spectra.app.ui.studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spectra.app.data.repository.CodeHistoryRepository
import com.spectra.app.domain.generator.BarcodeValidator
import com.spectra.app.domain.generator.PayloadBuilder
import com.spectra.app.domain.generator.ValidationResult
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource
import com.spectra.app.domain.parser.CommsKind
import com.spectra.app.domain.parser.PayloadParser
import com.spectra.app.domain.parser.WifiEncryption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudioUiState(
    val category: CodeCategory = CodeCategory.URL,
    val format: CodeFormat = CodeFormat.QR_CODE,
    val fgColorArgb: Int = CodeItem.DEFAULT_FG_ARGB,
    val bgColorArgb: Int = CodeItem.DEFAULT_BG_ARGB,
    // URL
    val urlInput: String = "",
    // Wi-Fi
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiEncryption: WifiEncryption = WifiEncryption.WPA,
    val wifiHidden: Boolean = false,
    // vCard
    val vcardName: String = "",
    val vcardOrg: String = "",
    val vcardPhone: String = "",
    val vcardEmail: String = "",
    val vcardAddress: String = "",
    val vcardUrl: String = "",
    // Phone
    val phoneNumber: String = "",
    // Email / SMS
    val commsKind: CommsKind = CommsKind.EMAIL,
    val commsRecipient: String = "",
    val commsSubject: String = "",
    val commsBody: String = "",
    // Location
    val latitude: String = "",
    val longitude: String = "",
    val locationLabel: String = "",
    // Calendar Event
    val eventTitle: String = "",
    val eventLocation: String = "",
    val eventDescription: String = "",
    val eventStartMillis: Long = defaultStartMillis(),
    val eventEndMillis: Long = defaultStartMillis() + 3_600_000L,
    // Text / 1D Barcode
    val plainText: String = "",
    // Derived live output
    val builtPayload: String? = null,
    val validation: ValidationResult? = null,
    val previewItem: CodeItem? = null,
)

private fun defaultStartMillis(): Long {
    val now = System.currentTimeMillis()
    val hourMs = 3_600_000L
    return ((now / hourMs) + 1) * hourMs
}

class StudioViewModel(
    private val history: CodeHistoryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(recompute(StudioUiState()))
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()
    private var lastSavedSignature: String? = null

    fun configureInitial(
        category: CodeCategory,
        format: CodeFormat = CodeFormat.QR_CODE,
        prefillText: String? = null,
    ) {
        lastSavedSignature = null
        val base = StudioUiState(
            category = if (format.is2D) category else CodeCategory.TEXT,
            format = format,
        )
        val populated = if (prefillText.isNullOrBlank()) {
            base
        } else {
            when (base.category) {
                CodeCategory.URL -> base.copy(urlInput = prefillText)
                CodeCategory.PHONE -> base.copy(phoneNumber = prefillText.removePrefix("tel:"))
                CodeCategory.WIFI -> base.copy(wifiSsid = prefillText)
                else -> base.copy(plainText = prefillText)
            }
        }
        _uiState.value = recompute(populated)
    }

    fun selectCategory(category: CodeCategory) {
        updateState { state ->
            val nextFormat = if (category != CodeCategory.TEXT && !state.format.is2D) {
                CodeFormat.QR_CODE
            } else {
                state.format
            }
            state.copy(category = category, format = nextFormat)
        }
    }

    fun selectFormat(format: CodeFormat) {
        updateState { state ->
            val nextCategory = if (!format.is2D) CodeCategory.TEXT else state.category
            state.copy(format = format, category = nextCategory)
        }
    }

    fun selectColors(fgArgb: Int, bgArgb: Int) {
        updateState { it.copy(fgColorArgb = fgArgb, bgColorArgb = bgArgb) }
    }

    fun setUrl(value: String) = updateState { it.copy(urlInput = value) }
    fun setWifiSsid(value: String) = updateState { it.copy(wifiSsid = value) }
    fun setWifiPassword(value: String) = updateState { it.copy(wifiPassword = value) }
    fun setWifiEncryption(value: WifiEncryption) = updateState { it.copy(wifiEncryption = value) }
    fun setWifiHidden(value: Boolean) = updateState { it.copy(wifiHidden = value) }

    fun setVCardName(value: String) = updateState { it.copy(vcardName = value) }
    fun setVCardOrg(value: String) = updateState { it.copy(vcardOrg = value) }
    fun setVCardPhone(value: String) = updateState { it.copy(vcardPhone = value) }
    fun setVCardEmail(value: String) = updateState { it.copy(vcardEmail = value) }
    fun setVCardAddress(value: String) = updateState { it.copy(vcardAddress = value) }
    fun setVCardUrl(value: String) = updateState { it.copy(vcardUrl = value) }

    fun setPhoneNumber(value: String) = updateState { it.copy(phoneNumber = value) }

    fun setCommsKind(value: CommsKind) = updateState { it.copy(commsKind = value) }
    fun setCommsRecipient(value: String) = updateState { it.copy(commsRecipient = value) }
    fun setCommsSubject(value: String) = updateState { it.copy(commsSubject = value) }
    fun setCommsBody(value: String) = updateState { it.copy(commsBody = value) }

    fun setLatitude(value: String) = updateState { it.copy(latitude = value) }
    fun setLongitude(value: String) = updateState { it.copy(longitude = value) }
    fun setLocationLabel(value: String) = updateState { it.copy(locationLabel = value) }

    fun setEventTitle(value: String) = updateState { it.copy(eventTitle = value) }
    fun setEventLocation(value: String) = updateState { it.copy(eventLocation = value) }
    fun setEventDescription(value: String) = updateState { it.copy(eventDescription = value) }
    fun setEventStartMillis(value: Long) = updateState { state ->
        val end = if (state.eventEndMillis < value) value + 3_600_000L else state.eventEndMillis
        state.copy(eventStartMillis = value, eventEndMillis = end)
    }

    fun setEventEndMillis(value: Long) = updateState { state ->
        val clamped = if (value < state.eventStartMillis) state.eventStartMillis else value
        state.copy(eventEndMillis = clamped)
    }

    fun setPlainText(value: String) = updateState { it.copy(plainText = value) }

    fun saveToHistory(onSaved: (CodeItem) -> Unit = {}) {
        val item = _uiState.value.previewItem ?: return
        val signature = "${item.format.name}|${item.category.name}|${item.rawValue}|${item.fgColorArgb}|${item.bgColorArgb}|fav"
        viewModelScope.launch {
            val favoriteItem = item.copy(
                isFavorite = true,
                createdAtEpochMillis = System.currentTimeMillis(),
            )
            val id = history.saveCode(favoriteItem)
            lastSavedSignature = signature
            onSaved(favoriteItem.copy(id = id))
        }
    }

    /** Ensures the current code is persisted to Recents/History once when exporting or sharing PNG. */
    fun ensureSavedToHistory() {
        val item = _uiState.value.previewItem ?: return
        val signature = "${item.format.name}|${item.category.name}|${item.rawValue}|${item.fgColorArgb}|${item.bgColorArgb}"
        if (lastSavedSignature == signature || lastSavedSignature == "$signature|fav") return
        lastSavedSignature = signature
        viewModelScope.launch {
            history.saveCode(item.copy(isFavorite = false, createdAtEpochMillis = System.currentTimeMillis()))
        }
    }

    private fun updateState(transform: (StudioUiState) -> StudioUiState) {
        _uiState.update { current -> recompute(transform(current)) }
    }

    private fun recompute(state: StudioUiState): StudioUiState {
        val built = buildRawPayload(state)
        val validation = if (built != null) {
            BarcodeValidator.validate(built, state.format)
        } else {
            null
        }
        val previewItem = if (validation is ValidationResult.Valid) {
            val normalized = validation.normalizedValue
            val classification = PayloadParser.classifyAndTitle(normalized, state.format)
            CodeItem(
                rawValue = normalized,
                displayTitle = classification.displayTitle,
                category = if (state.format.is2D) state.category else CodeCategory.TEXT,
                format = state.format,
                source = CodeSource.GENERATED,
                fgColorArgb = state.fgColorArgb,
                bgColorArgb = state.bgColorArgb,
                createdAtEpochMillis = 0L,
            )
        } else {
            null
        }
        return state.copy(
            builtPayload = built,
            validation = validation,
            previewItem = previewItem,
        )
    }

    private fun buildRawPayload(state: StudioUiState): String? {
        if (!state.format.is2D) {
            return PayloadBuilder.buildPlainText(state.plainText)
        }
        return when (state.category) {
            CodeCategory.URL -> PayloadBuilder.buildUrl(state.urlInput)
            CodeCategory.WIFI -> PayloadBuilder.buildWifi(
                ssid = state.wifiSsid,
                password = state.wifiPassword,
                encryption = state.wifiEncryption,
                hidden = state.wifiHidden,
            )
            CodeCategory.VCARD -> PayloadBuilder.buildVCard(
                fullName = state.vcardName,
                phone = state.vcardPhone,
                email = state.vcardEmail,
                organization = state.vcardOrg,
                address = state.vcardAddress,
                url = state.vcardUrl,
            )
            CodeCategory.PHONE -> PayloadBuilder.buildPhone(state.phoneNumber)
            CodeCategory.EMAIL_SMS -> PayloadBuilder.buildEmailSms(
                kind = state.commsKind,
                recipient = state.commsRecipient,
                subject = state.commsSubject,
                body = state.commsBody,
            )
            CodeCategory.LOCATION -> PayloadBuilder.buildLocation(
                latitudeText = state.latitude,
                longitudeText = state.longitude,
                label = state.locationLabel,
            )
            CodeCategory.EVENT -> PayloadBuilder.buildCalendarEvent(
                summary = state.eventTitle,
                location = state.eventLocation,
                description = state.eventDescription,
                startEpochMillis = state.eventStartMillis,
                endEpochMillis = state.eventEndMillis,
            )
            CodeCategory.TEXT -> PayloadBuilder.buildPlainText(state.plainText)
        }
    }
}
