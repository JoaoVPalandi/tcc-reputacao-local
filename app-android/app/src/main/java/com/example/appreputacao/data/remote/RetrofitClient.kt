package com.example.appreputacao.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Fábrica do cliente Retrofit2 + Gson.
 * Usa `http://10.0.2.2:8000/` como endereço padrão para comunicação com o localhost
 * do computador host a partir do Emulador Android, permitindo troca dinâmica para IP local.
 */
object RetrofitClient {

    const val DEFAULT_BASE_URL = "http://10.0.2.2:8000/"

    @Volatile
    private var cachedUrl: String? = null

    @Volatile
    private var cachedService: ReputacaoApiService? = null

    private val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    /**
     * Garante esquema HTTP/HTTPS e barra final exigida pelo Retrofit.
     */
    fun normalizarBaseUrl(urlBruta: String): String {
        val limpa = urlBruta.trim()
        if (limpa.isEmpty()) return DEFAULT_BASE_URL

        val comEsquema = if (limpa.startsWith("http://", ignoreCase = true) ||
            limpa.startsWith("https://", ignoreCase = true)
        ) {
            limpa
        } else {
            "http://$limpa"
        }

        return if (comEsquema.endsWith("/")) comEsquema else "$comEsquema/"
    }

    /**
     * Retorna a instância de serviço configurada para a URL base informada.
     */
    fun getService(baseUrl: String = DEFAULT_BASE_URL): ReputacaoApiService {
        val urlNormalizada = normalizarBaseUrl(baseUrl)
        val serviceAtual = cachedService
        if (serviceAtual != null && cachedUrl == urlNormalizada) {
            return serviceAtual
        }

        return synchronized(this) {
            val serviceEmCache = cachedService
            if (serviceEmCache != null && cachedUrl == urlNormalizada) {
                serviceEmCache
            } else {
                val retrofit = Retrofit.Builder()
                    .baseUrl(urlNormalizada)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                val novoService = retrofit.create(ReputacaoApiService::class.java)
                cachedUrl = urlNormalizada
                cachedService = novoService
                novoService
            }
        }
    }
}
