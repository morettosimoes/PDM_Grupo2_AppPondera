package br.ufu.facom.pondera.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.ufu.facom.pondera.core.model.Product
import br.ufu.facom.pondera.domain.Catalog
import br.ufu.facom.pondera.domain.CatalogSource
import br.ufu.facom.pondera.domain.CategoryData
import br.ufu.facom.pondera.ui.components.CategoryCard
import br.ufu.facom.pondera.ui.components.DemonstrationLabel
import br.ufu.facom.pondera.ui.components.EmptyState
import br.ufu.facom.pondera.ui.components.MatrixTable
import br.ufu.facom.pondera.ui.components.PonderaBottomBar
import br.ufu.facom.pondera.ui.components.PonderaTopBar
import br.ufu.facom.pondera.ui.components.ProductCard
import br.ufu.facom.pondera.ui.components.ProductImage
import br.ufu.facom.pondera.ui.components.productAttributes
import br.ufu.facom.pondera.ui.fmtValue
import br.ufu.facom.pondera.ui.shortLabel

/** Tela 2 — Categorias (RF01). */
@Composable
fun CategoriesScreen(
    catalog: Catalog,
    source: CatalogSource = CatalogSource.ASSETS,
    onCategory: (String) -> Unit,
    onHistory: () -> Unit
) {
    Scaffold(
        topBar = { PonderaTopBar("Pondera") },
        bottomBar = { PonderaBottomBar(selected = 0, onCategories = {}, onHistory = onHistory) }
    ) { padding ->
        if (catalog.categories.isEmpty()) {
            EmptyState("Nenhuma categoria", "O catálogo não possui categorias disponíveis.", Modifier.padding(padding))
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("Selecione uma categoria", style = MaterialTheme.typography.headlineSmall)
                    Text("Avalie e ranqueie produtos com critérios de decisão.", style = MaterialTheme.typography.bodyMedium)
                }
                items(catalog.categories, key = { it.category.id }) { c -> CategoryCard(c, onClick = { onCategory(c.category.id) }) }
                item {
                    val sourceLabel = when (source) {
                        CatalogSource.REMOTE -> "Catálogo carregado da fonte remota (HTTPS/JSON)."
                        CatalogSource.CACHE -> "Catálogo carregado do cache local (offline)."
                        CatalogSource.ASSETS -> "Catálogo carregado dos assets locais (demonstrativo)."
                    }
                    Text(sourceLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Tela 3 — Produtos da categoria (RF02), com acesso aos detalhes e ao início da avaliação. Sem ranking. */
@Composable
fun ProductsScreen(data: CategoryData?, onBack: () -> Unit, onDetails: (String) -> Unit, onStart: () -> Unit) {
    Scaffold(
        topBar = { PonderaTopBar(data?.category?.name ?: "Produtos", onBack) },
        bottomBar = {
            if (data != null) {
                Surface(tonalElevation = 3.dp) {
                    Button(onClick = onStart, modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp)) { Text("Iniciar avaliação") }
                }
            }
        }
    ) { padding ->
        if (data == null) {
            EmptyState("Categoria não encontrada", "Volte e selecione outra categoria.", Modifier.padding(padding))
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (data.category.demonstrative) item { DemonstrationLabel() }
                item { Text("${data.products.size} alternativas em avaliação", style = MaterialTheme.typography.titleMedium) }
                items(data.products, key = { it.id }) { p ->
                    ProductCard(p, productAttributes(data, p), onDetails = { onDetails(p.id) })
                }
            }
        }
    }
}

/** Tela de detalhes do produto (RF15) — sem estado, testável. */
@Composable
fun ProductDetailContent(data: CategoryData, product: Product, onBack: () -> Unit) {
    Scaffold(topBar = { PonderaTopBar(product.name, onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProductImage(product.imageUrl, product.name, Modifier.fillMaxWidth().height(200.dp))
            if (data.category.demonstrative) DemonstrationLabel()
            Text(product.name, style = MaterialTheme.typography.headlineSmall)
            Text("Modelo: ${product.model}", style = MaterialTheme.typography.bodyLarge)
            Text("Fabricante: ${product.manufacturer}", style = MaterialTheme.typography.bodyLarge)
            if (product.description.isNotBlank()) Text(product.description, style = MaterialTheme.typography.bodyMedium)
            Text("Atributos", style = MaterialTheme.typography.titleMedium)
            MatrixTable(
                headers = listOf("Valor", "Unidade", "Tipo"),
                rowLabels = data.criteria.map { it.name },
                cells = data.criteria.map { listOf(data.valueOf(product.id, it.id).fmtValue(), it.unit, it.type.shortLabel()) },
                labelWidth = 150, cellWidth = 110
            )
        }
    }
}

@Composable
fun ProductDetailScreen(data: CategoryData?, productId: String, onBack: () -> Unit) {
    val product = data?.products?.firstOrNull { it.id == productId }
    if (data == null || product == null) {
        Scaffold(topBar = { PonderaTopBar("Produto", onBack) }) { EmptyState("Produto não encontrado", "Volte e selecione outro produto.", Modifier.padding(it)) }
    } else {
        ProductDetailContent(data, product, onBack)
    }
}
