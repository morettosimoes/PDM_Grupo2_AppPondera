package br.ufu.facom.pondera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Tabela simples com rolagem horizontal (nunca corta conteúdo em telas estreitas). */
@Composable
fun MatrixTable(
    headers: List<String>,
    rowLabels: List<String>,
    cells: List<List<String>>,
    modifier: Modifier = Modifier,
    labelWidth: Int = 120,
    cellWidth: Int = 84
) {
    Column(modifier.horizontalScroll(rememberScrollState())) {
        Row(Modifier.background(MaterialTheme.colorScheme.primaryContainer)) {
            Text("", Modifier.width(labelWidth.dp).padding(8.dp))
            headers.forEach {
                Text(it, Modifier.width(cellWidth.dp).padding(8.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
            }
        }
        rowLabels.forEachIndexed { i, label ->
            Row {
                Text(label, Modifier.width(labelWidth.dp).padding(8.dp), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                cells[i].forEach {
                    Text(it, Modifier.width(cellWidth.dp).padding(8.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                }
            }
            HorizontalDivider()
        }
    }
}
