package br.ufu.facom.pondera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.ufu.facom.pondera.presentation.evaluation.EvaluationUiState
import br.ufu.facom.pondera.ui.components.ConsistencyStatusCard
import br.ufu.facom.pondera.ui.components.DemonstrationLabel
import br.ufu.facom.pondera.ui.components.EmptyState
import br.ufu.facom.pondera.ui.components.MatrixTable
import br.ufu.facom.pondera.ui.components.PonderaTopBar
import br.ufu.facom.pondera.ui.components.WeightBar
import br.ufu.facom.pondera.ui.fmtValue
import br.ufu.facom.pondera.ui.shortLabel

/** Tela 6 — Resumo e botão de processar (RF07). O motor revalida tudo ao processar. */
@Composable
fun SummaryContent(state: EvaluationUiState, onProcess: () -> Unit, onBack: () -> Unit) {
    val data = state.data
    Scaffold(
        topBar = { PonderaTopBar("Resumo da avaliação", onBack) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = onProcess,
                    enabled = data != null && !state.processing && state.canAdvanceFromAhp && state.allValuesValid(),
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp)
                ) {
                    if (state.processing) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Text("Processando…")
                        }
                    } else Text("Processar ranqueamento TOPSIS")
                }
            }
        }
    ) { padding ->
        if (data == null) {
            EmptyState("Avaliação não iniciada", "Volte e escolha uma categoria.", Modifier.padding(padding))
            return@Scaffold
        }
        val values = data.products.map { p -> data.criteria.map { c -> EvaluationUiState.parseValue(state.textOf(p.id, c.id)) } }
        val zeroColumns = data.criteria.indices.filter { j -> values.all { it[j] == 0.0 } }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(data.category.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (data.category.demonstrative) DemonstrationLabel()
            }
            Text("${data.products.size} alternativas: " + data.products.joinToString { it.name }, style = MaterialTheme.typography.bodyMedium)
            state.ahp?.let { ahp ->
                Text("Pesos dos critérios (AHP)", style = MaterialTheme.typography.titleMedium)
                data.criteria.forEachIndexed { j, c -> WeightBar("${c.code} ${c.name}", ahp.weights[j]) }
                ConsistencyStatusCard(ahp)
            }
            Text("Matriz de decisão", style = MaterialTheme.typography.titleMedium)
            MatrixTable(
                headers = data.criteria.map { it.code },
                rowLabels = data.products.map { it.name },
                cells = values.map { row -> row.map { it?.fmtValue() ?: "—" } }
            )
            Text("Critérios", style = MaterialTheme.typography.titleMedium)
            data.criteria.forEach { Text("${it.code} — ${it.name} (${it.unit}) · ${it.type.shortLabel()}", style = MaterialTheme.typography.bodySmall) }
            if (data.category.demonstrative) Text("Aviso: os dados são demonstrativos (fictícios) e não representam produtos reais.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            zeroColumns.forEach { Text("Aviso: todos os valores de “${data.criteria[it].name}” são zero; o critério não influenciará o ranking.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
