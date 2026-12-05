package br.ufu.facom.pondera.core

import br.ufu.facom.pondera.core.engine.AhpEngine
import br.ufu.facom.pondera.core.model.DomainException
import br.ufu.facom.pondera.core.model.Judgment
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AhpEngineTest {
    private val tol = 1e-4

    @Test fun t01_roteiro8x8() {
        val r = AhpEngine.calculate(ReferenceScenarios.roteiroMatrix)
        ReferenceScenarios.roteiroWeights.forEachIndexed { i, w -> assertEquals(w, r.weights[i], tol, "peso $i") }
        assertEquals(8.1467, r.lambdaMax, tol)
        assertEquals(0.0149, r.consistencyRatio, tol)
        assertEquals(1.41, r.randomIndex, 1e-12)
        assertEquals(1.0, r.weights.sum(), 1e-12)
        assertTrue(r.isConsistent)
    }

    @Test fun t03_ponderaAhp() {
        val r = AhpEngine.calculate(5, ReferenceScenarios.ponderaJudgments)
        assertEquals(5.0717, r.lambdaMax, tol)
        assertEquals(0.0179, r.consistencyIndex, tol)
        assertEquals(1.12, r.randomIndex, 1e-12)
        assertEquals(0.0160, r.consistencyRatio, tol)
        val expected = listOf(0.1889, 0.3289, 0.2863, 0.1217, 0.0741)
        expected.forEachIndexed { i, w -> assertEquals(w, r.weights[i], tol) }
        assertTrue(r.isConsistent)
    }

    @Test fun t04_inconsistentMatrix() {
        val viaMatrix = AhpEngine.calculate(ReferenceScenarios.inconsistentMatrix)
        assertEquals(0.445, viaMatrix.consistencyRatio, 0.001)
        assertFalse(viaMatrix.isConsistent)
        val viaJudgments = AhpEngine.calculate(5, ReferenceScenarios.inconsistentJudgments)
        assertEquals(viaMatrix.consistencyRatio, viaJudgments.consistencyRatio, 1e-12)
        val pair = assertNotNull(viaJudgments.mostInconsistentPair)
        assertTrue(pair.i < pair.j)
        assertTrue(pair.error > 0.0)
    }

    @Test fun t05_nonReciprocalMatrixFails() {
        val m = arrayOf(doubleArrayOf(1.0, 3.0), doubleArrayOf(3.0, 1.0))
        assertFailsWith<IllegalArgumentException> { AhpEngine.calculate(m) }
    }

    @Test fun t06_twoCriteriaAlwaysConsistent() {
        val r = AhpEngine.calculate(arrayOf(doubleArrayOf(1.0, 3.0), doubleArrayOf(1.0 / 3, 1.0)))
        assertEquals(0.0, r.randomIndex)
        assertEquals(0.0, r.consistencyRatio)
        assertTrue(r.isConsistent)
        assertEquals(0.75, r.weights[0], 1e-12)
    }

    @Test fun t09_elevenCriteriaFails() {
        val m = Array(11) { DoubleArray(11) { 1.0 } }
        val e = assertFailsWith<DomainException> { AhpEngine.calculate(m) }
        assertTrue(e.message!!.contains("10"))
    }

    @Test fun oneCriterionFails() {
        assertFailsWith<DomainException> { AhpEngine.calculate(arrayOf(doubleArrayOf(1.0))) }
        assertFailsWith<DomainException> { AhpEngine.randomIndex(1) }
    }

    @Test fun randomIndexTableAndPairCount() {
        val expected = listOf(0.0, 0.58, 0.90, 1.12, 1.24, 1.32, 1.41, 1.45, 1.49)
        (2..10).forEachIndexed { k, n -> assertEquals(if (n == 2) 0.0 else expected[n - 2], AhpEngine.randomIndex(n)) }
        assertEquals(10, AhpEngine.pairCount(5))
        assertEquals(45, AhpEngine.pairCount(10))
    }

    @Test fun matrixValidationBranches() {
        assertFailsWith<DomainException> { AhpEngine.calculate(arrayOf(doubleArrayOf(1.0, 1.0, 1.0), doubleArrayOf(1.0, 1.0), doubleArrayOf(1.0, 1.0, 1.0))) }
        assertFailsWith<DomainException> { AhpEngine.calculate(arrayOf(doubleArrayOf(1.0, -2.0), doubleArrayOf(-0.5, 1.0))) }
        assertFailsWith<DomainException> { AhpEngine.calculate(arrayOf(doubleArrayOf(1.0, Double.NaN), doubleArrayOf(1.0, 1.0))) }
        assertFailsWith<DomainException> { AhpEngine.calculate(arrayOf(doubleArrayOf(2.0, 1.0), doubleArrayOf(1.0, 2.0))) }
    }

    @Test fun buildMatrixGeneratesReciprocalAndDiagonal() {
        val js = listOf(Judgment(0, 1, 3, true), Judgment(0, 2, 5, false), Judgment(1, 2, 1))
        val m = AhpEngine.buildMatrix(3, js)
        assertEquals(1.0, m[0][0]); assertEquals(3.0, m[0][1]); assertEquals(1.0 / 3, m[1][0], 1e-12)
        assertEquals(1.0 / 5, m[0][2], 1e-12); assertEquals(5.0, m[2][0], 1e-12)
        assertContentEquals(doubleArrayOf(1.0, 1.0, 1.0), doubleArrayOf(m[1][2], m[2][1], m[2][2]))
    }

    @Test fun buildMatrixRejectsMissingDuplicateAndOutOfRange() {
        assertFailsWith<DomainException> { AhpEngine.buildMatrix(3, listOf(Judgment(0, 1, 2))) }
        assertFailsWith<DomainException> { AhpEngine.buildMatrix(3, listOf(Judgment(0, 1, 2), Judgment(0, 1, 3), Judgment(1, 2, 1))) }
        assertFailsWith<DomainException> { AhpEngine.buildMatrix(2, listOf(Judgment(0, 2, 2))) }
    }

    @Test fun judgmentValidation() {
        assertFailsWith<DomainException> { Judgment(1, 1, 3) }
        assertFailsWith<DomainException> { Judgment(0, 1, 10) }
        assertFailsWith<DomainException> { Judgment(0, 1, 0) }
        assertEquals(1.0, Judgment(0, 1, 1, favorsFirst = false).matrixEntry)
    }

    @Test fun mostInconsistentPairIsTheOneThatContradictsTheMost() {
        // 4 critérios, todos iguais exceto a01 = 9: o par (0,1) é o único outlier claro (e01 ≈ 1,10 contra ≈ 0,55).
        val js = listOf(
            Judgment(0, 1, 9, true), Judgment(0, 2, 1), Judgment(0, 3, 1),
            Judgment(1, 2, 1), Judgment(1, 3, 1), Judgment(2, 3, 1)
        )
        val pair = assertNotNull(AhpEngine.calculate(4, js).mostInconsistentPair)
        assertEquals(0, pair.i); assertEquals(1, pair.j)
        assertEquals(9.0, pair.judged, 1e-12)
        assertEquals(3.0, pair.suggested, 1e-9)
    }
}
