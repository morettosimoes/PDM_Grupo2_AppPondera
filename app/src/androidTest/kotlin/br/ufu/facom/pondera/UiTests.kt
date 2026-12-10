package br.ufu.facom.pondera

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performScrollToNode
import br.ufu.facom.pondera.core.engine.AhpEngine
import br.ufu.facom.pondera.core.engine.EvaluationRunner
import br.ufu.facom.pondera.core.model.Category
import br.ufu.facom.pondera.core.model.Criterion
import br.ufu.facom.pondera.core.model.CriterionType
import br.ufu.facom.pondera.core.model.EvaluationInput
import br.ufu.facom.pondera.core.model.Judgment
import br.ufu.facom.pondera.core.model.Product
import br.ufu.facom.pondera.domain.CategoryData
import br.ufu.facom.pondera.presentation.evaluation.EvaluationUiState
import br.ufu.facom.pondera.presentation.evaluation.ResultUiState
import br.ufu.facom.pondera.ui.screens.AhpContent
import br.ufu.facom.pondera.ui.screens.ProductDetailContent
import br.ufu.facom.pondera.ui.screens.RankingContent
import br.ufu.facom.pondera.ui.theme.PonderaTheme
import org.junit.Rule
import org.junit.Test

/** Testes instrumentados de UI (Compose) cobrindo T10, T14 e T15. */
class UiTests {
    @get:Rule val rule = createComposeRule()

    private val criteria = listOf(
        Criterion("c1", "k", "C1", "Desempenho", CriterionType.BENEFIT, "pts"),
        Criterion("c2", "k", "C2", "Preço", CriterionType.COST, "R$"),
        Criterion("c3", "k", "C3", "Bateria", CriterionType.BENEFIT, "h"),
        Criterion("c4", "k", "C4", "Peso", CriterionType.COST, "kg"),
        Criterion("c5", "k", "C5", "Construção", CriterionType.BENEFIT, "nota")
    )
    private val products = listOf(
        Product("p1", "k", "Produto 1", "M1", "F1"),
        Product("p2", "k", "Produto 2", "M2", "F2")
    )
    private val values = mapOf(
        "p1" to mapOf("c1" to 10.0, "c2" to 5.0, "c3" to 8.0, "c4" to 2.0, "c5" to 7.0),
        "p2" to mapOf("c1" to 6.0, "c2" to 3.0, "c3" to 12.0, "c4" to 1.0, "c5" to 9.0)
    )
    private val data = CategoryData(Category("k", "Categoria teste", "d"), criteria, products, values)

    private val inconsistent = listOf(
        Judgment(0, 1, 3, true), Judgment(0, 2, 5, false), Judgment(0, 3, 1), Judgment(0, 4, 1),
        Judgment(1, 2, 5, true), Judgment(1, 3, 1), Judgment(1, 4, 3, false),
        Judgment(2, 3, 1), Judgment(2, 4, 1), Judgment(3, 4, 3, true)
    )

    /** T10: RC > 0,10 → "Próximo" desabilitado e par destacado. */
    @Test fun t10_inconsistentBlocksNextAndHighlightsPair() {
        val state = EvaluationUiState(data = data, judgments = inconsistent, ahp = AhpEngine.calculate(5, inconsistent))
        rule.setContent { PonderaTheme { AhpContent(state, { _, _ -> }, {}, {}) } }
        rule.onNodeWithText("Próximo: avaliar produtos").assertIsNotEnabled()
        rule.onNodeWithTag("consistency-card").assertIsDisplayed()
        rule.onNodeWithTag("ahp-list").performScrollToNode(hasTestTag("pair-highlight"))
        rule.onNodeWithTag("pair-highlight").assertIsDisplayed()
    }

    @Test fun consistentEnablesNext() {
        val js = EvaluationUiState.pairsOf(5).map { (i, j) -> Judgment(i, j, 1) }
        val state = EvaluationUiState(data = data, judgments = js, ahp = AhpEngine.calculate(5, js))
        rule.setContent { PonderaTheme { AhpContent(state, { _, _ -> }, {}, {}) } }
        rule.onNodeWithText("Próximo: avaliar produtos").assertIsEnabled()
    }

    /** T14: detalhes com foto/substituta, nome, modelo e fabricante (offline → imagem substituta). */
    @Test fun t14_productDetailShowsFieldsAndFallbackImage() {
        rule.setContent { PonderaTheme { ProductDetailContent(data, products[0], {}) } }
        rule.onNodeWithText("Modelo: M1").assertExists()
        rule.onNodeWithText("Fabricante: F1").assertExists()
        rule.onAllNodesWithContentDescription("Imagem indisponível de Produto 1").assertCountEquals(1)
    }

    /** T15: vencedor em cartão destacado e pesos AHP visíveis. */
    @Test fun t15_rankingShowsWinnerAndWeights() {
        rule.mainClock.autoAdvance = false
        val js = EvaluationUiState.pairsOf(5).map { (i, j) -> Judgment(i, j, 1) }
        val report = EvaluationRunner.run(
            EvaluationInput("k", "Categoria teste", true, criteria, products, products.map { p -> criteria.map { values.getValue(p.id).getValue(it.id) } }, js)
        )
        rule.setContent { PonderaTheme { RankingContent(ResultUiState(report, 0L), {}, {}) } }
        rule.mainClock.advanceTimeBy(1000)
        rule.onNodeWithTag("winner-card").assertIsDisplayed()
        rule.onNodeWithTag("weights-section").assertExists()
    }
}
