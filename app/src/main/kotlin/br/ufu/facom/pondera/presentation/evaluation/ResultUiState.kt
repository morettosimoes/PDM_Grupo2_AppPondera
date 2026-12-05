package br.ufu.facom.pondera.presentation.evaluation

import br.ufu.facom.pondera.core.engine.CriticalWeights
import br.ufu.facom.pondera.core.engine.SensitivityAnalyzer
import br.ufu.facom.pondera.core.engine.SensitivityPoint
import br.ufu.facom.pondera.core.model.EvaluationReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Simulação de sensibilidade (RF13) sobre um relatório; não altera o relatório original. */
data class SensitivityUi(val point: SensitivityPoint, val critical: CriticalWeights)

/** Estado de resultado compartilhado pela avaliação recém-processada e pelo histórico reaberto. */
data class ResultUiState(
    val report: EvaluationReport,
    val createdAt: Long,
    val sensitivityCriterion: Int = 0,
    val sensitivityWeight: Double = report.topsisInput.weights[0],
    val sensitivity: SensitivityUi? = null
)

/** Calcula a simulação fora da Main Thread, reaproveitando [cachedCritical] se o critério não mudou. */
suspend fun computeSensitivity(
    report: EvaluationReport,
    index: Int,
    weight: Double,
    cachedCritical: CriticalWeights? = null
): SensitivityUi = withContext(Dispatchers.Default) {
    SensitivityUi(
        point = SensitivityAnalyzer.simulate(report.topsisInput, report.topsis, index, weight),
        critical = cachedCritical ?: SensitivityAnalyzer.criticalWeights(report.topsisInput, report.topsis, index)
    )
}
