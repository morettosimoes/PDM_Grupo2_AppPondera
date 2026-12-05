package br.ufu.facom.pondera.data.mapper

import br.ufu.facom.pondera.core.model.EvaluationInput
import br.ufu.facom.pondera.core.model.Judgment
import br.ufu.facom.pondera.core.model.Product
import br.ufu.facom.pondera.data.remote.CriterionDto
import br.ufu.facom.pondera.data.remote.ProductDto
import kotlinx.serialization.Serializable

@Serializable
data class JudgmentSnapshot(val i: Int, val j: Int, val value: Int, val favorsFirst: Boolean)

/** Dados mínimos para reproduzir uma avaliação mesmo que o catálogo remoto mude depois. */
@Serializable
data class EvaluationSnapshot(
    val schema: Int = 1,
    val categoryId: String,
    val categoryName: String,
    val demonstrative: Boolean,
    val criteria: List<CriterionDto>,
    val products: List<ProductDto>,
    val values: List<List<Double>>,
    val judgments: List<JudgmentSnapshot>
)

fun EvaluationInput.toSnapshot() = EvaluationSnapshot(
    categoryId = categoryId,
    categoryName = categoryName,
    demonstrative = demonstrative,
    criteria = criteria.map { CriterionDto(it.id, it.code, it.name, it.type.name, it.unit, it.description) },
    products = products.map { ProductDto(it.id, it.name, it.model, it.manufacturer, it.description, it.imageUrl) },
    values = values,
    judgments = judgments.map { JudgmentSnapshot(it.i, it.j, it.value, it.favorsFirst) }
)

fun EvaluationSnapshot.toInput() = EvaluationInput(
    categoryId = categoryId,
    categoryName = categoryName,
    demonstrative = demonstrative,
    criteria = criteria.map { it.toDomain(categoryId) },
    products = products.map { Product(it.id, categoryId, it.name, it.model, it.manufacturer, it.description, it.imageUrl) },
    values = values,
    judgments = judgments.map { Judgment(it.i, it.j, it.value, it.favorsFirst) }
)
