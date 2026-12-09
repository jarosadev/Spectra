package com.spectra.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spectra.app.data.preferences.UserPreferencesRepository
import com.spectra.app.data.repository.CodeHistoryRepository
import com.spectra.app.domain.model.AuroraAccent
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource
import com.spectra.app.domain.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pure clipboard classification; no Android framework dependency. */
object ClipboardClassifier {
    private const val MAX_LENGTH = 2000
    private val phoneRegex = Regex("""^\+?[0-9][0-9 ()\-.]{5,19}$""")

    fun classify(raw: String?): ClipboardSuggestion? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text.length > MAX_LENGTH) return null
        val category = when {
            text.startsWith("http://", true) || text.startsWith("https://", true) ||
                (text.startsWith("www.", true) && !text.contains(' ')) -> CodeCategory.URL
            text.startsWith("WIFI:", true) -> CodeCategory.WIFI
            phoneRegex.matches(text) -> CodeCategory.PHONE
            else -> CodeCategory.TEXT
        }
        return ClipboardSuggestion(text, category)
    }

    fun titleFor(text: String, category: CodeCategory): String = when (category) {
        CodeCategory.URL -> text.substringAfter("://").removePrefix("www.").substringBefore('/').ifBlank { text }.take(48)
        CodeCategory.WIFI -> Regex("""S:((?:\\;|[^;])*);""").find(text)?.groupValues?.get(1)?.ifBlank { null } ?: "Wi-Fi"
        else -> text.lineSequence().first().take(48)
    }
}

class HomeViewModel(
    private val history: CodeHistoryRepository,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    private val clipboard = MutableStateFlow<ClipboardSuggestion?>(null)
    private var handledClipboardText: String? = null

    val uiState: StateFlow<HomeUiState> = combine(
        history.observeRecent(4),
        preferences.preferencesFlow,
        clipboard,
    ) { recent, prefs, clip -> HomeUiState(recent, prefs, clip) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onClipboardEvaluated(text: String?) {
        val suggestion = ClipboardClassifier.classify(text)
        clipboard.value = if (suggestion != null && suggestion.text != handledClipboardText) suggestion else null
    }

    fun dismissClipboard() {
        handledClipboardText = clipboard.value?.text ?: handledClipboardText
        clipboard.value = null
    }

    /** One-tap: persist the clipboard content as a generated QR in history. */
    fun saveClipboardAsCode() {
        val suggestion = clipboard.value ?: return
        dismissClipboard()
        viewModelScope.launch {
            history.saveCode(
                CodeItem(
                    rawValue = suggestion.text,
                    displayTitle = ClipboardClassifier.titleFor(suggestion.text, suggestion.category),
                    category = suggestion.category,
                    format = CodeFormat.QR_CODE,
                    source = CodeSource.GENERATED,
                ),
            )
        }
    }

    fun setTheme(value: ThemePreference) {
        viewModelScope.launch { preferences.setThemePreference(value) }
    }

    fun setAccent(value: AuroraAccent) {
        viewModelScope.launch { preferences.setAuroraAccent(value) }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch { preferences.setLanguageTag(tag) }
    }

    fun saveDemoScan() {
        viewModelScope.launch {
            history.saveCode(
                CodeItem(
                    rawValue = "https://spectra.app/demo",
                    displayTitle = "spectra.app",
                    category = CodeCategory.URL,
                    format = CodeFormat.QR_CODE,
                    source = CodeSource.SCANNED,
                ),
            )
        }
    }
}
