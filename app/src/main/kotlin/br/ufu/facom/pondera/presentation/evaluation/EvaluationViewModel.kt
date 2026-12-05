package br.ufu.facom.pondera.presentation.evaluation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.facom.pondera.core.engine.EvaluationRunner
import br.ufu.facom.pondera.core.model.AhpResult
import br.ufu.facom.pondera.core.model.EvaluationInput
import br.ufu.facom.pondera.core.model.Judgment
import br.ufu.facom.pondera.data.repository.HistoryRepository
import br.ufu.facom.pondera.domain.CategoryData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal

data class EvaluationUiState(
    val data: CategoryData? = null,
    /** Um julgamento por par (i < j), na ordem de [pairsOf]. */
    val judgments: List<Judgment> = emptyList(),
    val ahp: AhpResult? = null,
    /** Textos digitados, chave "produto|critério". */
    val valueTexts: Map<String, String> = emptyMap(),
    val valuesStep: Int = 0,
    val processing: Boolean = false,
    val error: String? = null,
    val result: ResultUiState? = null
) {
    val criteriaCount: Int get() = data?.criteria?.size ?: 0
    /** RN01: o avanço da tela AHP exige RC ≤ 0,10. */
    val canAdvanceFromAhp: Boolean get() = ahp?.isConsistent == true

    fun textOf(productId: String, criterionId: String): String = valueTexts[key(productId, criterionId)].orEmpty()
    fun errorOf(productId: String, criterionId: String): String? = validateText(textOf(productId, criterionId))

    fun isStepValid(step: Int): Boolean {
        val d = data ?: return false
        val c = d.criteria.getOrNull(step) ?: return false
        return d.products.all { errorOf(it.id, c.id) == null }
    }

    fun allValuesValid(): Boolean = data?.criteria?.indices?.all { isStepValid(it) } == true

    companion object {
        fun key(productId: String, criterionId: String) = "$productId|$criterionId"

        /** Pares independentes i < j, em ordem estável. */
        fun pairsOf(n: Int): List<Pair<Int, Int>> = buildList { for (i in 0 until n) for (j in i + 1 until n) add(i to j) }

        /** Aceita vírgula ou ponto decimal; rejeita vazio, não numérico, infinito, NaN e negativos. */
        fun parseValue(text: String): Double? {
            val v = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
            return if (v.isFinite() && v >= 0.0) v else null
        }

        fun validateText(text: String): String? = when {
            text.isBlank() -> "Informe um valor."
            parseValue(text) == null -> "Use um número maior ou igual a zero (vírgula para decimais)."
            else -> null
        }

        fun formatPlain(v: Double): String = BigDecimal.valueOf(v).stripTrailingZeros().toPlainString().replace('.', ',')
    }
}

sealed interface EvaluationEvent {
    data object GoToRanking : EvaluationEvent
}

/**
 * Estado da avaliação, compartilhado por todas as telas do grafo de navegação "evaluation".
 * Mantém julgamentos e valores ao avançar/voltar e ao girar a tela. Cálculos rodam em Dispatchers.Default.
 */
class EvaluationViewModel(private val history: HistoryRepository) : ViewModel() {
    private val _state = MutableStateFlow(EvaluationUiState())
    val state: StateFlow<EvaluationUiState> = _state.asStateFlow()

    private val _events = Channel<EvaluationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var ahpJob: Job? = null
    private var sensitivityJob: Job? = null

    /** Inicia (ou mantém, se já for a mesma categoria) a avaliação. */
    fun start(data: CategoryData) {
        if (_state.value.data?.category?.id == data.category.id) return
        val n = data.criteria.size
        val judgments = EvaluationUiState.pairsOf(n).map { (i, j) -> Judgment(i, j, 1) }
        val texts = buildMap {
            for (p in data.products) for (c in data.criteria) {
                put(EvaluationUiState.key(p.id, c.id), EvaluationUiState.formatPlain(data.valueOf(p.id, c.id)))
            }
        }
        _state.value = EvaluationUiState(data = data, judgments = judgments, valueTexts = texts)
        recomputeAhp()
    }

