package br.ufu.facom.pondera.core.model

import br.ufu.facom.pondera.core.engine.AhpEngine

/** Erro de domínio com mensagem pensada para ser exibida ao usuário (explica o problema e como corrigir). */
open class DomainException(message: String) : IllegalArgumentException(message)

/** Lançada quando se tenta processar o ranking com RC > 0,10 (RN01). */
class InconsistentJudgmentsException(val ahp: AhpResult) : DomainException(
    "Os julgamentos são inconsistentes (RC = %.4f > %.2f). Revise o par destacado na comparação de critérios."
        .format(java.util.Locale.ROOT, ahp.consistencyRatio, AhpEngine.RC_LIMIT)
)

/** Natureza do critério: BENEFIT (quanto maior, melhor) ou COST (quanto menor, melhor). */
enum class CriterionType { BENEFIT, COST }

data class Category(
    val id: String,
    val name: String,
    val description: String,
    val iconKey: String = "",
    /** RN09: dados fictícios devem ser exibidos como "Demonstrativo". */
    val demonstrative: Boolean = true
)

data class Criterion(
    val id: String,
    val categoryId: String,
    val code: String,
    val name: String,
    val type: CriterionType,
    val unit: String,
    val description: String = ""
)

data class Product(
    val id: String,
    val categoryId: String,
    val name: String,
    val model: String = "",
    val manufacturer: String = "",
    val description: String = "",
    val imageUrl: String? = null
)

/** Valor de um produto em um critério (não é propriedade rígida de [Product]). */
data class ProductValue(val productId: String, val criterionId: String, val value: Double)

/**
 * Julgamento de Saaty entre os critérios [i] e [j] (índices, com i < j).
 * [value] é a intensidade (1–9); [favorsFirst] indica se o critério i é o mais importante.
 * Com value = 1 (igualdade) a direção é irrelevante.
 */
data class Judgment(val i: Int, val j: Int, val value: Int, val favorsFirst: Boolean = true) {
    init {
        if (i < 0 || j <= i) throw DomainException("Par de critérios inválido ($i, $j): é preciso i < j.")
        if (value !in 1..9) throw DomainException("Valor de Saaty $value fora da escala 1–9.")
    }

    /** Valor a_ij da matriz de comparação pareada (o recíproco a_ji = 1 / a_ij é gerado pelo motor). */
    val matrixEntry: Double get() = if (value == 1 || favorsFirst) value.toDouble() else 1.0 / value
}

/** Par com maior desvio |ln(a_ij) − ln(w_i/w_j)| (RF10). */
data class InconsistentPair(
    val i: Int,
    val j: Int,
    val error: Double,
    /** a_ij informado. */
    val judged: Double,
    /** Razão w_i / w_j implícita nos pesos (valor "sugerido"). */
    val suggested: Double
)

data class AhpResult(
    val matrix: List<List<Double>>,
    val weights: List<Double>,
    val lambdaMax: Double,
    val consistencyIndex: Double,
    val randomIndex: Double,
    val consistencyRatio: Double,
    val mostInconsistentPair: InconsistentPair?
) {
    /** RN01: aceita somente quando RC ≤ 0,10. */
    val isConsistent: Boolean get() = consistencyRatio <= AhpEngine.RC_LIMIT
}

data class EvaluationResult(
    val product: Product,
    /** S⁺ (d⁺ no roteiro). */
    val distanceToIdeal: Double,
    /** S⁻ (d⁻ no roteiro). */
    val distanceToAntiIdeal: Double,
    /** CCi: maior = mais próximo da solução ideal. */
    val closenessCoefficient: Double,
    val rankPosition: Int
)

enum class WarningType { ZERO_COLUMN, INDISTINGUISHABLE }

data class TopsisWarning(val type: WarningType, val criterionId: String?, val message: String)

data class TopsisInput(
    val products: List<Product>,
    val criteria: List<Criterion>,
    /** values[i][j] = valor do produto i no critério j. */
    val values: List<List<Double>>,
    val weights: List<Double>
)

data class TopsisOutput(
    /** Matriz normalizada R (m × n), na ordem dos produtos de entrada. */
    val normalized: List<List<Double>>,
    /** Matriz ponderada V (m × n), na ordem dos produtos de entrada. */
    val weighted: List<List<Double>>,
    val idealPositive: List<Double>,
    val idealNegative: List<Double>,
    /** Resultados já ordenados (posição 1 primeiro). */
    val results: List<EvaluationResult>,
    val warnings: List<TopsisWarning>
)

/** Dados completos de uma avaliação (suficientes para reproduzi-la; usados também pelo histórico). */
data class EvaluationInput(
    val categoryId: String,
    val categoryName: String,
    val demonstrative: Boolean,
    val criteria: List<Criterion>,
    val products: List<Product>,
    val values: List<List<Double>>,
    val judgments: List<Judgment>
)

data class EvaluationReport(
    val input: EvaluationInput,
    val ahp: AhpResult,
    val topsisInput: TopsisInput,
    val topsis: TopsisOutput
)
