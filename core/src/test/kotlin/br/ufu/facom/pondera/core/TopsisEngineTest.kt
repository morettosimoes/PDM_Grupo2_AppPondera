package br.ufu.facom.pondera.core

import br.ufu.facom.pondera.core.engine.EvaluationExporter
import br.ufu.facom.pondera.core.engine.EvaluationRunner
import br.ufu.facom.pondera.core.engine.SensitivityAnalyzer
import br.ufu.facom.pondera.core.engine.TopsisEngine
import br.ufu.facom.pondera.core.model.CriterionType
import br.ufu.facom.pondera.core.model.DomainException
import br.ufu.facom.pondera.core.model.InconsistentJudgmentsException
import br.ufu.facom.pondera.core.model.TopsisInput
import br.ufu.facom.pondera.core.model.WarningType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TopsisEngineTest {
    private val tol = 1e-4

    @Test fun t02_roteiroRanking() {
        val input = TopsisInput(
            ReferenceScenarios.roteiroProducts, ReferenceScenarios.roteiroCriteria,
            ReferenceScenarios.roteiroValues, ReferenceScenarios.roteiroWeights.let { w -> val s = w.sum(); w.map { it / s } }
        )
        // Usa os pesos do próprio AhpEngine (sem arredondamento) para reproduzir o roteiro.
        val ahp = br.ufu.facom.pondera.core.engine.AhpEngine.calculate(ReferenceScenarios.roteiroMatrix)
        val out = TopsisEngine.evaluate(input.copy(weights = ahp.weights))
        val byId = out.results.associateBy { it.product.id }
        assertEquals(0.8419, byId.getValue("c").closenessCoefficient, tol)
        assertEquals(0.4365, byId.getValue("e").closenessCoefficient, tol)
        assertEquals(0.4068, byId.getValue("a").closenessCoefficient, tol)
        assertEquals(0.3423, byId.getValue("d").closenessCoefficient, tol)
        assertEquals(0.1570, byId.getValue("b").closenessCoefficient, tol)
        assertEquals(listOf("c", "e", "a", "d", "b"), out.results.map { it.product.id })
        assertEquals(listOf(1, 2, 3, 4, 5), out.results.map { it.rankPosition })
    }

    @Test fun t03_ponderaFullPipeline() {
        val report = EvaluationRunner.run(ReferenceScenarios.ponderaInput())
        val v = report.topsis.weighted   // ordem de entrada: A, B, C, D
        val expectedV = listOf(
            listOf(0.1265, 0.2132, 0.0885, 0.0771, 0.0375),
            listOf(0.0929, 0.1751, 0.2065, 0.0356, 0.0329),
            listOf(0.0787, 0.1100, 0.1327, 0.0504, 0.0282),
            listOf(0.0697, 0.1414, 0.1180, 0.0712, 0.0469)
        )
        expectedV.forEachIndexed { i, row -> row.forEachIndexed { j, e -> assertEquals(e, v[i][j], tol, "V[$i][$j]") } }
        val r = report.topsis.results
        assertEquals(listOf("b", "c", "d", "a"), r.map { it.product.id })
        val expected = listOf(Triple(0.0746, 0.1329, 0.6406), Triple(0.0911, 0.1158, 0.5598), Triple(0.1154, 0.0801, 0.4098), Triple(0.1625, 0.0576, 0.2616))
        expected.forEachIndexed { k, (sp, sm, cc) ->
            assertEquals(sp, r[k].distanceToIdeal, tol); assertEquals(sm, r[k].distanceToAntiIdeal, tol); assertEquals(cc, r[k].closenessCoefficient, tol)
        }
        assertTrue(report.topsis.warnings.isEmpty())
    }

    @Test fun costAndBenefitIdealsAreNotInverted() {
        val out = EvaluationRunner.run(ReferenceScenarios.ponderaInput()).topsis
        val cols = out.weighted
        // Desempenho (benefício): A+ = máximo; Preço (custo): A+ = mínimo.
        assertEquals(cols.maxOf { it[0] }, out.idealPositive[0], 1e-12)
        assertEquals(cols.minOf { it[0] }, out.idealNegative[0], 1e-12)
        assertEquals(cols.minOf { it[1] }, out.idealPositive[1], 1e-12)
        assertEquals(cols.maxOf { it[1] }, out.idealNegative[1], 1e-12)
    }

    @Test fun t07_zeroColumnNoNaN() {
        val crit = ReferenceScenarios.ponderaCriteria
        val vals = ReferenceScenarios.ponderaValues.map { it.toMutableList().also { r -> r[2] = 0.0 } }
        val out = TopsisEngine.evaluate(TopsisInput(ReferenceScenarios.ponderaProducts, crit, vals, listOf(0.2, 0.2, 0.2, 0.2, 0.2)))
        assertTrue(out.normalized.all { it[2] == 0.0 })
        assertTrue(out.results.all { it.closenessCoefficient.isFinite() })
        assertTrue(out.warnings.any { it.type == WarningType.ZERO_COLUMN && it.criterionId == "bateria" })
    }

    @Test fun t08_identicalAlternativesGiveZeroAndWarning() {
        val row = listOf(5.0, 5.0, 5.0, 5.0, 5.0)
        val out = TopsisEngine.evaluate(
            TopsisInput(ReferenceScenarios.ponderaProducts, ReferenceScenarios.ponderaCriteria, List(4) { row }, listOf(0.2, 0.2, 0.2, 0.2, 0.2))
        )
        assertTrue(out.results.all { it.closenessCoefficient == 0.0 })
        assertTrue(out.warnings.any { it.type == WarningType.INDISTINGUISHABLE })
        // Empate total: ordem estável de entrada.
        assertEquals(listOf("a", "b", "c", "d"), out.results.map { it.product.id })
    }

    @Test fun tieBreakPrefersSmallerSPlus() {
        // Dois critérios de benefício, 2 alternativas simétricas ⇒ CCi iguais; S⁺ também; ordem estável.
        val crit = ReferenceScenarios.ponderaCriteria.take(2).map { it.copy(type = CriterionType.BENEFIT) }
        val out = TopsisEngine.evaluate(
            TopsisInput(ReferenceScenarios.ponderaProducts.take(2), crit, listOf(listOf(1.0, 2.0), listOf(2.0, 1.0)), listOf(0.5, 0.5))
        )
        assertEquals(out.results[0].closenessCoefficient, out.results[1].closenessCoefficient, 1e-12)
        assertEquals(listOf("a", "b"), out.results.map { it.product.id })
    }

    @Test fun twoAlternativesWork() {
        val out = TopsisEngine.evaluate(
            TopsisInput(ReferenceScenarios.ponderaProducts.take(2), ReferenceScenarios.ponderaCriteria, ReferenceScenarios.ponderaValues.take(2), listOf(0.2, 0.2, 0.2, 0.2, 0.2))
        )
        assertEquals(2, out.results.size)
        assertEquals(1.0, out.results.first().closenessCoefficient + out.results.last().closenessCoefficient, 1e-9)
    }

    @Test fun topsisValidation() {
        val p = ReferenceScenarios.ponderaProducts
        val c = ReferenceScenarios.ponderaCriteria
        val v = ReferenceScenarios.ponderaValues
        val w = listOf(0.2, 0.2, 0.2, 0.2, 0.2)
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p.take(1), c, v.take(1), w)) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c.take(1), v.map { it.take(1) }, listOf(1.0))) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p + p.first(), c, v.plusElement(v.first()), w)) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c + c.first(), v.map { it + 1.0 }, w + 0.0)) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c, v.drop(1), w)) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c, v.map { it.drop(1) }, w)) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c, v.map { it.toMutableList().also { r -> r[0] = -1.0 } }, w)) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c, v.map { it.toMutableList().also { r -> r[0] = Double.NaN } }, w)) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c, v, w.drop(1))) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c, v, listOf(-0.2, 0.4, 0.4, 0.2, 0.2))) }
        assertFailsWith<DomainException> { TopsisEngine.evaluate(TopsisInput(p, c, v, listOf(0.3, 0.3, 0.3, 0.3, 0.3))) }
    }

    @Test fun runnerBlocksInconsistentJudgments() {
        val e = assertFailsWith<InconsistentJudgmentsException> {
            EvaluationRunner.run(ReferenceScenarios.ponderaInput(ReferenceScenarios.inconsistentJudgments))
        }
        assertFalse(e.ahp.isConsistent)
        assertTrue(e.message!!.contains("inconsistentes"))
    }

    @Test fun runnerRejectsEmptyAndIncompleteInputs() {
        val base = ReferenceScenarios.ponderaInput()
        assertFailsWith<DomainException> { EvaluationRunner.run(base.copy(products = emptyList())) }
        assertFailsWith<DomainException> { EvaluationRunner.run(base.copy(criteria = emptyList())) }
        assertFailsWith<DomainException> { EvaluationRunner.run(base.copy(judgments = base.judgments.drop(1))) }
        assertEquals(0.016, EvaluationRunner.previewAhp(5, base.judgments).consistencyRatio, 1e-3)
    }

    @Test fun t12_sensitivityTieBetweenBAndC() {
        val report = EvaluationRunner.run(ReferenceScenarios.ponderaInput())
        val point = SensitivityAnalyzer.simulate(report.topsisInput, report.topsis, 1, 0.3795)
        val cc = point.output.results.associateBy { it.product.id }
        assertEquals(0.604, cc.getValue("b").closenessCoefficient, 1e-3)
        assertEquals(0.604, cc.getValue("c").closenessCoefficient, 1e-3)
        assertEquals(1.0, point.weights.sum(), 1e-12)
        // O relatório original não é alterado.
        assertEquals(0.3289, report.topsisInput.weights[1], tol)
        // Abaixo do empate o vencedor continua B; acima, C.
        assertFalse(SensitivityAnalyzer.simulate(report.topsisInput, report.topsis, 1, 0.37).winnerChanged)
        val above = SensitivityAnalyzer.simulate(report.topsisInput, report.topsis, 1, 0.40)
        assertTrue(above.winnerChanged); assertEquals("c", above.newWinnerId)
    }

    @Test fun sensitivityKeepsProportionAndHandlesEdgeCases() {
        val w = listOf(0.5, 0.3, 0.2)
        val adj = SensitivityAnalyzer.adjustWeights(w, 0, 0.8)
        assertEquals(listOf(0.8, 0.12, 0.08).map { Math.round(it * 1e6) / 1e6 }, adj.map { Math.round(it * 1e6) / 1e6 })
        // Demais somam zero ⇒ divisão igual.
        val z = SensitivityAnalyzer.adjustWeights(listOf(1.0, 0.0, 0.0), 0, 0.4)
        assertEquals(listOf(0.4, 0.3, 0.3), z.map { Math.round(it * 1e6) / 1e6 })
        assertFailsWith<DomainException> { SensitivityAnalyzer.adjustWeights(w, 5, 0.5) }
        assertFailsWith<DomainException> { SensitivityAnalyzer.adjustWeights(w, 0, 1.5) }
        assertFailsWith<DomainException> { SensitivityAnalyzer.adjustWeights(w, 0, Double.NaN) }
    }

    @Test fun criticalWeightsFindsWhereWinnerChanges() {
        val report = EvaluationRunner.run(ReferenceScenarios.ponderaInput())
        val cw = SensitivityAnalyzer.criticalWeights(report.topsisInput, report.topsis, 1)
        assertNotNull(cw.upper)
        assertEquals(0.3795, cw.upper!!, 2e-3)
        // Para o critério Construção o vencedor pode nunca mudar em um dos lados.
        val other = SensitivityAnalyzer.criticalWeights(report.topsisInput, report.topsis, 4)
        assertTrue(other.lower == null || other.lower!! < report.topsisInput.weights[4])
    }

    @Test fun exporterContainsKeyInformation() {
        val report = EvaluationRunner.run(ReferenceScenarios.ponderaInput())
        val text = EvaluationExporter.toText(report, "14/11/2026 10:00")
        assertTrue(text.contains("Pondera"))
        assertTrue(text.contains("DEMONSTRATIVOS"))
        assertTrue(text.contains("1º B ultrabook"))
        assertTrue(text.contains("CCi 0,6406"))
        assertTrue(text.contains("consistente"))
        assertTrue(text.contains("depende dos pesos"))
        val real = EvaluationExporter.toText(report.copy(input = report.input.copy(demonstrative = false)), "x")
        assertFalse(real.contains("DEMONSTRATIVOS"))
    }

    @Test fun rnf05_tenCriteriaTwentyAlternativesUnder100ms() {
        val criteria = (1..10).map { j ->
            br.ufu.facom.pondera.core.model.Criterion(
                id = "c$j", categoryId = "perf", code = "C$j", name = "Critério $j",
                type = if (j % 2 == 0) CriterionType.COST else CriterionType.BENEFIT, unit = "u"
            )
        }
        val products = (1..20).map { i ->
            br.ufu.facom.pondera.core.model.Product(id = "p$i", categoryId = "perf", name = "Produto $i")
        }
        val values = (1..20).map { i -> (1..10).map { j -> (i * 10 + j).toDouble() } }
        val judgments = buildList {
            for (i in 0 until 10) for (j in i + 1 until 10) add(br.ufu.facom.pondera.core.model.Judgment(i, j, 1))
        }
        val input = br.ufu.facom.pondera.core.model.EvaluationInput("perf", "Desempenho", true, criteria, products, values, judgments)
        // Aquecimento rápido da JVM antes da medição.
        EvaluationRunner.run(input)
        val startNs = System.nanoTime()
        val report = EvaluationRunner.run(input)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        assertEquals(20, report.topsis.results.size)
        assertTrue(elapsedMs < 100.0, "Esperado < 100 ms, obtido $elapsedMs ms")
    }
}
