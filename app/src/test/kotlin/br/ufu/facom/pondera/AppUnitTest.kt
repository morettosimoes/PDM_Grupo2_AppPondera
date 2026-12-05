package br.ufu.facom.pondera

import br.ufu.facom.pondera.core.engine.EvaluationRunner
import br.ufu.facom.pondera.core.model.Judgment
import br.ufu.facom.pondera.data.mapper.CatalogValidationException
import br.ufu.facom.pondera.data.mapper.EvaluationSnapshot
import br.ufu.facom.pondera.data.mapper.toDomain
import br.ufu.facom.pondera.data.mapper.toInput
import br.ufu.facom.pondera.data.mapper.toSnapshot
import br.ufu.facom.pondera.data.remote.CatalogDto
import br.ufu.facom.pondera.presentation.evaluation.EvaluationUiState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Testes JVM da camada de dados/apresentação que não dependem de Android. */
class AppUnitTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val assetText get() = File("src/main/assets/catalog.json").readText()

    @Test fun catalogAssetIsValidAndHasTwoCategories() {
        val catalog = json.decodeFromString<CatalogDto>(assetText).toDomain()
        assertEquals(2, catalog.categories.size)
        assertTrue(catalog.categories.all { it.criteria.size == 5 && it.products.size == 4 && it.category.demonstrative })
        assertTrue(catalog.categories.flatMap { it.products }.all { it.imageUrl?.startsWith("https://") == true })
    }

    @Test(expected = CatalogValidationException::class)
    fun catalogWithMissingValueIsRejected() {
        val dto = json.decodeFromString<CatalogDto>(assetText)
        val broken = dto.copy(categories = dto.categories.map { c -> c.copy(products = c.products.map { it.copy(values = it.values - "preco") }) })
        broken.toDomain()
    }

    @Test(expected = CatalogValidationException::class)
    fun catalogWithInvalidTypeIsRejected() {
        val dto = json.decodeFromString<CatalogDto>(assetText)
        dto.copy(categories = dto.categories.map { c -> c.copy(criteria = c.criteria.map { it.copy(type = "XYZ") }) }).toDomain()
    }

    @Test fun parseValueAcceptsCommaAndRejectsInvalid() {
        assertEquals(2.6, EvaluationUiState.parseValue("2,6")!!, 1e-12)
        assertEquals(9500.0, EvaluationUiState.parseValue(" 9500 ")!!, 1e-12)
        assertNull(EvaluationUiState.parseValue(""))
        assertNull(EvaluationUiState.parseValue("-1"))
        assertNull(EvaluationUiState.parseValue("abc"))
        assertNull(EvaluationUiState.parseValue("Infinity"))
        assertNull(EvaluationUiState.parseValue("NaN"))
        assertEquals("2,6", EvaluationUiState.formatPlain(2.6))
        assertEquals("9500", EvaluationUiState.formatPlain(9500.0))
    }

    @Test fun historySnapshotReproducesTheSameRanking() {
        val data = json.decodeFromString<CatalogDto>(assetText).toDomain().categories.first()
        val input = br.ufu.facom.pondera.core.model.EvaluationInput(
            data.category.id, data.category.name, true, data.criteria, data.products,
            data.products.map { p -> data.criteria.map { c -> data.valueOf(p.id, c.id) } },
            EvaluationUiState.pairsOf(5).map { (i, j) -> Judgment(i, j, 1) }
        )
        val original = EvaluationRunner.run(input)
        val text = json.encodeToString(EvaluationSnapshot.serializer(), input.toSnapshot())
        val reopened = EvaluationRunner.run(json.decodeFromString(EvaluationSnapshot.serializer(), text).toInput())
        assertEquals(original.topsis.results.map { it.product.id }, reopened.topsis.results.map { it.product.id })
        assertEquals(original.topsis.results.first().closenessCoefficient, reopened.topsis.results.first().closenessCoefficient, 1e-12)
    }
}
