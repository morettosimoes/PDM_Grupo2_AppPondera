package br.ufu.facom.pondera.core.engine

import br.ufu.facom.pondera.core.model.AhpResult
import br.ufu.facom.pondera.core.model.DomainException
import br.ufu.facom.pondera.core.model.InconsistentPair
import br.ufu.facom.pondera.core.model.Judgment
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/**
 * Motor AHP (Analytic Hierarchy Process) — Kotlin puro.
 *
 * Pesos: média geométrica das linhas, normalizada (decisão do grupo, teste T01).
 * Consistência: λmax = (1/n)·Σ (Aw)_i / w_i; IC = (λmax − n)/(n − 1); RC = IC / RI.
 */
object AhpEngine {
    const val MIN_CRITERIA = 2
    const val MAX_CRITERIA = 10
    /** RN01: limite de aceitação da Razão de Consistência. */
    const val RC_LIMIT = 0.10
    private const val RECIPROCITY_TOLERANCE = 1e-6

    /** Índice Aleatório de Saaty para n = 1..10. */
    private val RANDOM_INDEX = doubleArrayOf(0.0, 0.0, 0.58, 0.90, 1.12, 1.24, 1.32, 1.41, 1.45, 1.49)

    /** RI tabelado para [n] (2..10). */
    fun randomIndex(n: Int): Double {
        checkSize(n)
        return RANDOM_INDEX[n - 1]
    }

    /** Número de comparações independentes: n(n−1)/2. */
    fun pairCount(n: Int): Int = n * (n - 1) / 2

    /**
     * Monta a matriz n × n a partir dos julgamentos (triângulo superior). Gera a_ji = 1/a_ij (RN03) e diagonal 1 (RN02).
     * @throws DomainException se faltar, sobrar ou duplicar algum par.
     */
    fun buildMatrix(n: Int, judgments: List<Judgment>): Array<DoubleArray> {
        checkSize(n)
        val matrix = Array(n) { DoubleArray(n) { 1.0 } }
        val seen = HashSet<Pair<Int, Int>>()
        for (jd in judgments) {
            if (jd.j >= n) throw DomainException("O julgamento (${jd.i}, ${jd.j}) refere-se a critério inexistente (há $n critérios).")
            if (!seen.add(jd.i to jd.j)) throw DomainException("Julgamento repetido para o par (${jd.i}, ${jd.j}).")
            matrix[jd.i][jd.j] = jd.matrixEntry
            matrix[jd.j][jd.i] = 1.0 / jd.matrixEntry
        }
        if (seen.size != pairCount(n)) {
            throw DomainException("Preencha as ${pairCount(n)} comparações entre critérios (faltam ${pairCount(n) - seen.size}).")
        }
        return matrix
    }

    /** Atalho: [buildMatrix] + [calculate]. */
    fun calculate(n: Int, judgments: List<Judgment>): AhpResult = calculate(buildMatrix(n, judgments))

    /**
     * Calcula pesos, λmax, IC, RC e o par mais inconsistente.
     * @throws DomainException se a matriz não for quadrada, positiva, de diagonal 1 e recíproca, ou se n estiver fora de 2..10.
     */
    fun calculate(matrix: Array<DoubleArray>): AhpResult {
        val n = matrix.size
        checkSize(n)
        validate(matrix)

        // Média geométrica via logaritmos (estável contra overflow/underflow).
        val gm = DoubleArray(n) { i -> exp(matrix[i].sumOf { ln(it) } / n) }
        val total = gm.sum()
        val w = DoubleArray(n) { gm[it] / total }
        if (w.any { !it.isFinite() || it <= 0.0 }) throw DomainException("Não foi possível derivar pesos válidos da matriz informada.")

        val lambdaMax = (0 until n).sumOf { i -> (0 until n).sumOf { j -> matrix[i][j] * w[j] } / w[i] } / n
        val ci = (lambdaMax - n) / (n - 1)
        val ri = RANDOM_INDEX[n - 1]
        val rc = if (ri == 0.0) 0.0 else ci / ri
        if (!lambdaMax.isFinite() || !rc.isFinite()) throw DomainException("Resultado numérico inválido no cálculo da consistência.")

        return AhpResult(
            matrix = matrix.map { it.toList() },
            weights = w.toList(),
            lambdaMax = lambdaMax,
            consistencyIndex = ci,
            randomIndex = ri,
            consistencyRatio = rc,
            mostInconsistentPair = findMostInconsistent(matrix, w)
        )
    }

    /** RF10: maior e_ij = |ln(a_ij) − ln(w_i/w_j)| entre os pares i < j. */
    private fun findMostInconsistent(matrix: Array<DoubleArray>, w: DoubleArray): InconsistentPair? {
        var best: InconsistentPair? = null
        for (i in matrix.indices) for (j in i + 1 until matrix.size) {
            val suggested = w[i] / w[j]
            val e = abs(ln(matrix[i][j]) - ln(suggested))
            if (best == null || e > best.error) best = InconsistentPair(i, j, e, matrix[i][j], suggested)
        }
        return best
    }

    private fun checkSize(n: Int) {
        if (n < MIN_CRITERIA || n > MAX_CRITERIA) {
            throw DomainException(
                "São aceitos de $MIN_CRITERIA a $MAX_CRITERIA critérios (informado: $n); o Índice Aleatório está tabelado somente até n = $MAX_CRITERIA."
            )
        }
    }

    private fun validate(matrix: Array<DoubleArray>) {
        val n = matrix.size
        if (matrix.any { it.size != n }) throw DomainException("A matriz de comparação deve ser quadrada.")
        for (i in 0 until n) for (j in 0 until n) {
            val v = matrix[i][j]
            if (!v.isFinite() || v <= 0.0) throw DomainException("A posição [$i][$j] da matriz deve ser um número positivo e finito.")
        }
        for (i in 0 until n) {
            if (abs(matrix[i][i] - 1.0) > 1e-9) throw DomainException("A diagonal principal deve valer 1 (posição [$i][$i]).")
            for (j in i + 1 until n) {
                if (abs(matrix[i][j] * matrix[j][i] - 1.0) > RECIPROCITY_TOLERANCE) {
                    throw DomainException("Matriz não recíproca na posição [$i][$j]: é preciso a_ji = 1 / a_ij.")
                }
            }
        }
    }
}
