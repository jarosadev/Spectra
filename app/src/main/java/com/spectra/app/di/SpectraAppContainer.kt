package com.spectra.app.di

import android.content.Context
import androidx.room.Room
import com.spectra.app.data.local.db.SpectraDatabase
import com.spectra.app.data.preferences.UserPreferencesRepository
import com.spectra.app.data.repository.CodeHistoryRepository

/** Manual dependency container; created once by [com.spectra.app.SpectraApplication]. */
class SpectraAppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: SpectraDatabase by lazy {
        Room.databaseBuilder(appContext, SpectraDatabase::class.java, "spectra.db").build()
    }

    val codeHistoryRepository: CodeHistoryRepository by lazy {
        CodeHistoryRepository(database.codeItemDao())
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }
}
