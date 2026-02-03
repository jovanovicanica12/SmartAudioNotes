package com.example.san.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.san.data.db.NoteWithTags
import com.example.san.domain.usecase.ObserveNotes
import kotlinx.coroutines.flow.*

data class HomeUiState(
    val pretraga: String = "",
    val notes: List<NoteWithTags> = emptyList()
)

class HomeViewModel(
    private val observeNotes: ObserveNotes
) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<HomeUiState> =
        query
            .debounce(200)
            .distinctUntilChanged()
            .flatMapLatest { q ->
                observeNotes(q).map { list -> HomeUiState(pretraga = q, notes = list) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onPretragaChange(v: String) {
        query.value = v
    }
}