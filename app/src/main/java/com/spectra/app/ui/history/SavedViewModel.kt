package com.spectra.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spectra.app.data.repository.CodeHistoryRepository
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.HistoryFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SavedViewModel(private val history: CodeHistoryRepository) : ViewModel() {

    private val _filter = MutableStateFlow(HistoryFilter.ALL)
    val filter: StateFlow<HistoryFilter> = _filter

    val items: StateFlow<List<CodeItem>> = _filter
        .flatMapLatest { history.observeFiltered(filter = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setFilter(value: HistoryFilter) {
        _filter.value = value
    }

    fun toggleFavorite(item: CodeItem) {
        viewModelScope.launch { history.toggleFavorite(item) }
    }

    fun delete(item: CodeItem) {
        viewModelScope.launch { history.delete(item.id) }
    }
}
