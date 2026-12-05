package br.ufu.facom.pondera.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.ufu.facom.pondera.core.engine.EvaluationExporter
import br.ufu.facom.pondera.core.model.EvaluationReport
import br.ufu.facom.pondera.core.model.EvaluationResult
import br.ufu.facom.pondera.presentation.evaluation.ResultUiState
import br.ufu.facom.pondera.ui.components.CcBarChart
import br.ufu.facom.pondera.ui.components.DemonstrationLabel
import br.ufu.facom.pondera.ui.components.MatrixTable
import br.ufu.facom.pondera.ui.components.PonderaTopBar
import br.ufu.facom.pondera.ui.components.RankingItem
import br.ufu.facom.pondera.ui.components.WeightBar
import br.ufu.facom.pondera.ui.components.WinnerCard
import br.ufu.facom.pondera.ui.fmt
import br.ufu.facom.pondera.ui.formatDate
import br.ufu.facom.pondera.ui.percent

/** Ranking TOPSIS + pesos AHP (RF08). Reutilizado na tela 7 e no histórico. */
@Composable
fun RankingSection(report: EvaluationReport) {
    var selected by remember { mutableStateOf<EvaluationResult?>(null) }
    val results = report.topsis.results
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (report.input.demonstrative) DemonstrationLabel()
        Text("${report.input.categoryName} — maior CCi = mais próximo da solução ideal (S⁺ e S⁻ equivalem a d⁺ e d⁻).", style = MaterialTheme.typography.bodyMedium)
        WinnerCard(results.first(), onClick = { selected = results.first() })
        results.drop(1).forEach { RankingItem(it, onClick = { selected = it }) }
        report.topsis.warnings.forEach { Text("Aviso: ${it.message}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Card(Modifier.fillMaxWidth().testTag("weights-section"), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pesos AHP (RC = ${report.ahp.consistencyRatio.fmt()})", style = MaterialTheme.typography.titleSmall)
                report.input.criteria.forEachIndexed { j, c -> WeightBar(c.name, report.ahp.weights[j]) }
            }
        }
        Text("O resultado depende dos pesos e dos valores informados; é um apoio à decisão, não uma verdade absoluta.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    selected?.let { r ->
        val idx = results.indexOf(r)
        val originalIndex = report.input.products.indexOfFirst { it.id == r.product.id }
        AlertDialog(
            onDismissRequest = { selected = null },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Fechar") } },
            title = { Text("${r.rankPosition}º ${r.product.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("CCi = ${r.closenessCoefficient.fmt()}  ·  S⁺ = ${r.distanceToIdeal.fmt()}  ·  S⁻ = ${r.distanceToAntiIdeal.fmt()}")
                    Text("Valores ponderados por critério:", style = MaterialTheme.typography.labelLarge)
                    report.input.criteria.forEachIndexed { j, c -> Text("${c.name}: ${report.topsis.weighted[originalIndex][j].fmt()}", style = MaterialTheme.typography.bodySmall) }
                    if (idx == 0) Text("Melhor opção para estes pesos e valores.", style = MaterialTheme.typography.bodySmall)
                }
            }
        )
    }
}

