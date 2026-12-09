package com.spectra.app.ui.home

import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.UserPreferences

data class ClipboardSuggestion(
    val text: String,
    val category: CodeCategory,
)

data class HomeUiState(
    val recent: List<CodeItem> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val clipboard: ClipboardSuggestion? = null,
)
