package br.ufu.facom.pondera.core.engine

import br.ufu.facom.pondera.core.model.CriterionType
import br.ufu.facom.pondera.core.model.DomainException
import br.ufu.facom.pondera.core.model.EvaluationResult
import br.ufu.facom.pondera.core.model.TopsisInput
import br.ufu.facom.pondera.core.model.TopsisOutput
import br.ufu.facom.pondera.core.model.TopsisWarning
import br.ufu.facom.pondera.core.model.WarningType
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt

/**
 * Motor TOPSIS — Kotlin puro.
 *
 * Ordenação (RN06): CCi decrescente; empate numérico (CCi arredondado a 1e-9) → menor S⁺; persistindo,
 * mantém a ordem de entrada dos produtos (ordenação estável, determinística).
 */
object TopsisEngine {
    /** Granularidade para considerar dois CCi empatados. */
    const val TIE_TOLERANCE = 1e-9
    private const val WEIGHT_SUM_TOLERANCE = 1e-6

    /**
     * Executa o TOPSIS.
     * @throws DomainException para entradas inválidas (menos de 2 alternativas, critérios fora de 2..10,
     * valores negativos/não finitos, dimensões incoerentes, ids duplicados, pesos que não somam 1).
     */
    fun evaluate(input: TopsisInput): TopsisOutput {
        val products = input.products
        val criteria = input.criteria
        val m = products.size
        val n = criteria.size
        validate(input)

        val warnings = mutableListOf<TopsisWarning>()
        val x = input.values

        // 1) Normalização vetorial por coluna; coluna nula => zeros + aviso (RN08).
        val norms = DoubleArray(n) { j -> sqrt((0 until m).sumOf { i -> x[i][j] * x[i][j] }) }
        for (j in 0 until n) if (norms[j] == 0.0) {
            warnings += TopsisWarning(
                WarningType.ZERO_COLUMN, criteria[j].id,
                "Todos os valores do critério \"${criteria[j].name}\" são zero; ele foi ignorado na normalização. Revise os valores informados."
            )
        }
        val r = List(m) { i -> List(n) { j -> if (norms[j] == 0.0) 0.0 else x[i][j] / norms[j] } }

        // 2) Matriz ponderada V.
        val v = List(m) { i -> List(n) { j -> r[i][j] * input.weights[j] } }

        // 3) Soluções ideais respeitando benefício/custo (RN05).
        val aPlus = List(n) { j ->
            val col = v.map { it[j] }
            if (criteria[j].type == CriterionType.BENEFIT) col.max() else col.min()
        }
        val aMinus = List(n) { j ->
            val col = v.map { it[j] }
            if (criteria[j].type == CriterionType.BENEFIT) col.min() else col.max()
        }

        // 4) Distâncias e 5) coeficiente.
        val sPlus = DoubleArray(m) { i -> sqrt((0 until n).sumOf { j -> (v[i][j] - aPlus[j]).let { it * it } }) }
        val sMinus = DoubleArray(m) { i -> sqrt((0 until n).sumOf { j -> (v[i][j] - aMinus[j]).let { it * it } }) }
        val cc = DoubleArray(m) { i ->
            val s = sPlus[i] + sMinus[i]
            if (s == 0.0) 0.0 else sMinus[i] / s
        }
        if ((0 until m).any { sPlus[it] + sMinus[it] == 0.0 }) {
            warnings += TopsisWarning(
                WarningType.INDISTINGUISHABLE, null,
                "As alternativas são indistinguíveis nos critérios informados (S⁺ + S⁻ = 0); CCi foi definido como 0."
            )
        }

        // 6) Ordenação determinística.
        val order = (0 until m).sortedWith(
            compareByDescending<Int> { round(cc[it] / TIE_TOLERANCE) }.thenBy { sPlus[it] }
        )
        val results = order.mapIndexed { pos, i ->
            EvaluationResult(products[i], sPlus[i], sMinus[i], cc[i], pos + 1)
        }
        return TopsisOutput(r, v, aPlus, aMinus, results, warnings)
    }

    private fun validate(input: TopsisInput) {
        val m = input.products.size
        val n = input.criteria.size
        if (m < 2) throw DomainException("É preciso ao menos 2 alternativas (informado: $m).")
        if (n < AhpEngine.MIN_CRITERIA || n > AhpEngine.MAX_CRITERIA) {
            throw DomainException("São aceitos de ${AhpEngine.MIN_CRITERIA} a ${AhpEngine.MAX_CRITERIA} critérios (informado: $n).")
        }
        if (input.products.map { it.id }.toSet().size != m) throw DomainException("Há produtos com identificador duplicado.")
        if (input.criteria.map { it.id }.toSet().size != n) throw DomainException("Há critérios duplicados na categoria.")
        if (input.values.size != m || input.values.any { it.size != n }) {
            throw DomainException("A matriz de decisão deve ter um valor para cada produto em cada critério ($m × $n).")
        }
        for (row in input.values) for (value in row) {
            if (!value.isFinite()) throw DomainException("Os valores devem ser números finitos.")
            if (value < 0.0) throw DomainException("Valores negativos não são aceitos; corrija os valores informados.")
        }
        if (input.weights.size != n) throw DomainException("O número de pesos (${input.weights.size}) deve ser igual ao de critérios ($n).")
        if (input.weights.any { !it.isFinite() || it < 0.0 }) throw DomainException("Os pesos devem ser finitos e não negativos.")
        if (abs(input.weights.sum() - 1.0) > WEIGHT_SUM_TOLERANCE) throw DomainException("Os pesos devem somar 1.")
    }
}
