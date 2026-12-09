package com.spectra.app.domain.model

/**
 * [languageTag] is a BCP-47 tag ("en", "es") or an empty string meaning "follow the system".
 */
data class UserPreferences(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val auroraAccent: AuroraAccent = AuroraAccent.EMERALD,
    val hapticEnabled: Boolean = true,
    val autoCopyEnabled: Boolean = false,
    val batchScanDefault: Boolean = false,
    val languageTag: String = "",
)
