package com.spectra.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CodeItemDao {
    @Query("SELECT * FROM code_items ORDER BY createdAtEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<CodeItemEntity>>

    @Query("SELECT * FROM code_items ORDER BY createdAtEpochMillis DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CodeItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CodeItemEntity): Long

    @Query("UPDATE code_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM code_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM code_items")
    suspend fun clearAll()
}
