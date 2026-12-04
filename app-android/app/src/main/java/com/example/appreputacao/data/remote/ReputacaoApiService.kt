package com.example.appreputacao.data.remote

import com.example.appreputacao.data.model.AvaliacaoCreateRequest
import com.example.appreputacao.data.model.AvaliacaoCreateResponse
import com.example.appreputacao.data.model.AvaliacaoNegativaItem
import com.example.appreputacao.data.model.AvaliacaoResolverResponse
import com.example.appreputacao.data.model.EmpresaPublicaResponse
import com.example.appreputacao.data.model.LoginRequest
import com.example.appreputacao.data.model.LoginResponse
import com.example.appreputacao.data.model.MetricasEmpresaResponse
import com.example.appreputacao.data.model.RegistroContaRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato Retrofit2 mapeado exatamente para as rotas REST da API FastAPI.
 */
interface ReputacaoApiService {

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    @POST("auth/registrar")
    suspend fun registrar(
        @Body request: RegistroContaRequest
    ): Response<LoginResponse>

    @GET("empresas/{idEmpresa}/publico")
    suspend fun obterEmpresaPublica(
        @Path("idEmpresa") idEmpresa: Int,
        @Query("campanha") campanha: String? = "totem-recepcao"
    ): Response<EmpresaPublicaResponse>

    @GET("empresas/{idEmpresa}/metricas")
    suspend fun obterMetricas(
        @Path("idEmpresa") idEmpresa: Int,
        @Header("Authorization") bearerToken: String
    ): Response<MetricasEmpresaResponse>

    @POST("avaliacoes")
    suspend fun enviarAvaliacao(
        @Body request: AvaliacaoCreateRequest
    ): Response<AvaliacaoCreateResponse>

    @GET("avaliacoes/negativas")
    suspend fun listarNegativas(
        @Header("Authorization") bearerToken: String,
        @Query("status") status: String = "PENDENTE",
        @Query("busca") busca: String? = null
    ): Response<List<AvaliacaoNegativaItem>>

    @PATCH("avaliacoes/{idAvaliacao}/resolver")
    suspend fun resolverAvaliacao(
        @Path("idAvaliacao") idAvaliacao: Int,
        @Header("Authorization") bearerToken: String
    ): Response<AvaliacaoResolverResponse>
}
