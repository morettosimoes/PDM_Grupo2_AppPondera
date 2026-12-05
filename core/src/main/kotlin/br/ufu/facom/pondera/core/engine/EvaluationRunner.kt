package br.ufu.facom.pondera.core.engine

import br.ufu.facom.pondera.core.model.AhpResult
import br.ufu.facom.pondera.core.model.DomainException
import br.ufu.facom.pondera.core.model.EvaluationInput
import br.ufu.facom.pondera.core.model.EvaluationReport
import br.ufu.facom.pondera.core.model.InconsistentJudgmentsException
import br.ufu.facom.pondera.core.model.Judgment
import br.ufu.facom.pondera.core.model.TopsisInput

/** Orquestra o modelo híbrido: AHP → validação de RC (RN01) → TOPSIS. */
object EvaluationRunner {

    /** Pré-visualização do AHP (usada a cada alteração de julgamento na tela de comparação). */
    fun previewAhp(criteriaCount: Int, judgments: List<Judgment>): AhpResult = AhpEngine.calculate(criteriaCount, judgments)

    /**
     * Executa a avaliação completa. Revalida tudo, sem confiar em estado anterior.
     * @throws InconsistentJudgmentsException se RC > 0,10 (nenhum ranking é emitido).
     * @throws DomainException para qualquer entrada inválida.
     */
    fun run(input: EvaluationInput): EvaluationReport {
        if (input.criteria.isEmpty() || input.products.isEmpty()) {
            throw DomainException("A avaliação precisa de categoria, critérios e produtos.")
        }
        val ahp = AhpEngine.calculate(input.criteria.size, input.judgments)
        if (!ahp.isConsistent) throw InconsistentJudgmentsException(ahp)
        val topsisInput = TopsisInput(input.products, input.criteria, input.values, ahp.weights)
        val topsis = TopsisEngine.evaluate(topsisInput)
        return EvaluationReport(input, ahp, topsisInput, topsis)
    }
}
