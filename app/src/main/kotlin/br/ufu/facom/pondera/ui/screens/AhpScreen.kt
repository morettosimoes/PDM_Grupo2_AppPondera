package br.ufu.facom.pondera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.ufu.facom.pondera.presentation.evaluation.EvaluationUiState
import br.ufu.facom.pondera.ui.components.ConsistencyStatusCard
import br.ufu.facom.pondera.ui.components.EmptyState
import br.ufu.facom.pondera.ui.components.PonderaTopBar
import br.ufu.facom.pondera.ui.components.SaatyComparisonItem
import br.ufu.facom.pondera.ui.components.WeightBar
import br.ufu.facom.pondera.ui.components.inconsistencyHint

/** Posição do controle a partir do julgamento: 0 = iguais; negativo favorece o 1º; positivo favorece o 2º. */
private fun sliderPosition(value: Int, favorsFirst: Boolean): Int = when {
    value == 1 -> 0
    favorsFirst -> -(value - 1)
    else -> value - 1
}

/** Tela 4 — Comparação AHP (RF03–RF05, RF10). A consistência é o card inferior desta tela (não há tela separada). */
@Composable
fun AhpContent(
    state: EvaluationUiState,
    onJudgment: (pairIndex: Int, position: Int) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val data = state.data
    val worst = state.ahp?.takeIf { !it.isConsistent }?.mostInconsistentPair
    val worstLabel = if (data != null && worst != null) {
        "${data.criteria[worst.i].name} × ${data.criteria[worst.j].name}"
    } else null
    Scaffold(
        topBar = { PonderaTopBar("Comparação de critérios", onBack) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsistencyStatusCard(state.ahp, mostInconsistentLabel = worstLabel)
                    Button(onClick = onNext, enabled = state.canAdvanceFromAhp, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Próximo: avaliar produtos")
                    }
                }
            }
        }
    ) { padding ->
        if (data == null) {
            EmptyState("Avaliação não iniciada", "Volte e escolha uma categoria.", Modifier.padding(padding))
            return@Scaffold
        }
        val pairs = EvaluationUiState.pairsOf(data.criteria.size)
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("ahp-list"),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Qual critério é mais importante?", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Compare os critérios dois a dois na escala de Saaty: 1 = igual, 3 = moderada, 5 = forte, 7 = muito forte, 9 = extrema " +
                        "(2, 4, 6 e 8 são intermediários). Arraste para o lado do critério mais importante; o recíproco é gerado automaticamente. " +
                        "São ${pairs.size} comparações.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            state.ahp?.let { ahp ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Pesos calculados (ao vivo)", style = MaterialTheme.typography.titleSmall)
                            data.criteria.forEachIndexed { j, c -> WeightBar(c.name, ahp.weights[j]) }
                        }
                    }
                }
            }
            itemsIndexed(pairs, key = { k, _ -> k }) { k, (i, j) ->
                val jd = state.judgments[k]
                val first = data.criteria[i].name
                val second = data.criteria[j].name
                val hint = if (worst != null && worst.i == i && worst.j == j) inconsistencyHint(first, second, worst) else null
                SaatyComparisonItem(
                    index = k, first = first, second = second,
                    position = sliderPosition(jd.value, jd.favorsFirst),
                    hint = hint,
                    onPositionChange = { onJudgment(k, it) }
                )
            }
        }
    }
}
