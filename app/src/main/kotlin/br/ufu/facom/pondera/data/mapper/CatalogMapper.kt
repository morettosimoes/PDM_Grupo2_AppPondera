package br.ufu.facom.pondera.data.mapper

import br.ufu.facom.pondera.core.engine.AhpEngine
import br.ufu.facom.pondera.core.model.Category
import br.ufu.facom.pondera.core.model.Criterion
import br.ufu.facom.pondera.core.model.CriterionType
import br.ufu.facom.pondera.core.model.Product
import br.ufu.facom.pondera.data.remote.CatalogDto
import br.ufu.facom.pondera.data.remote.CategoryDto
import br.ufu.facom.pondera.data.remote.CriterionDto
import br.ufu.facom.pondera.domain.Catalog
import br.ufu.facom.pondera.domain.CategoryData

/** JSON inválido ou incoerente (nunca é persistido no cache). */
class CatalogValidationException(message: String) : Exception(message)

/** Valida o DTO (esquema, tipos, valores) e converte para o domínio. */
fun CatalogDto.toDomain(): Catalog {
    if (categories.isEmpty()) throw CatalogValidationException("O catálogo não possui categorias.")
    if (categories.map { it.id }.toSet().size != categories.size) throw CatalogValidationException("Há categorias com id duplicado.")
    return Catalog(categories.map { it.toDomain() })
}

fun CriterionDto.toDomain(categoryId: String): Criterion {
    val t = runCatching { CriterionType.valueOf(type.uppercase()) }
        .getOrElse { throw CatalogValidationException("Tipo de critério inválido \"$type\" em $id (use BENEFIT ou COST).") }
    return Criterion(id, categoryId, code, name, t, unit, description)
}

private fun CategoryDto.toDomain(): CategoryData {
    if (criteria.size !in AhpEngine.MIN_CRITERIA..AhpEngine.MAX_CRITERIA) {
        throw CatalogValidationException("A categoria \"$id\" deve ter de 2 a 10 critérios.")
    }
    if (criteria.map { it.id }.toSet().size != criteria.size) throw CatalogValidationException("A categoria \"$id\" tem critérios duplicados.")
    if (products.size < 2) throw CatalogValidationException("A categoria \"$id\" deve ter ao menos 2 produtos.")
    if (products.map { it.id }.toSet().size != products.size) throw CatalogValidationException("A categoria \"$id\" tem produtos com id duplicado.")
    val crit = criteria.map { it.toDomain(id) }
    for (p in products) for (c in criteria) {
        val v = p.values[c.id] ?: throw CatalogValidationException("O produto \"${p.id}\" não tem valor para o critério \"${c.id}\".")
        if (!v.isFinite() || v < 0.0) throw CatalogValidationException("Valor inválido (negativo ou não finito) em \"${p.id}\"/\"${c.id}\".")
    }
    return CategoryData(
        category = Category(id, name, description, icon, demonstrative),
        criteria = crit,
        products = products.map { Product(it.id, id, it.name, it.model, it.manufacturer, it.description, it.imageUrl?.takeIf { u -> u.isNotBlank() }) },
        values = products.associate { it.id to crit.associate { c -> c.id to it.values.getValue(c.id) } }
    )
}