/** Matrizes, gráfico, ideais e sensibilidade (RF13, RF16). */
@Composable
fun AnalysisSection(result: ResultUiState, onCriterion: (Int) -> Unit, onWeight: (Int, Double) -> Unit) {
    val report = result.report
    val codes = report.input.criteria.map { it.code }
    val names = report.input.products.map { it.name }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Comparativo de CCi", style = MaterialTheme.typography.titleMedium)
        CcBarChart(report.topsis.results)

        Text("Matriz normalizada R", style = MaterialTheme.typography.titleMedium)
        MatrixTable(codes, names, report.topsis.normalized.map { r -> r.map { it.fmt() } })
        Text("Matriz ponderada V", style = MaterialTheme.typography.titleMedium)
        MatrixTable(codes, names, report.topsis.weighted.map { r -> r.map { it.fmt() } })
        Text("Soluções ideais", style = MaterialTheme.typography.titleMedium)
        MatrixTable(codes, listOf("A⁺ (ideal)", "A⁻ (anti-ideal)"), listOf(report.topsis.idealPositive.map { it.fmt() }, report.topsis.idealNegative.map { it.fmt() }))
        Text(report.input.criteria.joinToString("  ·  ") { "${it.code} = ${it.name}" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text("Sensibilidade dos pesos", style = MaterialTheme.typography.titleMedium)
        Text("Simulação: altera o peso de um critério e redistribui os demais proporcionalmente. Não é um novo julgamento AHP e não altera a avaliação salva.", style = MaterialTheme.typography.bodySmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            report.input.criteria.forEachIndexed { j, c ->
                FilterChip(selected = result.sensitivityCriterion == j, onClick = { onCriterion(j) }, label = { Text(c.name) })
            }
        }
        val j = result.sensitivityCriterion
        val original = report.topsisInput.weights[j]
        Text("Peso de ${report.input.criteria[j].name}: ${result.sensitivityWeight.percent()} (original ${original.percent()})", style = MaterialTheme.typography.bodyMedium)
        Slider(value = result.sensitivityWeight.toFloat(), onValueChange = { onWeight(j, it.toDouble().coerceIn(0.0, 1.0)) }, valueRange = 0f..1f)
        result.sensitivity?.let { s ->
            val winner = s.point.output.results.first().product.name
            Text(
                if (s.point.winnerChanged) "Com este peso o 1º colocado muda para $winner." else "Com este peso o 1º colocado continua sendo $winner.",
                style = MaterialTheme.typography.titleSmall
            )
            s.point.output.results.forEach { Text("${it.rankPosition}º ${it.product.name} — CCi ${it.closenessCoefficient.fmt()}", style = MaterialTheme.typography.bodySmall) }
            val up = s.critical.upper
            val down = s.critical.lower
            Text(
                when {
                    up == null && down == null -> "O 1º colocado não muda para nenhum peso deste critério."
                    else -> "O 1º colocado muda se o peso for " + listOfNotNull(
                        down?.let { "≤ ${it.percent()}" }, up?.let { "≥ ${it.percent()}" }
                    ).joinToString(" ou ") + " (resolução de 0,1 p.p.)."
                },
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

fun shareText(context: Context, text: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Resultado Pondera")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return try {
        context.startActivity(Intent.createChooser(send, "Compartilhar resultado"))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

/** Tela 7 — Ranking. */
@Composable
fun RankingContent(result: ResultUiState?, onAnalysis: () -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { PonderaTopBar("Ranking TOPSIS", onBack) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(onClick = onAnalysis, enabled = result != null, modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp)) { Text("Ver detalhes da análise") }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (result != null) RankingSection(result.report) else Text("Nenhum resultado disponível. Processe a avaliação no resumo.")
        }
    }
}

/** Tela 8 — Análise, exportação, histórico e nova avaliação. */
@Composable
fun AnalysisContent(
    result: ResultUiState?,
    onCriterion: (Int) -> Unit,
    onWeight: (Int, Double) -> Unit,
    onHistory: () -> Unit,
    onNewEvaluation: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    var noShareApp by remember { mutableStateOf(false) }
    Scaffold(topBar = { PonderaTopBar("Análise", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (result == null) {
                Text("Nenhum resultado disponível.")
            } else {
                AnalysisSection(result, onCriterion, onWeight)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { noShareApp = !shareText(context, EvaluationExporter.toText(result.report, formatDate(result.createdAt))) }, modifier = Modifier.weight(1f)) { Text("Exportar") }
                    OutlinedButton(onClick = onHistory, modifier = Modifier.weight(1f)) { Text("Histórico") }
                }
                if (noShareApp) Text("Nenhum aplicativo disponível para compartilhar.", color = MaterialTheme.colorScheme.error)
                Button(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text("Nova avaliação") }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Nova avaliação?") },
            text = { Text("Os julgamentos e valores desta avaliação serão descartados da tela. Ela continua salva no histórico.") },
            confirmButton = { TextButton(onClick = { confirm = false; onNewEvaluation() }) { Text("Começar") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } }
        )
    }
}
