package com.spectra.app.domain.model

data class CodeItem(
    val id: Long = 0L,
    val rawValue: String,
    val displayTitle: String,
    val category: CodeCategory,
    val format: CodeFormat,
    val source: CodeSource,
    val isFavorite: Boolean = false,
    val fgColorArgb: Int = DEFAULT_FG_ARGB,
    val bgColorArgb: Int = DEFAULT_BG_ARGB,
    val createdAtEpochMillis: Long = 0L,
) {
    companion object {
        const val DEFAULT_FG_ARGB: Int = 0xFF000000.toInt()
        const val DEFAULT_BG_ARGB: Int = 0xFFFFFFFF.toInt()
    }
}
