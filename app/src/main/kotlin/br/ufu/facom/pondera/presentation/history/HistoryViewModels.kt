package br.ufu.facom.pondera.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.facom.pondera.data.repository.HistoryRepository
import br.ufu.facom.pondera.domain.HistoryItem
import br.ufu.facom.pondera.presentation.evaluation.ResultUiState
import br.ufu.facom.pondera.presentation.evaluation.computeSensitivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {
    /** null enquanto carrega; lista vazia = estado vazio. */
    val items: StateFlow<List<HistoryItem>?> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }
}

sealed interface HistoryDetailUiState {
    data object Loading : HistoryDetailUiState
    data class Success(val result: ResultUiState) : HistoryDetailUiState
    data class Error(val message: String) : HistoryDetailUiState
}

/** Reabre uma avaliação salva, recalculando-a a partir do snapshot. */
class HistoryDetailViewModel(private val repository: HistoryRepository, private val id: Long) : ViewModel() {
    private val _state = MutableStateFlow<HistoryDetailUiState>(HistoryDetailUiState.Loading)
    val state: StateFlow<HistoryDetailUiState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            val entry = runCatching { repository.get(id) }
            val e = entry.getOrNull()
            if (e == null) {
                _state.value = HistoryDetailUiState.Error(entry.exceptionOrNull()?.message ?: "Avaliação não encontrada.")
            } else {
                val w = e.report.topsisInput.weights[0]
                val sens = runCatching { computeSensitivity(e.report, 0, w) }.getOrNull()
                _state.value = HistoryDetailUiState.Success(ResultUiState(e.report, e.createdAt, 0, w, sens))
            }
        }
    }

    fun updateSensitivity(index: Int, weight: Double) {
        val cur = (_state.value as? HistoryDetailUiState.Success)?.result ?: return
        val cachedCritical = if (cur.sensitivityCriterion == index) cur.sensitivity?.critical else null
        _state.update { st ->
            (st as? HistoryDetailUiState.Success)?.let {
                HistoryDetailUiState.Success(it.result.copy(sensitivityCriterion = index, sensitivityWeight = weight))
            } ?: st
        }
        job?.cancel()
        job = viewModelScope.launch {
            val sens = runCatching { computeSensitivity(cur.report, index, weight, cachedCritical) }.getOrNull()
            _state.update { st -> (st as? HistoryDetailUiState.Success)?.let { HistoryDetailUiState.Success(it.result.copy(sensitivity = sens)) } ?: st }
        }
    }

    fun selectCriterion(index: Int) {
        val cur = (_state.value as? HistoryDetailUiState.Success)?.result ?: return
        updateSensitivity(index, cur.report.topsisInput.weights[index])
    }
}
