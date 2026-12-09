package com.spectra.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.spectra.app.domain.model.AuroraAccent
import com.spectra.app.domain.model.ThemePreference
import com.spectra.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.spectraDataStore: DataStore<Preferences> by preferencesDataStore(name = "spectra_prefs")

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.spectraDataStore)

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val AURORA = stringPreferencesKey("aurora_accent")
        val HAPTIC = booleanPreferencesKey("haptic_enabled")
        val AUTO_COPY = booleanPreferencesKey("auto_copy_enabled")
        val BATCH_DEFAULT = booleanPreferencesKey("batch_scan_default")
        val LANGUAGE = stringPreferencesKey("language_tag")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { it.toUserPreferences() }

    suspend fun setThemePreference(value: ThemePreference) =
        dataStore.edit { it[Keys.THEME] = value.name }

    suspend fun setAuroraAccent(value: AuroraAccent) =
        dataStore.edit { it[Keys.AURORA] = value.name }

    suspend fun setHapticEnabled(value: Boolean) =
        dataStore.edit { it[Keys.HAPTIC] = value }

    suspend fun setAutoCopyEnabled(value: Boolean) =
        dataStore.edit { it[Keys.AUTO_COPY] = value }

    suspend fun setBatchScanDefault(value: Boolean) =
        dataStore.edit { it[Keys.BATCH_DEFAULT] = value }

    suspend fun setLanguageTag(value: String) =
        dataStore.edit { it[Keys.LANGUAGE] = value }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val defaults = UserPreferences()
        return UserPreferences(
            themePreference = this[Keys.THEME]
                ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                ?: defaults.themePreference,
            auroraAccent = this[Keys.AURORA]
                ?.let { runCatching { AuroraAccent.valueOf(it) }.getOrNull() }
                ?: defaults.auroraAccent,
            hapticEnabled = this[Keys.HAPTIC] ?: defaults.hapticEnabled,
            autoCopyEnabled = this[Keys.AUTO_COPY] ?: defaults.autoCopyEnabled,
            batchScanDefault = this[Keys.BATCH_DEFAULT] ?: defaults.batchScanDefault,
            languageTag = this[Keys.LANGUAGE] ?: defaults.languageTag,
        )
    }
}
