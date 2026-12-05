package br.ufu.facom.pondera.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.ufu.facom.pondera.R
import br.ufu.facom.pondera.core.model.AhpResult
import br.ufu.facom.pondera.core.model.EvaluationResult
import br.ufu.facom.pondera.core.model.InconsistentPair
import br.ufu.facom.pondera.core.model.Product
import br.ufu.facom.pondera.domain.CategoryData
import br.ufu.facom.pondera.ui.fmt
import br.ufu.facom.pondera.ui.fmtValue
import br.ufu.facom.pondera.ui.judgmentSentence
import br.ufu.facom.pondera.ui.percent
import coil.compose.AsyncImage
import androidx.compose.material3.Slider
import kotlin.math.roundToInt

@Composable
fun CategoryCard(data: CategoryData, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "Categoria ${data.category.name}" },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(
                painterResource(if (data.category.iconKey == "phone") R.drawable.ic_smartphone else R.drawable.ic_laptop),
                contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.secondary
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(data.category.name, style = MaterialTheme.typography.titleLarge)
                Text(data.category.description, style = MaterialTheme.typography.bodyMedium)
                Text("${data.products.size} produtos · ${data.criteria.size} critérios", style = MaterialTheme.typography.labelMedium)
            }
            if (data.category.demonstrative) DemonstrationLabel()
        }
    }
}

