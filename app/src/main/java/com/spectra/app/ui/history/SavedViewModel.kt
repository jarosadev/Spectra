package com.spectra.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spectra.app.data.repository.CodeHistoryRepository
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.HistoryFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavedUiState(
    val items: List<CodeItem> = emptyList(),
    val filter: HistoryFilter = HistoryFilter.ALL,
    val selectedCategory: CodeCategory? = null,
    val query: String = "",
)

@OptIn(ExperimentalCoroutinesApi::class)
class SavedViewModel(private val history: CodeHistoryRepository) : ViewModel() {

    private val _filter = MutableStateFlow(HistoryFilter.ALL)
    private val _category = MutableStateFlow<CodeCategory?>(null)
    private val _query = MutableStateFlow("")

    val filter: StateFlow<HistoryFilter> = _filter.asStateFlow()

    private val queryCriteria = combine(_filter, _query, _category) { f, q, c -> Triple(f, q, c) }

    val items: StateFlow<List<CodeItem>> = queryCriteria
        .flatMapLatest { (filter, query, category) ->
            history.observeFiltered(filter = filter, query = query, category = category)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<SavedUiState> = combine(
        items,
        _filter,
        _category,
        _query,
    ) { list, filter, category, query ->
        SavedUiState(
            items = list,
            filter = filter,
            selectedCategory = category,
            query = query,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedUiState())

    fun setFilter(value: HistoryFilter) {
        _filter.value = value
    }

    fun setCategory(value: CodeCategory?) {
        _category.value = value
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun toggleFavorite(item: CodeItem) {
        viewModelScope.launch { history.toggleFavorite(item) }
    }

    fun delete(item: CodeItem) {
        viewModelScope.launch { history.delete(item.id) }
    }

    fun restore(item: CodeItem) {
        viewModelScope.launch { history.saveCode(item) }
    }

    fun deleteIds(ids: Set<Long>) {
        viewModelScope.launch {
            ids.forEach { id -> history.delete(id) }
        }
    }

    fun clearAll() {
        viewModelScope.launch { history.clearAll() }
    }
}
