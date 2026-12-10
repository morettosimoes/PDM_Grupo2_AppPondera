package br.ufu.facom.pondera.di

import android.content.Context
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import br.ufu.facom.pondera.BuildConfig
import br.ufu.facom.pondera.data.local.PonderaDatabase
import br.ufu.facom.pondera.data.remote.CatalogApi
import br.ufu.facom.pondera.data.repository.CatalogRepository
import br.ufu.facom.pondera.data.repository.CatalogRepositoryImpl
import br.ufu.facom.pondera.data.repository.HistoryRepository
import br.ufu.facom.pondera.presentation.catalog.CatalogViewModel
import br.ufu.facom.pondera.presentation.evaluation.EvaluationViewModel
import br.ufu.facom.pondera.presentation.history.HistoryDetailViewModel
import br.ufu.facom.pondera.presentation.history.HistoryViewModel
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Injeção de dependência manual (sem Hilt) centralizada no ciclo de vida da Application.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val json by lazy { Json { ignoreUnknownKeys = true } }

    private val database: PonderaDatabase by lazy {
        Room.databaseBuilder(appContext, PonderaDatabase::class.java, "pondera.db").build()
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "PonderaAndroid/1.0 (FACOM32503 UFU)")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    // A baseUrl é obrigatória no Retrofit, mas a requisição usa @Url completa (BuildConfig.CATALOG_URL).
    private val api: CatalogApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://localhost/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CatalogApi::class.java)
    }

    val catalogRepository: CatalogRepository by lazy {
        CatalogRepositoryImpl(appContext, api, BuildConfig.CATALOG_URL, database.catalogCacheDao(), json)
    }

    val historyRepository: HistoryRepository by lazy { HistoryRepository(database.evaluationDao(), json) }

    val catalogViewModelFactory by lazy { viewModelFactory { initializer { CatalogViewModel(catalogRepository) } } }
    val evaluationViewModelFactory by lazy { viewModelFactory { initializer { EvaluationViewModel(historyRepository) } } }
    val historyViewModelFactory by lazy { viewModelFactory { initializer { HistoryViewModel(historyRepository) } } }

    fun historyDetailFactory(id: Long) = viewModelFactory { initializer { HistoryDetailViewModel(historyRepository, id) } }
}