@Composable
fun ProductImage(url: String?, productName: String, modifier: Modifier = Modifier) {
    val placeholder = painterResource(R.drawable.ic_product_placeholder)
    AsyncImage(
        model = url,
        contentDescription = if (url.isNullOrBlank()) "Imagem indisponível de $productName" else "Foto de $productName",
        placeholder = placeholder,
        error = placeholder,
        fallback = placeholder,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
fun ProductCard(product: Product, attributes: List<String>, onDetails: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onDetails,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProductImage(product.imageUrl, product.name, Modifier.size(72.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(product.name, style = MaterialTheme.typography.titleMedium)
                Text("${product.model} · ${product.manufacturer}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                attributes.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                TextButton(onClick = onDetails) { Text("Ver detalhes") }
            }
        }
    }
}

@Composable
fun WeightBar(label: String, weight: Double, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "$label: ${weight.percent()}" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, Modifier.width(130.dp), style = MaterialTheme.typography.bodySmall)
        LinearProgressIndicator(progress = { weight.toFloat().coerceIn(0f, 1f) }, modifier = Modifier.weight(1f).height(10.dp))
        Text(weight.percent(), Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
    }
}

/** Estado da consistência integrado à tela AHP: cor + ícone + texto (não depende só de cor). */
@Composable
fun ConsistencyStatusCard(
    ahp: AhpResult?,
    mostInconsistentLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val ok = ahp?.isConsistent == true
    val container = when { ahp == null -> MaterialTheme.colorScheme.surfaceVariant; ok -> MaterialTheme.colorScheme.tertiaryContainer; else -> MaterialTheme.colorScheme.errorContainer }
    Card(
        modifier = modifier.fillMaxWidth().testTag("consistency-card"),
        colors = CardDefaults.cardColors(containerColor = container),
        border = if (ahp != null && !ok) BorderStroke(2.dp, MaterialTheme.colorScheme.error) else null
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (ahp != null) {
                Icon(if (ok) Icons.Default.Check else Icons.Default.Warning, contentDescription = if (ok) "Consistente" else "Inconsistente",
                    tint = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error)
            }
            Column {
                if (ahp == null) {
                    Text("Calculando consistência…", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        if (ok) "Consistente: RC = ${ahp.consistencyRatio.fmt()} ≤ 0,10" else "Inconsistente: RC = ${ahp.consistencyRatio.fmt()} > 0,10",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text("λmax = ${ahp.lambdaMax.fmt()} · IC = ${ahp.consistencyIndex.fmt()} · RI = ${ahp.randomIndex.fmt(2)}", style = MaterialTheme.typography.bodySmall)
                    if (!ok) {
                        val suffix = if (mostInconsistentLabel != null) " ($mostInconsistentLabel)" else ""
                        Text("Revise o par destacado$suffix para liberar o avanço.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** Texto explicando o que os demais julgamentos implicam para o par mais inconsistente (RF10). */
fun inconsistencyHint(first: String, second: String, pair: InconsistentPair): String {
    val r = pair.suggested
    val tail = if (r >= 1.0) "$first ≈ ${r.fmt(1)}× mais importante que $second" else "$second ≈ ${(1.0 / r).fmt(1)}× mais importante que $first"
    return "Par mais inconsistente. Os demais julgamentos sugerem: $tail."
}

/** Comparação pareada: posição 0 = iguais; negativo favorece [first]; positivo favorece [second]. */
@Composable
fun SaatyComparisonItem(
    index: Int,
    first: String,
    second: String,
    position: Int,
    hint: String?,
    onPositionChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val highlighted = hint != null
    val sentence = judgmentSentence(first, second, position)
    Card(
        modifier = modifier.fillMaxWidth().testTag(if (highlighted) "pair-highlight" else "pair-$index"),
        colors = CardDefaults.cardColors(containerColor = if (highlighted) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant),
        border = if (highlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.error) else null
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(first, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(second, Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            Slider(
                value = position.toFloat(),
                onValueChange = { onPositionChange(it.roundToInt()) },
                valueRange = -8f..8f,
                steps = 15,
                modifier = Modifier.semantics { contentDescription = "Comparação entre $first e $second. $sentence" }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("9 · 7 · 5 · 3", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("3 · 5 · 7 · 9", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(sentence, style = MaterialTheme.typography.bodyMedium)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Destaque do vencedor: cartão âmbar (texto escuro), elevação superior e estrela. */
@Composable
fun WinnerCard(result: EvaluationResult, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("winner-card"),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(Icons.Default.Star, contentDescription = "Melhor opção", modifier = Modifier.size(48.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("1º lugar · Melhor opção", style = MaterialTheme.typography.labelLarge)
                Text(result.product.name, style = MaterialTheme.typography.headlineSmall)
                Text("CCi ${result.closenessCoefficient.fmt()}", style = MaterialTheme.typography.titleMedium)
                Text("S⁺ ${result.distanceToIdeal.fmt()} · S⁻ ${result.distanceToAntiIdeal.fmt()}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun RankingItem(result: EvaluationResult, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("ranking-item-${result.rankPosition}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Text("${result.rankPosition}", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f)) {
                Text(result.product.name, style = MaterialTheme.typography.titleMedium)
                Text("S⁺ ${result.distanceToIdeal.fmt()} · S⁻ ${result.distanceToAntiIdeal.fmt()}", style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(result.closenessCoefficient.fmt(), style = MaterialTheme.typography.titleMedium)
                Text("CCi", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Barras horizontais de CCi (0–1) com legenda textual; acessível por texto. */
@Composable
fun CcBarChart(results: List<EvaluationResult>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) {
        contentDescription = "Gráfico de CCi: " + results.joinToString("; ") { "${it.product.name} ${it.closenessCoefficient.fmt(3)}" }
    }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        results.forEach { r ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(r.product.name, Modifier.width(130.dp), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(r.closenessCoefficient.toFloat().coerceIn(0f, 1f)).background(
                            if (r.rankPosition == 1) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    )
                }
                Text(r.closenessCoefficient.fmt(3), Modifier.width(48.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(2.dp))
        Text("CCi varia de 0 a 1; quanto maior, mais próximo da solução ideal. Âmbar = 1º lugar.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Valores formatados para tabelas de produtos/critérios. */
fun productAttributes(data: CategoryData, product: Product, max: Int = 3): List<String> =
    data.criteria.take(max).map { c -> "${c.name}: ${data.valueOf(product.id, c.id).fmtValue()} ${c.unit}" }
