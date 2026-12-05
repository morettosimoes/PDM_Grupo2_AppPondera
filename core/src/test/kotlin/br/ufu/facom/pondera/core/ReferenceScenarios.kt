package br.ufu.facom.pondera.core

import br.ufu.facom.pondera.core.model.Criterion
import br.ufu.facom.pondera.core.model.CriterionType
import br.ufu.facom.pondera.core.model.EvaluationInput
import br.ufu.facom.pondera.core.model.Judgment
import br.ufu.facom.pondera.core.model.Product

/** Cenários de referência (seção 8 do prompt mestre), separados do catálogo do aplicativo. */
object ReferenceScenarios {

    private fun crit(id: String, name: String, type: CriterionType, cat: String = "ref") =
        Criterion(id, cat, id.uppercase(), name, type, "")

    private fun prod(id: String, name: String, cat: String = "ref") = Product(id, cat, name)

    // ---- Roteiro oficial (T01/T02): 5 produtos × 8 critérios -----------------------------------
    val roteiroCriteria = listOf(
        crit("preco", "Preço", CriterionType.COST),
        crit("desempenho", "Desempenho (CPU)", CriterionType.BENEFIT),
        crit("ram", "RAM", CriterionType.BENEFIT),
        crit("armaz", "Armazenamento", CriterionType.BENEFIT),
        crit("bateria", "Bateria", CriterionType.BENEFIT),
        crit("tela", "Tela", CriterionType.BENEFIT),
        crit("peso", "Peso/Portabilidade", CriterionType.COST),
        crit("suporte", "Suporte/Garantia", CriterionType.BENEFIT)
    )

    /** Matriz 8×8 transcrita do Kotlin de exemplo do roteiro (ordem de [roteiroCriteria]). */
    val roteiroMatrix: Array<DoubleArray> = arrayOf(
        doubleArrayOf(1.0, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 2.0, 3.0, 4.0),
        doubleArrayOf(3.0, 1.0, 2.0, 3.0, 4.0, 3.0, 5.0, 5.0),
        doubleArrayOf(2.0, 1.0 / 2, 1.0, 2.0, 3.0, 2.0, 4.0, 4.0),
        doubleArrayOf(1.0, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 1.0, 3.0, 3.0),
        doubleArrayOf(1.0 / 2, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0, 1.0 / 2, 2.0, 2.0),
        doubleArrayOf(1.0 / 2, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 1.0, 3.0, 3.0),
        doubleArrayOf(1.0 / 3, 1.0 / 5, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0 / 3, 1.0, 1.0),
        doubleArrayOf(1.0 / 4, 1.0 / 5, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0 / 3, 1.0, 1.0)
    )
    val roteiroWeights = listOf(0.1317, 0.2974, 0.1960, 0.1165, 0.0683, 0.1068, 0.0424, 0.0409)
    val roteiroProducts = listOf("A", "B", "C", "D", "E").map { prod(it.lowercase(), "Produto $it") }
    val roteiroValues = listOf(
        listOf(4200.0, 8500.0, 16.0, 512.0, 9.0, 8.0, 1.4, 2.0),
        listOf(3600.0, 6200.0, 8.0, 256.0, 11.0, 6.0, 1.8, 1.0),
        listOf(5300.0, 9800.0, 32.0, 1024.0, 7.0, 9.0, 1.6, 3.0),
        listOf(3900.0, 7000.0, 16.0, 512.0, 10.0, 7.0, 1.3, 2.0),
        listOf(4800.0, 9100.0, 16.0, 512.0, 8.0, 9.0, 1.9, 3.0)
    )

    // ---- Exemplo demonstrativo da Pondera (T03) ------------------------------------------------
    val ponderaCriteria = listOf(
        crit("desempenho", "Desempenho", CriterionType.BENEFIT),
        crit("preco", "Preço", CriterionType.COST),
        crit("bateria", "Bateria", CriterionType.BENEFIT),
        crit("peso", "Peso", CriterionType.COST),
        crit("construcao", "Construção", CriterionType.BENEFIT)
    )

    /** Índices: 0 Desempenho, 1 Preço, 2 Bateria, 3 Peso, 4 Construção. i < j; favorsFirst = o critério i vence. */
    val ponderaJudgments = listOf(
        Judgment(0, 1, 2, favorsFirst = false),  // Preço 2
        Judgment(1, 2, 1),                       // Preço × Bateria: iguais
        Judgment(1, 3, 3, favorsFirst = true),   // Preço 3
        Judgment(1, 4, 4, favorsFirst = true),   // Preço 4
        Judgment(0, 2, 2, favorsFirst = false),  // Bateria 2
        Judgment(2, 3, 2, favorsFirst = true),   // Bateria 2
        Judgment(2, 4, 3, favorsFirst = true),   // Bateria 3
        Judgment(0, 3, 2, favorsFirst = true),   // Desempenho 2
        Judgment(0, 4, 3, favorsFirst = true),   // Desempenho 3
        Judgment(3, 4, 2, favorsFirst = true)    // Peso 2
    )
    val ponderaProducts = listOf(
        prod("a", "A workstation"), prod("b", "B ultrabook"), prod("c", "C intermediário"), prod("d", "D robusto")
    )
    val ponderaValues = listOf(
        listOf(9800.0, 9500.0, 6.0, 2.6, 8.0),
        listOf(7200.0, 7800.0, 14.0, 1.2, 7.0),
        listOf(6100.0, 4900.0, 9.0, 1.7, 6.0),
        listOf(5400.0, 6300.0, 8.0, 2.4, 10.0)
    )

    fun ponderaInput(judgments: List<Judgment> = ponderaJudgments) = EvaluationInput(
        categoryId = "ref", categoryName = "Referência T03", demonstrative = true,
        criteria = ponderaCriteria, products = ponderaProducts, values = ponderaValues, judgments = judgments
    )

    // ---- T04: matriz inconsistente, expressa como julgamentos ----------------------------------
    val inconsistentJudgments = listOf(
        Judgment(0, 1, 3, true), Judgment(0, 2, 5, false), Judgment(0, 3, 1), Judgment(0, 4, 1),
        Judgment(1, 2, 5, true), Judgment(1, 3, 1), Judgment(1, 4, 3, false),
        Judgment(2, 3, 1), Judgment(2, 4, 1), Judgment(3, 4, 3, true)
    )
    val inconsistentMatrix: Array<DoubleArray> = arrayOf(
        doubleArrayOf(1.0, 3.0, 1.0 / 5, 1.0, 1.0),
        doubleArrayOf(1.0 / 3, 1.0, 5.0, 1.0, 1.0 / 3),
        doubleArrayOf(5.0, 1.0 / 5, 1.0, 1.0, 1.0),
        doubleArrayOf(1.0, 1.0, 1.0, 1.0, 3.0),
        doubleArrayOf(1.0, 3.0, 1.0, 1.0 / 3, 1.0)
    )
}
