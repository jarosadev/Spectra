package com.spectra.app.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource

@Entity(
    tableName = "code_items",
    indices = [
        Index(value = ["createdAtEpochMillis"]),
        Index(value = ["isFavorite"]),
        Index(value = ["category"]),
        Index(value = ["source"]),
    ],
)
data class CodeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val rawValue: String,
    val displayTitle: String,
    val category: String,
    val format: String,
    val source: String,
    val isFavorite: Boolean,
    val fgColorArgb: Int,
    val bgColorArgb: Int,
    val createdAtEpochMillis: Long,
)

fun CodeItemEntity.toDomain(): CodeItem = CodeItem(
    id = id,
    rawValue = rawValue,
    displayTitle = displayTitle,
    category = runCatching { CodeCategory.valueOf(category) }.getOrDefault(CodeCategory.TEXT),
    format = runCatching { CodeFormat.valueOf(format) }.getOrDefault(CodeFormat.QR_CODE),
    source = runCatching { CodeSource.valueOf(source) }.getOrDefault(CodeSource.SCANNED),
    isFavorite = isFavorite,
    fgColorArgb = fgColorArgb,
    bgColorArgb = bgColorArgb,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun CodeItem.toEntity(): CodeItemEntity = CodeItemEntity(
    id = id,
    rawValue = rawValue,
    displayTitle = displayTitle,
    category = category.name,
    format = format.name,
    source = source.name,
    isFavorite = isFavorite,
    fgColorArgb = fgColorArgb,
    bgColorArgb = bgColorArgb,
    createdAtEpochMillis = createdAtEpochMillis,
)
