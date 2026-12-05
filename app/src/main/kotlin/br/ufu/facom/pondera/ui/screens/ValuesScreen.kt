package br.ufu.facom.pondera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.ufu.facom.pondera.presentation.evaluation.EvaluationUiState
import br.ufu.facom.pondera.ui.components.EmptyState
import br.ufu.facom.pondera.ui.components.PonderaTopBar
import br.ufu.facom.pondera.ui.label

/** Tela 5 — Valores dos produtos, um critério por vez (RF06). */
@Composable
fun ValuesContent(
    state: EvaluationUiState,
    onChange: (productId: String, criterionId: String, text: String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit
) {
    val data = state.data
    val step = state.valuesStep
    val criterion = data?.criteria?.getOrNull(step)
    Scaffold(
        topBar = { PonderaTopBar("Valores dos produtos", onBack) },
        bottomBar = {
            if (data != null && criterion != null) {
                val last = step == data.criteria.lastIndex
                Surface(tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onPrevious, modifier = Modifier.weight(1f).height(52.dp)) { Text(if (step == 0) "Voltar à comparação" else "Critério anterior") }
                        Button(
                            onClick = if (last) onFinish else onNext,
                            enabled = state.isStepValid(step),
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) { Text(if (last) "Ir para o resumo" else "Próximo critério") }
                    }
                }
            }
        }
    ) { padding ->
        if (data == null || criterion == null) {
            EmptyState("Avaliação não iniciada", "Volte e escolha uma categoria.", Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Critério ${step + 1} de ${data.criteria.size}", style = MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(progress = { (step + 1f) / data.criteria.size }, modifier = Modifier.fillMaxWidth())
            Text(criterion.name, style = MaterialTheme.typography.headlineSmall)
            Text("${criterion.type.label()} · unidade: ${criterion.unit}", style = MaterialTheme.typography.bodyMedium)
            if (criterion.description.isNotBlank()) Text(criterion.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            data.products.forEach { p ->
                val err = state.errorOf(p.id, criterion.id)
                OutlinedTextField(
                    value = state.textOf(p.id, criterion.id),
                    onValueChange = { onChange(p.id, criterion.id, it) },
                    label = { Text(p.name) },
                    suffix = { Text(criterion.unit) },
                    isError = err != null,
                    supportingText = { if (err != null) Text(err) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
