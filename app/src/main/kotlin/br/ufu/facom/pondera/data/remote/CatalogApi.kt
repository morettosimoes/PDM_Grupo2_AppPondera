package br.ufu.facom.pondera.data.remote

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Url

/** Busca o JSON bruto do catálogo (a validação e o cache do texto são feitos pelo repositório). */
interface CatalogApi {
    @GET
    suspend fun fetchCatalog(@Url url: String): ResponseBody
}
