package br.ufu.facom.pondera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.ufu.facom.pondera.core.engine.EvaluationExporter
import br.ufu.facom.pondera.domain.HistoryItem
import br.ufu.facom.pondera.presentation.history.HistoryDetailUiState
import br.ufu.facom.pondera.ui.components.EmptyState
import br.ufu.facom.pondera.ui.components.ErrorState
import br.ufu.facom.pondera.ui.components.LoadingState
import br.ufu.facom.pondera.ui.components.PonderaBottomBar
import br.ufu.facom.pondera.ui.components.PonderaTopBar
import br.ufu.facom.pondera.ui.fmt
import br.ufu.facom.pondera.ui.formatDate

/** Histórico (RF11). [items] == null enquanto carrega. */
@Composable
fun HistoryScreen(items: List<HistoryItem>?, onOpen: (Long) -> Unit, onDelete: (Long) -> Unit, onCategories: () -> Unit) {
    var pendingDelete by remember { mutableStateOf<HistoryItem?>(null) }
    Scaffold(
        topBar = { PonderaTopBar("Histórico") },
        bottomBar = { PonderaBottomBar(selected = 1, onCategories = onCategories, onHistory = {}) }
    ) { padding ->
        when {
            items == null -> LoadingState(modifier = Modifier.padding(padding))
            items.isEmpty() -> EmptyState("Nenhuma avaliação salva", "As avaliações concluídas aparecem aqui e podem ser reabertas.", Modifier.padding(padding))
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items, key = { it.id }) { h ->
                    Card(onClick = { onOpen(h.id) }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(h.categoryName, style = MaterialTheme.typography.titleMedium)
                                Text(formatDate(h.createdAt), style = MaterialTheme.typography.bodySmall)
                                Text("Vencedor: ${h.winnerName}", style = MaterialTheme.typography.bodyMedium)
                                Text("RC = ${h.consistencyRatio.fmt()}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { pendingDelete = h }) { Icon(Icons.Default.Delete, contentDescription = "Excluir avaliação de ${h.categoryName}") }
                        }
                    }
                }
            }
        }
    }
    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir avaliação?") },
            text = { Text("A avaliação de \"${target.categoryName}\" (${formatDate(target.createdAt)}) será removida do histórico.") },
            confirmButton = {
                TextButton(onClick = { onDelete(target.id); pendingDelete = null }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

/** Avaliação reaberta: ranking, análise e sensibilidade a partir do snapshot salvo. */
@Composable
fun HistoryDetailScreen(
    state: HistoryDetailUiState,
    onCriterion: (Int) -> Unit,
    onWeight: (Int, Double) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    Scaffold(topBar = { PonderaTopBar("Avaliação salva", onBack) }) { padding ->
        when (state) {
            HistoryDetailUiState.Loading -> LoadingState(modifier = Modifier.padding(padding))
            is HistoryDetailUiState.Error -> ErrorState(state.message, modifier = Modifier.padding(padding))
            is HistoryDetailUiState.Success -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Realizada em ${formatDate(state.result.createdAt)}", style = MaterialTheme.typography.labelLarge)
                RankingSection(state.result.report)
                AnalysisSection(state.result, onCriterion, onWeight)
                OutlinedButton(
                    onClick = { shareText(context, EvaluationExporter.toText(state.result.report, formatDate(state.result.createdAt))) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Exportar") }
            }
        }
    }
}
