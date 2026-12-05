package br.ufu.facom.pondera.data.remote

import kotlinx.serialization.Serializable

/** Formato do catálogo JSON (remoto, cache e assets). Veja docs/DATA_MODEL.md. */
@Serializable
data class CatalogDto(val version: Int = 1, val categories: List<CategoryDto>)

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val description: String = "",
    val icon: String = "",
    val demonstrative: Boolean = true,
    val criteria: List<CriterionDto>,
    val products: List<ProductDto>
)

@Serializable
data class CriterionDto(
    val id: String,
    val code: String,
    val name: String,
    /** "BENEFIT" ou "COST". */
    val type: String,
    val unit: String,
    val description: String = ""
)

@Serializable
data class ProductDto(
    val id: String,
    val name: String,
    val model: String = "",
    val manufacturer: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    /** Valor do produto por id de critério. */
    val values: Map<String, Double> = emptyMap()
)
