package com.spectra.app.data.repository

import com.spectra.app.data.local.db.CodeItemDao
import com.spectra.app.data.local.db.toDomain
import com.spectra.app.data.local.db.toEntity
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource
import com.spectra.app.domain.model.HistoryFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Pure filtering logic, free of any Android framework dependency so it is unit-testable on the JVM.
 */
object CodeHistoryFilters {
    fun matchesQuery(item: CodeItem, query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return item.displayTitle.contains(q, ignoreCase = true) ||
            item.rawValue.contains(q, ignoreCase = true)
    }

    fun matchesFilter(item: CodeItem, filter: HistoryFilter): Boolean = when (filter) {
        HistoryFilter.ALL -> true
        HistoryFilter.FAVORITES -> item.isFavorite
        HistoryFilter.SCANNED -> item.source == CodeSource.SCANNED
        HistoryFilter.GENERATED -> item.source == CodeSource.GENERATED
    }

    fun apply(
        items: List<CodeItem>,
        filter: HistoryFilter = HistoryFilter.ALL,
        query: String = "",
        category: CodeCategory? = null,
    ): List<CodeItem> = items.filter { item ->
        matchesFilter(item, filter) &&
            matchesQuery(item, query) &&
            (category == null || item.category == category)
    }
}

class CodeHistoryRepository(
    private val dao: CodeItemDao,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    fun observeRecent(limit: Int): Flow<List<CodeItem>> =
        dao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    fun observeFiltered(
        filter: HistoryFilter = HistoryFilter.ALL,
        query: String = "",
        category: CodeCategory? = null,
    ): Flow<List<CodeItem>> = dao.observeAll().map { list ->
        CodeHistoryFilters.apply(list.map { it.toDomain() }, filter, query, category)
    }

    suspend fun saveCode(item: CodeItem): Long {
        val stamped = if (item.createdAtEpochMillis == 0L) {
            item.copy(createdAtEpochMillis = clock())
        } else {
            item
        }
        return dao.insert(stamped.toEntity())
    }

    suspend fun toggleFavorite(item: CodeItem) = dao.setFavorite(item.id, !item.isFavorite)

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}
