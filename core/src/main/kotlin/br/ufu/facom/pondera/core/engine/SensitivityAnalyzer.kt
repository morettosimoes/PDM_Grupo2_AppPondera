package br.ufu.facom.pondera.core.engine

import br.ufu.facom.pondera.core.model.DomainException
import br.ufu.facom.pondera.core.model.TopsisInput
import br.ufu.facom.pondera.core.model.TopsisOutput

/** Resultado de uma simulação de sensibilidade (RF13). Não é um novo julgamento AHP. */
data class SensitivityPoint(
    val criterionIndex: Int,
    val newWeight: Double,
    val weights: List<Double>,
    val output: TopsisOutput,
    val originalWinnerId: String,
    val newWinnerId: String
) {
    val winnerChanged: Boolean get() = originalWinnerId != newWinnerId
}

/** Pesos mais próximos (abaixo/acima do atual) em que o primeiro colocado muda; null se não muda em [0, 1]. */
data class CriticalWeights(val lower: Double?, val upper: Double?)

/**
 * Analisador de sensibilidade dos pesos para o TOPSIS (RF13).
 * Simula a variação do peso de um critério redistribuindo os demais proporcionalmente.
 */
object SensitivityAnalyzer {

    /**
     * Fixa o peso do critério [index] em [newWeight] e redistribui o restante mantendo a proporção relativa
     * dos demais (soma = 1). Se os demais somavam zero, divide igualmente.
     */
    fun adjustWeights(weights: List<Double>, index: Int, newWeight: Double): List<Double> {
        if (index !in weights.indices) throw DomainException("Critério inexistente para a análise de sensibilidade.")
        if (!newWeight.isFinite() || newWeight < 0.0 || newWeight > 1.0) throw DomainException("O peso deve estar entre 0 e 1.")
        val restOld = 1.0 - weights[index]
        val restNew = 1.0 - newWeight
        return weights.mapIndexed { k, w ->
            when {
                k == index -> newWeight
                restOld > 1e-12 -> w * restNew / restOld
                else -> restNew / (weights.size - 1)
            }
        }
    }

    /** Recalcula o TOPSIS com o peso ajustado, sem alterar [baseline]. */
    fun simulate(baseline: TopsisInput, baselineOutput: TopsisOutput, index: Int, newWeight: Double): SensitivityPoint {
        val adjusted = adjustWeights(baseline.weights, index, newWeight)
        val out = TopsisEngine.evaluate(baseline.copy(weights = adjusted))
        return SensitivityPoint(
            criterionIndex = index,
            newWeight = newWeight,
            weights = adjusted,
            output = out,
            originalWinnerId = baselineOutput.results.first().product.id,
            newWinnerId = out.results.first().product.id
        )
    }

    /** Varre o peso do critério em passos de [step] procurando onde o vencedor muda (resolução = [step]). */
    fun criticalWeights(baseline: TopsisInput, baselineOutput: TopsisOutput, index: Int, step: Double = 0.001): CriticalWeights {
        val current = baseline.weights[index]
        val winner = baselineOutput.results.first().product.id
        fun scan(direction: Int): Double? {
            var k = 1
            while (true) {
                val w = current + direction * k * step
                if (w < 0.0 || w > 1.0) return null
                val out = TopsisEngine.evaluate(baseline.copy(weights = adjustWeights(baseline.weights, index, w)))
                if (out.results.first().product.id != winner) return w
                k++
            }
        }
        return CriticalWeights(lower = scan(-1), upper = scan(+1))
    }
}
