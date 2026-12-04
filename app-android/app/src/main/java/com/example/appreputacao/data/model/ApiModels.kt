package com.example.appreputacao.data.model

import com.google.gson.annotations.SerializedName

/**
 * Payload de autenticação enviado para POST /auth/login.
 */
data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("senha") val senha: String
)

/**
 * Payload de criação de conta enviado para POST /auth/registrar.
 */
data class RegistroContaRequest(
    @SerializedName("nome_fantasia") val nomeFantasia: String,
    @SerializedName("cnpj") val cnpj: String,
    @SerializedName("link_google_review") val linkGoogleReview: String,
    @SerializedName("cep") val cep: String? = null,
    @SerializedName("logradouro") val logradouro: String? = null,
    @SerializedName("cidade") val cidade: String? = null,
    @SerializedName("uf") val uf: String? = null,
    @SerializedName("admin_nome") val adminNome: String,
    @SerializedName("admin_email") val adminEmail: String,
    @SerializedName("admin_senha") val adminSenha: String
)

/**
 * Dados básicos do usuário logado e de sua empresa vinculada.
 */
data class UsuarioResumo(
    @SerializedName("id_usuario") val idUsuario: Int,
    @SerializedName("id_empresa") val idEmpresa: Int,
    @SerializedName("nome") val nome: String,
    @SerializedName("email") val email: String,
    @SerializedName("perfil") val perfil: String,
    @SerializedName("nome_fantasia_empresa") val nomeFantasiaEmpresa: String
)

/**
 * Resposta de autenticação retornada por POST /auth/login.
 */
data class LoginResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("usuario") val usuario: UsuarioResumo
)

/**
 * Profissional ativo exibido como opção no modo Totem.
 */
data class ProfissionalPublico(
    @SerializedName("id_profissional") val idProfissional: Int,
    @SerializedName("nome") val nome: String,
    @SerializedName("cargo_especialidade") val cargoEspecialidade: String? = null
)

/**
 * Campanha pública vinculada à coleta do Totem.
 */
data class CampanhaPublica(
    @SerializedName("id_campanha") val idCampanha: Int,
    @SerializedName("titulo") val titulo: String,
    @SerializedName("canal") val canal: String,
    @SerializedName("codigo_slug") val codigoSlug: String
)

/**
 * Resposta pública da empresa obtida em GET /empresas/{id_empresa}/publico.
 */
data class EmpresaPublicaResponse(
    @SerializedName("id_empresa") val idEmpresa: Int,
    @SerializedName("nome_fantasia") val nomeFantasia: String,
    @SerializedName("link_google_review") val linkGoogleReview: String,
    @SerializedName("profissionais") val profissionais: List<ProfissionalPublico> = emptyList(),
    @SerializedName("campanha") val campanha: CampanhaPublica? = null
)

/**
 * Payload enviado para POST /avaliacoes pelo modo Totem.
 */
data class AvaliacaoCreateRequest(
    @SerializedName("id_empresa") val idEmpresa: Int,
    @SerializedName("nota") val nota: Int,
    @SerializedName("nome_cliente") val nomeCliente: String? = null,
    @SerializedName("telefone_cliente") val telefoneCliente: String? = null,
    @SerializedName("comentario_interno") val comentarioInterno: String? = null,
    @SerializedName("id_profissional") val idProfissional: Int? = null,
    @SerializedName("id_campanha") val idCampanha: Int? = null,
    @SerializedName("codigo_campanha") val codigoCampanha: String? = null
)

/**
 * Resposta da API após aplicar a regra de triagem inteligente em POST /avaliacoes.
 */
data class AvaliacaoCreateResponse(
    @SerializedName("id_avaliacao") val idAvaliacao: Int,
    @SerializedName("id_empresa") val idEmpresa: Int,
    @SerializedName("nota") val nota: Int,
    @SerializedName("redirecionado_google") val redirecionadoGoogle: Boolean,
    @SerializedName("status_tratativa") val statusTratativa: String,
    @SerializedName("link_google_review") val linkGoogleReview: String? = null,
    @SerializedName("mensagem") val mensagem: String,
    @SerializedName("data_avaliacao") val dataAvaliacao: String
)

/**
 * Contagem absoluta de notas de 1 a 5.
 */
data class DistribuicaoNotas(
    @SerializedName("nota_1") val nota1: Int = 0,
    @SerializedName("nota_2") val nota2: Int = 0,
    @SerializedName("nota_3") val nota3: Int = 0,
    @SerializedName("nota_4") val nota4: Int = 0,
    @SerializedName("nota_5") val nota5: Int = 0
)

/**
 * Indicadores consolidados retornados por GET /empresas/{id_empresa}/metricas.
 */
data class MetricasEmpresaResponse(
    @SerializedName("id_empresa") val idEmpresa: Int,
    @SerializedName("nome_fantasia") val nomeFantasia: String,
    @SerializedName("total_avaliacoes") val totalAvaliacoes: Int,
    @SerializedName("nota_media") val notaMedia: Double,
    @SerializedName("total_promotores") val totalPromotores: Int,
    @SerializedName("total_detratores") val totalDetratores: Int,
    @SerializedName("percentual_promotores") val percentualPromotores: Double,
    @SerializedName("percentual_detratores") val percentualDetratores: Double,
    @SerializedName("nps") val nps: Double,
    @SerializedName("pendentes_tratativa") val pendentesTratativa: Int,
    @SerializedName("resolvidas_tratativa") val resolvidasTratativa: Int,
    @SerializedName("distribuicao_notas") val distribuicaoNotas: DistribuicaoNotas
)

/**
 * Item retornado por GET /avaliacoes/negativas para o Painel do Gestor.
 */
data class AvaliacaoNegativaItem(
    @SerializedName("id_avaliacao") val idAvaliacao: Int,
    @SerializedName("id_empresa") val idEmpresa: Int,
    @SerializedName("nota") val nota: Int,
    @SerializedName("nome_cliente") val nomeCliente: String? = null,
    @SerializedName("telefone_cliente") val telefoneCliente: String? = null,
    @SerializedName("comentario_interno") val comentarioInterno: String? = null,
    @SerializedName("status_tratativa") val statusTratativa: String,
    @SerializedName("data_avaliacao") val dataAvaliacao: String,
    @SerializedName("resolvido_em") val resolvidoEm: String? = null,
    @SerializedName("profissional_nome") val profissionalNome: String? = null,
    @SerializedName("campanha_titulo") val campanhaTitulo: String? = null,
    @SerializedName("campanha_canal") val campanhaCanal: String? = null
)

/**
 * Confirmação retornada por PATCH /avaliacoes/{id_avaliacao}/resolver.
 */
data class AvaliacaoResolverResponse(
    @SerializedName("id_avaliacao") val idAvaliacao: Int,
    @SerializedName("status_tratativa") val statusTratativa: String,
    @SerializedName("resolvido_em") val resolvidoEm: String
)

/**
 * Estrutura padrão de erro JSON devolvida pelo FastAPI (`{"detail": "..."}`).
 */
data class ApiErrorResponse(
    @SerializedName("detail") val detail: String? = null
)
