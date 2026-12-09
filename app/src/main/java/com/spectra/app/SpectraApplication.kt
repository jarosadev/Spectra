package com.spectra.app

import android.app.Application
import com.spectra.app.di.SpectraAppContainer

class SpectraApplication : Application() {
    lateinit var container: SpectraAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = SpectraAppContainer(this)
    }
}
