package br.ufu.facom.pondera.presentation.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.facom.pondera.data.repository.CatalogRepository
import br.ufu.facom.pondera.domain.Catalog
import br.ufu.facom.pondera.domain.CatalogSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CatalogUiState {
    data object Idle : CatalogUiState
    data object Loading : CatalogUiState
    data class Success(val catalog: Catalog, val source: CatalogSource) : CatalogUiState
    data class Error(val message: String) : CatalogUiState
}

/** Carrega o catálogo uma vez e o expõe via StateFlow; escopo da Activity (compartilhado entre telas). */
class CatalogViewModel(private val repository: CatalogRepository) : ViewModel() {
    private val _state = MutableStateFlow<CatalogUiState>(CatalogUiState.Idle)
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        if (_state.value is CatalogUiState.Loading) return
        _state.value = CatalogUiState.Loading
        viewModelScope.launch {
            repository.loadCatalog().fold(
                onSuccess = { _state.value = CatalogUiState.Success(it.catalog, it.source) },
                onFailure = { _state.value = CatalogUiState.Error(it.message ?: "Erro ao carregar o catálogo.") }
            )
        }
    }
}
