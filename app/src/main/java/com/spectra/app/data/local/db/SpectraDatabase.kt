package com.spectra.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CodeItemEntity::class], version = 1, exportSchema = false)
abstract class SpectraDatabase : RoomDatabase() {
    abstract fun codeItemDao(): CodeItemDao
}
