package br.ufu.facom.pondera.data.repository

import android.content.Context
import br.ufu.facom.pondera.data.local.CatalogCacheDao
import br.ufu.facom.pondera.data.local.CatalogCacheEntity
import br.ufu.facom.pondera.data.mapper.toDomain
import br.ufu.facom.pondera.data.remote.CatalogApi
import br.ufu.facom.pondera.data.remote.CatalogDto
import br.ufu.facom.pondera.domain.Catalog
import br.ufu.facom.pondera.domain.CatalogLoad
import br.ufu.facom.pondera.domain.CatalogSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json

interface CatalogRepository {
    /** Rede → cache Room → JSON de assets (demonstrativo). Falha somente se nenhuma fonte válida existir. */
    suspend fun loadCatalog(): Result<CatalogLoad>
}

class CatalogRepositoryImpl(
    private val api: CatalogApi,
    private val catalogUrl: String,
    private val cacheDao: CatalogCacheDao,
    private val json: Json,
    private val readAssetText: () -> String
) : CatalogRepository {

    constructor(
        context: Context,
        api: CatalogApi,
        catalogUrl: String,
        cacheDao: CatalogCacheDao,
        json: Json
    ) : this(
        api = api,
        catalogUrl = catalogUrl,
        cacheDao = cacheDao,
        json = json,
        readAssetText = { context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() } }
    )

    override suspend fun loadCatalog(): Result<CatalogLoad> = withContext(Dispatchers.IO) {
        fromRemote()?.let { return@withContext Result.success(it) }
        fromCache()?.let { return@withContext Result.success(it) }
        fromAssets()?.let { return@withContext Result.success(it) }
        Result.failure(IllegalStateException("Não foi possível carregar o catálogo (sem rede, sem cache e sem arquivo local válido)."))
    }

    private fun parse(text: String): Catalog = json.decodeFromString<CatalogDto>(text).toDomain()

    private suspend fun fromRemote(): CatalogLoad? {
        if (catalogUrl.isBlank()) return null
        return try {
            val text = withTimeout(REMOTE_TIMEOUT_MS) { api.fetchCatalog(catalogUrl).string() }
            val catalog = parse(text) // valida antes de persistir
            cacheDao.upsert(CatalogCacheEntity(json = text, savedAt = System.currentTimeMillis()))
            CatalogLoad(catalog, CatalogSource.REMOTE)
        } catch (e: TimeoutCancellationException) {
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun fromCache(): CatalogLoad? = try {
        cacheDao.get()?.let { CatalogLoad(parse(it.json), CatalogSource.CACHE) }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        null // cache corrompido: ignora e segue para assets
    }

    private fun fromAssets(): CatalogLoad? = try {
        val text = readAssetText()
        CatalogLoad(parse(text), CatalogSource.ASSETS)
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val ASSET_NAME = "catalog.json"
        const val REMOTE_TIMEOUT_MS = 10_000L
    }
}
