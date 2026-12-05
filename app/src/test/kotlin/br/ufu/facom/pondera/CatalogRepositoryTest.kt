package br.ufu.facom.pondera

import br.ufu.facom.pondera.data.local.CatalogCacheDao
import br.ufu.facom.pondera.data.local.CatalogCacheEntity
import br.ufu.facom.pondera.data.remote.CatalogApi
import br.ufu.facom.pondera.data.repository.CatalogRepositoryImpl
import br.ufu.facom.pondera.domain.CatalogSource
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** T11: Testes da cadeia de fallback do repositório (Rede -> Cache Room -> Assets -> Erro). */
class CatalogRepositoryTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val validJson get() = File("src/main/assets/catalog.json").readText()

    private class FakeCacheDao(var stored: CatalogCacheEntity? = null) : CatalogCacheDao {
        override suspend fun get(): CatalogCacheEntity? = stored
        override suspend fun upsert(entity: CatalogCacheEntity) {
            stored = entity
        }
    }

    private fun apiReturning(block: () -> String): CatalogApi = object : CatalogApi {
        override suspend fun fetchCatalog(url: String): ResponseBody =
            block().toResponseBody("application/json".toMediaType())
    }

    @Test fun t11_remoteSuccessUpdatesCacheAndReturnsRemote() = runBlocking {
        val dao = FakeCacheDao()
        val repo = CatalogRepositoryImpl(
            api = apiReturning { validJson },
            catalogUrl = "https://example.org/catalog.json",
            cacheDao = dao,
            json = json,
            readAssetText = { error("não deve usar assets quando a rede responde") }
        )
        val result = repo.loadCatalog().getOrThrow()
        assertEquals(CatalogSource.REMOTE, result.source)
        assertEquals(2, result.catalog.categories.size)
        assertEquals(validJson, dao.stored?.json)
    }

    @Test fun t11_networkFailureFallsBackToCache() = runBlocking {
        val dao = FakeCacheDao(CatalogCacheEntity(json = validJson, savedAt = 123L))
        val repo = CatalogRepositoryImpl(
            api = apiReturning { throw IOException("Sem rede") },
            catalogUrl = "https://example.org/catalog.json",
            cacheDao = dao,
            json = json,
            readAssetText = { error("não deve usar assets quando há cache válido") }
        )
        val result = repo.loadCatalog().getOrThrow()
        assertEquals(CatalogSource.CACHE, result.source)
    }

    @Test fun t11_invalidRemoteDoesNotOverwriteValidCache() = runBlocking {
        val dao = FakeCacheDao(CatalogCacheEntity(json = validJson, savedAt = 123L))
        val repo = CatalogRepositoryImpl(
            api = apiReturning { """{"version":1,"categories":[]}""" },
            catalogUrl = "https://example.org/catalog.json",
            cacheDao = dao,
            json = json,
            readAssetText = { error("não deve chegar a assets") }
        )
        val result = repo.loadCatalog().getOrThrow()
        assertEquals(CatalogSource.CACHE, result.source)
        assertEquals(validJson, dao.stored?.json)
    }

    @Test fun t11_corruptCacheFallsBackToAssets() = runBlocking {
        val dao = FakeCacheDao(CatalogCacheEntity(json = "{corrupt", savedAt = 123L))
        val repo = CatalogRepositoryImpl(
            api = apiReturning { throw IOException("Sem rede") },
            catalogUrl = "https://example.org/catalog.json",
            cacheDao = dao,
            json = json,
            readAssetText = { validJson }
        )
        val result = repo.loadCatalog().getOrThrow()
        assertEquals(CatalogSource.ASSETS, result.source)
    }

    @Test fun t11_allSourcesUnavailableReturnsFailure() = runBlocking {
        val dao = FakeCacheDao(null)
        val repo = CatalogRepositoryImpl(
            api = apiReturning { throw IOException("Sem rede") },
            catalogUrl = "",
            cacheDao = dao,
            json = json,
            readAssetText = { throw IOException("Sem asset") }
        )
        val res = repo.loadCatalog()
        assertTrue(res.isFailure)
        assertNull(dao.stored)
    }

    @Test fun t11_realRetrofitAndOkHttpFetchAndCacheFallback() = runBlocking {
        val bodyBytes = validJson.toByteArray(Charsets.UTF_8)
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val serverThread = thread(isDaemon = true) {
            runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val header = "HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${bodyBytes.size}\r\nConnection: close\r\n\r\n"
                    socket.getOutputStream().apply {
                        write(header.toByteArray(Charsets.US_ASCII))
                        write(bodyBytes)
                        flush()
                    }
                }
            }
        }
        val url = "http://127.0.0.1:${server.localPort}/catalog.json"
        val dao = FakeCacheDao()
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
        val api = Retrofit.Builder()
            .baseUrl("https://localhost/")
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CatalogApi::class.java)
        val repo = CatalogRepositoryImpl(api, url, dao, json) { error("não deve usar assets") }

        try {
            val online = repo.loadCatalog().getOrThrow()
            assertEquals(CatalogSource.REMOTE, online.source)
            assertEquals(2, online.catalog.categories.size)
            assertTrue(online.catalog.categories.flatMap { it.products }.all { !it.imageUrl.isNullOrBlank() })
        } finally {
            server.close()
            serverThread.join(1_000)
        }

        // Após desligar o servidor (simula modo avião), deve cair no cache salvo.
        val offline = repo.loadCatalog().getOrThrow()
        assertEquals(CatalogSource.CACHE, offline.source)
    }
}