    /** Posição do controle: 0 = iguais; negativo favorece o 1º critério; positivo favorece o 2º (|pos|+1 = valor de Saaty). */
    fun setJudgment(pairIndex: Int, sliderPosition: Int) {
        val s = _state.value
        val old = s.judgments.getOrNull(pairIndex) ?: return
        val new = Judgment(old.i, old.j, if (sliderPosition == 0) 1 else kotlin.math.abs(sliderPosition) + 1, sliderPosition <= 0)
        _state.update { it.copy(judgments = it.judgments.toMutableList().also { l -> l[pairIndex] = new }, ahp = null, result = null, error = null) }
        recomputeAhp()
    }

    private fun recomputeAhp() {
        ahpJob?.cancel()
        val s = _state.value
        val n = s.criteriaCount
        val js = s.judgments
        ahpJob = viewModelScope.launch {
            val r = withContext(Dispatchers.Default) { runCatching { EvaluationRunner.previewAhp(n, js) } }
            _state.update { it.copy(ahp = r.getOrNull(), error = r.exceptionOrNull()?.message) }
        }
    }

    fun setValue(productId: String, criterionId: String, text: String) {
        _state.update { it.copy(valueTexts = it.valueTexts + (EvaluationUiState.key(productId, criterionId) to text), result = null, error = null) }
    }

    fun nextStep() = _state.update { if (it.isStepValid(it.valuesStep)) it.copy(valuesStep = minOf(it.valuesStep + 1, maxOf(it.criteriaCount - 1, 0))) else it }
    fun previousStep() = _state.update { it.copy(valuesStep = maxOf(it.valuesStep - 1, 0)) }
    fun setStep(step: Int) = _state.update { it.copy(valuesStep = step.coerceIn(0, maxOf(it.criteriaCount - 1, 0))) }

    /** Revalida tudo no motor e, se tudo certo, salva no histórico e navega ao ranking. Ignora toques repetidos. */
    fun process() {
        val s = _state.value
        val d = s.data ?: return
        if (s.processing) return
        if (!s.allValuesValid()) {
            _state.update { it.copy(error = "Há valores inválidos. Volte às telas de valores e corrija os campos destacados.") }
            return
        }
        _state.update { it.copy(processing = true, error = null) }
        val input = EvaluationInput(
            categoryId = d.category.id,
            categoryName = d.category.name,
            demonstrative = d.category.demonstrative,
            criteria = d.criteria,
            products = d.products,
            values = d.products.map { p -> d.criteria.map { c -> EvaluationUiState.parseValue(s.textOf(p.id, c.id)) ?: 0.0 } },
            judgments = s.judgments
        )
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) { runCatching { EvaluationRunner.run(input) } }
            outcome.onSuccess { report ->
                val savedAt = System.currentTimeMillis()
                runCatching { history.save(report) } // falha ao salvar o histórico não impede o resultado
                val sens = computeSensitivity(report, 0, report.topsisInput.weights[0])
                _state.update { it.copy(processing = false, result = ResultUiState(report, savedAt, 0, report.topsisInput.weights[0], sens)) }
                _events.send(EvaluationEvent.GoToRanking)
            }.onFailure { e ->
                _state.update { it.copy(processing = false, error = e.message ?: "Não foi possível processar a avaliação.") }
            }
        }
    }

    fun updateSensitivity(criterionIndex: Int, weight: Double) {
        val r = _state.value.result ?: return
        val cachedCritical = if (r.sensitivityCriterion == criterionIndex) r.sensitivity?.critical else null
        _state.update { st ->
            st.result?.let { st.copy(result = it.copy(sensitivityCriterion = criterionIndex, sensitivityWeight = weight)) } ?: st
        }
        sensitivityJob?.cancel()
        sensitivityJob = viewModelScope.launch {
            val sens = runCatching { computeSensitivity(r.report, criterionIndex, weight, cachedCritical) }.getOrNull()
            _state.update { st -> st.result?.let { st.copy(result = it.copy(sensitivity = sens)) } ?: st }
        }
    }

    fun selectSensitivityCriterion(index: Int) {
        val r = _state.value.result ?: return
        updateSensitivity(index, r.report.topsisInput.weights[index])
    }

    /** Descarta a avaliação em andamento ("Nova avaliação"). */
    fun reset() {
        ahpJob?.cancel(); sensitivityJob?.cancel()
        _state.value = EvaluationUiState()
    }
}
