package br.ufu.facom.pondera.domain

import br.ufu.facom.pondera.core.model.Category
import br.ufu.facom.pondera.core.model.Criterion
import br.ufu.facom.pondera.core.model.EvaluationReport
import br.ufu.facom.pondera.core.model.Product

/** Categoria com critérios, produtos e valores (valores[produtoId][criterioId]). */
data class CategoryData(
    val category: Category,
    val criteria: List<Criterion>,
    val products: List<Product>,
    val values: Map<String, Map<String, Double>>
) {
    fun valueOf(productId: String, criterionId: String): Double = values.getValue(productId).getValue(criterionId)
}

data class Catalog(val categories: List<CategoryData>) {
    fun find(categoryId: String): CategoryData? = categories.firstOrNull { it.category.id == categoryId }
}

/** De onde o catálogo foi carregado (a UI não depende disso; usado apenas para informação). */
enum class CatalogSource { REMOTE, CACHE, ASSETS }

data class CatalogLoad(val catalog: Catalog, val source: CatalogSource)

/** Resumo para listar o histórico. */
data class HistoryItem(
    val id: Long,
    val createdAt: Long,
    val categoryName: String,
    val winnerName: String,
    val consistencyRatio: Double
)

data class HistoryEntry(val id: Long, val createdAt: Long, val report: EvaluationReport)
