package br.ufu.facom.pondera.core.engine

import br.ufu.facom.pondera.core.model.CriterionType
import br.ufu.facom.pondera.core.model.EvaluationReport
import java.util.Locale

/** Gera o texto compartilhável do resultado (RF12). Independente de Android. */
object EvaluationExporter {
    private val PT_BR = Locale.forLanguageTag("pt-BR")

    private fun f(v: Double, d: Int = 4) = String.format(PT_BR, "%.${d}f", v)

    /** Formata o relatório completo (pesos AHP, consistência e ranking TOPSIS) em texto legível. */
    fun toText(report: EvaluationReport, dateText: String): String {
        val input = report.input
        val sb = StringBuilder()
        sb.appendLine("Pondera — avaliação AHP-TOPSIS")
        sb.appendLine("Categoria: ${input.categoryName}")
        sb.appendLine("Data: $dateText")
        if (input.demonstrative) sb.appendLine("ATENÇÃO: dados DEMONSTRATIVOS (fictícios).")
        sb.appendLine()
        sb.appendLine("Pesos dos critérios (AHP):")
        input.criteria.forEachIndexed { j, c ->
            sb.appendLine("- ${c.name} (${if (c.type == CriterionType.BENEFIT) "benefício" else "custo"}): ${f(report.ahp.weights[j] * 100, 1)}%")
        }
        val rc = report.ahp.consistencyRatio
        sb.appendLine("λmax = ${f(report.ahp.lambdaMax)}; IC = ${f(report.ahp.consistencyIndex)}; RC = ${f(rc)} (${if (report.ahp.isConsistent) "consistente" else "inconsistente"})")
        sb.appendLine()
        sb.appendLine("Ranking TOPSIS (maior CCi = mais próximo da solução ideal):")
        for (r in report.topsis.results) {
            sb.appendLine("${r.rankPosition}º ${r.product.name} — CCi ${f(r.closenessCoefficient)} | S⁺ ${f(r.distanceToIdeal)} | S⁻ ${f(r.distanceToAntiIdeal)}")
        }
        sb.appendLine()
        sb.appendLine("Observação: a classificação depende dos pesos e dos valores informados.")
        return sb.toString()
    }
}
