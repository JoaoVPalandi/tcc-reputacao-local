package com.example.appreputacao.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appreputacao.data.local.SessionManager
import com.example.appreputacao.data.model.ApiErrorResponse
import com.example.appreputacao.data.model.AvaliacaoCreateRequest
import com.example.appreputacao.data.model.AvaliacaoNegativaItem
import com.example.appreputacao.data.model.LoginRequest
import com.example.appreputacao.data.model.LoginResponse
import com.example.appreputacao.data.model.MetricasEmpresaResponse
import com.example.appreputacao.data.model.ProfissionalPublico
import com.example.appreputacao.data.model.RegistroContaRequest
import com.example.appreputacao.data.model.UsuarioResumo
import com.example.appreputacao.data.remote.ReputacaoApiService
import com.example.appreputacao.data.remote.RetrofitClient
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.Response
import java.io.IOException

enum class TelaAtual {
    LOGIN,
    TOTEM,
    GESTOR
}

enum class ModoInicial(val rotulo: String) {
    TOTEM("Modo Totem (Balcão)"),
    GESTOR("Painel do Gestor")
}

enum class FiltroNegativas(val apiValue: String, val rotulo: String) {
    PENDENTE("PENDENTE", "Pendentes"),
    RESOLVIDO("RESOLVIDO", "Resolvidos"),
    TODOS("TODOS", "Todos")
}

sealed interface TotemEtapa {
    data object SelecaoEstrelas : TotemEtapa
    data class OuvidoriaForm(val nota: Int) : TotemEtapa
    data class QrCodePromotor(
        val nota: Int,
        val linkGoogle: String,
        val registradoNaApi: Boolean
    ) : TotemEtapa

    data class OuvidoriaConcluida(
        val protocoloId: Int,
        val mensagem: String
    ) : TotemEtapa
}

data class AppUiState(
    val telaAtual: TelaAtual = TelaAtual.LOGIN,
    val usuario: UsuarioResumo? = null,
    val apiBaseUrl: String = RetrofitClient.DEFAULT_BASE_URL,
    // Login
    val carregandoLogin: Boolean = false,
    val erroLogin: String? = null,
    // Modo Totem
    val nomeEmpresa: String = "",
    val linkGoogleCache: String = "",
    val profissionais: List<ProfissionalPublico> = emptyList(),
    val profissionalSelecionadoId: Int? = null,
    val campanhaTotemId: Int? = null,
    val totemEtapa: TotemEtapa = TotemEtapa.SelecaoEstrelas,
    val enviandoAvaliacao: Boolean = false,
    val erroTotem: String? = null,
    val dialogDesbloqueioAberto: Boolean = false,
    val desbloqueandoGestor: Boolean = false,
    val erroDesbloqueio: String? = null,
    // Modo Gestor
    val metricas: MetricasEmpresaResponse? = null,
    val negativas: List<AvaliacaoNegativaItem> = emptyList(),
    val filtroAtual: FiltroNegativas = FiltroNegativas.PENDENTE,
    val buscaNegativas: String = "",
    val carregandoGestor: Boolean = false,
    val resolvendoId: Int? = null,
    val erroGestor: String? = null
)

/**
 * ViewModel central que coordena autenticação, Modo Totem e Painel do Gestor.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)
    private val gson = Gson()

    private val _uiState = MutableStateFlow(
        AppUiState(
            apiBaseUrl = sessionManager.obterApiBaseUrl(),
            usuario = sessionManager.obterUsuario(),
            nomeEmpresa = sessionManager.obterUsuario()?.nomeFantasiaEmpresa.orEmpty(),
            linkGoogleCache = sessionManager.obterLinkGoogleCache()
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        if (sessionManager.temSessaoAtiva()) {
            _uiState.update { it.copy(telaAtual = TelaAtual.TOTEM) }
            carregarDadosPublicosTotem()
        }
    }

    private fun api(): ReputacaoApiService =
        RetrofitClient.getService(_uiState.value.apiBaseUrl)

    private fun <T> extrairErroApi(response: Response<T>, fallback: String): String {
        val raw = response.errorBody()?.string()
        if (!raw.isNullOrBlank()) {
            try {
                val root = JsonParser.parseString(raw)
                if (root.isJsonObject) {
                    val detailElement = root.asJsonObject.get("detail")
                    if (detailElement != null) {
                        if (detailElement.isJsonPrimitive) {
                            val texto = detailElement.asString.trim()
                            if (texto.isNotEmpty()) return texto
                        } else if (detailElement.isJsonArray && detailElement.asJsonArray.size() > 0) {
                            val primeiro = detailElement.asJsonArray[0]
                            if (primeiro.isJsonObject && primeiro.asJsonObject.has("msg")) {
                                val msg = primeiro.asJsonObject.get("msg").asString.trim()
                                if (msg.isNotEmpty()) return msg
                            }
                        }
                    }
                }
                val parsed = gson.fromJson(raw, ApiErrorResponse::class.java)
                if (!parsed?.detail.isNullOrBlank()) {
                    return parsed.detail
                }
            } catch (_: Exception) {
                // Ignora erro de parse e usa fallback
            }
        }
        return "$fallback (HTTP ${response.code()})"
    }

    private fun mensagemErroConexao(): String {
        val url = _uiState.value.apiBaseUrl
        return "Não foi possível conectar à API em $url. Verifique se o FastAPI (Uvicorn) está em execução."
    }

    fun limparErroLogin() {
        if (_uiState.value.erroLogin != null) {
            _uiState.update { it.copy(erroLogin = null) }
        }
    }

    private fun concluirAutenticacao(
        loginBody: LoginResponse,
        modoDestino: ModoInicial,
        linkGoogleInicial: String? = null
    ) {
        sessionManager.salvarSessao(loginBody)
        if (!linkGoogleInicial.isNullOrBlank()) {
            sessionManager.salvarLinkGoogleCache(linkGoogleInicial)
        }

        val proximaTela = if (modoDestino == ModoInicial.TOTEM) {
            TelaAtual.TOTEM
        } else {
            TelaAtual.GESTOR
        }

        _uiState.update {
            it.copy(
                carregandoLogin = false,
                erroLogin = null,
                usuario = loginBody.usuario,
                nomeEmpresa = loginBody.usuario.nomeFantasiaEmpresa,
                linkGoogleCache = linkGoogleInicial?.takeIf { link -> link.isNotBlank() }
                    ?: it.linkGoogleCache,
                telaAtual = proximaTela,
                totemEtapa = TotemEtapa.SelecaoEstrelas
            )
        }

        carregarDadosPublicosTotem()
        if (proximaTela == TelaAtual.GESTOR) {
            carregarDadosGestor(_uiState.value.filtroAtual)
        }
    }

    fun fazerLogin(
        email: String,
        senha: String,
        apiUrl: String,
        modoDestino: ModoInicial
    ) {
        val emailLimpo = email.trim()
        if (emailLimpo.isEmpty() || senha.isEmpty()) {
            _uiState.update { it.copy(erroLogin = "Informe seu e-mail e senha.") }
            return
        }

        val urlNormalizada = RetrofitClient.normalizarBaseUrl(apiUrl)
        sessionManager.salvarApiBaseUrl(urlNormalizada)

        _uiState.update {
            it.copy(
                apiBaseUrl = urlNormalizada,
                carregandoLogin = true,
                erroLogin = null
            )
        }

        viewModelScope.launch {
            try {
                val response = api().login(LoginRequest(email = emailLimpo, senha = senha))
                if (!response.isSuccessful || response.body() == null) {
                    val mensagem = extrairErroApi(response, "Falha na autenticação")
                    _uiState.update {
                        it.copy(carregandoLogin = false, erroLogin = mensagem)
                    }
                    return@launch
                }

                concluirAutenticacao(response.body()!!, modoDestino)
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(carregandoLogin = false, erroLogin = mensagemErroConexao())
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        carregandoLogin = false,
                        erroLogin = e.message ?: "Erro inesperado ao autenticar."
                    )
                }
            }
        }
    }

    fun registrarConta(
        nomeFantasia: String,
        cnpj: String,
        linkGoogleReview: String,
        adminNome: String,
        adminEmail: String,
        adminSenha: String,
        apiUrl: String,
        modoDestino: ModoInicial,
        cep: String = "",
        logradouro: String = "",
        cidade: String = "",
        uf: String = ""
    ) {
        val nomeFantasiaLimpo = nomeFantasia.trim()
        val cnpjLimpo = cnpj.trim()
        val linkGoogleLimpo = linkGoogleReview.trim()
        val adminNomeLimpo = adminNome.trim()
        val adminEmailLimpo = adminEmail.trim()

        val erroValidacao = when {
            nomeFantasiaLimpo.isEmpty() -> "Informe o nome fantasia da empresa."
            cnpjLimpo.isEmpty() -> "Informe o CNPJ da empresa."
            linkGoogleLimpo.isEmpty() -> "Informe o link do Google Review."
            adminNomeLimpo.isEmpty() -> "Informe o nome do gestor responsável."
            adminEmailLimpo.isEmpty() -> "Informe o e-mail do gestor."
            adminSenha.length < 6 -> "A senha deve ter pelo menos 6 caracteres."
            else -> null
        }

        if (erroValidacao != null) {
            _uiState.update { it.copy(erroLogin = erroValidacao) }
            return
        }

        val urlNormalizada = RetrofitClient.normalizarBaseUrl(apiUrl)
        sessionManager.salvarApiBaseUrl(urlNormalizada)

        _uiState.update {
            it.copy(
                apiBaseUrl = urlNormalizada,
                carregandoLogin = true,
                erroLogin = null
            )
        }

        viewModelScope.launch {
            try {
                val request = RegistroContaRequest(
                    nomeFantasia = nomeFantasiaLimpo,
                    cnpj = cnpjLimpo,
                    linkGoogleReview = linkGoogleLimpo,
                    cep = cep.trim().takeIf { it.isNotEmpty() },
                    logradouro = logradouro.trim().takeIf { it.isNotEmpty() },
                    cidade = cidade.trim().takeIf { it.isNotEmpty() },
                    uf = uf.trim().takeIf { it.isNotEmpty() },
                    adminNome = adminNomeLimpo,
                    adminEmail = adminEmailLimpo,
                    adminSenha = adminSenha
                )
                val response = api().registrar(request)
                if (!response.isSuccessful || response.body() == null) {
                    val mensagem = extrairErroApi(response, "Não foi possível criar a conta")
                    _uiState.update {
                        it.copy(carregandoLogin = false, erroLogin = mensagem)
                    }
                    return@launch
                }

                concluirAutenticacao(
                    loginBody = response.body()!!,
                    modoDestino = modoDestino,
                    linkGoogleInicial = linkGoogleLimpo
                )
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(carregandoLogin = false, erroLogin = mensagemErroConexao())
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        carregandoLogin = false,
                        erroLogin = e.message ?: "Erro inesperado ao criar conta."
                    )
                }
            }
        }
    }

    fun carregarDadosPublicosTotem() {
        val idEmpresa = _uiState.value.usuario?.idEmpresa ?: return

        viewModelScope.launch {
            try {
                val response = api().obterEmpresaPublica(
                    idEmpresa = idEmpresa,
                    campanha = CODIGO_CAMPANHA_TOTEM
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    sessionManager.salvarLinkGoogleCache(body.linkGoogleReview)
                    _uiState.update {
                        it.copy(
                            nomeEmpresa = body.nomeFantasia,
                            linkGoogleCache = body.linkGoogleReview,
                            profissionais = body.profissionais,
                            campanhaTotemId = body.campanha?.idCampanha
                        )
                    }
                }
            } catch (_: Exception) {
                // Em falha momentânea de rede, mantém dados da sessão/cache sem bloquear o Totem
            }
        }
    }

    fun selecionarProfissional(idProfissional: Int?) {
        _uiState.update { it.copy(profissionalSelecionadoId = idProfissional) }
    }

    fun selecionarNotaTotem(nota: Int) {
        if (_uiState.value.enviandoAvaliacao) return
        _uiState.update { it.copy(erroTotem = null) }

        if (nota <= 3) {
            _uiState.update {
                it.copy(totemEtapa = TotemEtapa.OuvidoriaForm(nota = nota))
            }
            return
        }

        // Notas 4 e 5 (Promotores): registra a avaliação no MySQL e exibe QR Code do Google
        val estadoAtual = _uiState.value
        val idEmpresa = estadoAtual.usuario?.idEmpresa ?: return

        _uiState.update { it.copy(enviandoAvaliacao = true, erroTotem = null) }

        viewModelScope.launch {
            try {
                val request = AvaliacaoCreateRequest(
                    idEmpresa = idEmpresa,
                    nota = nota,
                    idProfissional = estadoAtual.profissionalSelecionadoId,
                    idCampanha = estadoAtual.campanhaTotemId,
                    codigoCampanha = if (estadoAtual.campanhaTotemId == null) CODIGO_CAMPANHA_TOTEM else null
                )
                val response = api().enviarAvaliacao(request)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val linkFinal = body.linkGoogleReview?.takeIf { it.isNotBlank() }
                        ?: estadoAtual.linkGoogleCache
                    if (linkFinal.isNotBlank()) {
                        sessionManager.salvarLinkGoogleCache(linkFinal)
                    }
                    _uiState.update {
                        it.copy(
                            enviandoAvaliacao = false,
                            totemEtapa = TotemEtapa.QrCodePromotor(
                                nota = nota,
                                linkGoogle = linkFinal,
                                registradoNaApi = true
                            )
                        )
                    }
                } else {
                    val msg = extrairErroApi(response, "Não foi possível registrar a avaliação")
                    _uiState.update {
                        it.copy(enviandoAvaliacao = false, erroTotem = msg)
                    }
                }
            } catch (_: IOException) {
                // Se houver link em cache, não trava o atendimento no balcão
                val linkFallback = estadoAtual.linkGoogleCache
                if (linkFallback.isNotBlank()) {
                    _uiState.update {
                        it.copy(
                            enviandoAvaliacao = false,
                            totemEtapa = TotemEtapa.QrCodePromotor(
                                nota = nota,
                                linkGoogle = linkFallback,
                                registradoNaApi = false
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(enviandoAvaliacao = false, erroTotem = mensagemErroConexao())
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        enviandoAvaliacao = false,
                        erroTotem = e.message ?: "Erro ao processar avaliação."
                    )
                }
            }
        }
    }

    fun enviarOuvidoria(
        nota: Int,
        comentario: String,
        nomeCliente: String,
        telefoneCliente: String
    ) {
        val comentarioLimpo = comentario.trim()
        if (comentarioLimpo.isEmpty()) {
            _uiState.update {
                it.copy(erroTotem = "Descreva brevemente o ocorrido para enviarmos à gestão.")
            }
            return
        }

        val estadoAtual = _uiState.value
        val idEmpresa = estadoAtual.usuario?.idEmpresa ?: return

        _uiState.update { it.copy(enviandoAvaliacao = true, erroTotem = null) }

        viewModelScope.launch {
            try {
                val request = AvaliacaoCreateRequest(
                    idEmpresa = idEmpresa,
                    nota = nota,
                    nomeCliente = nomeCliente.trim().takeIf { it.isNotEmpty() },
                    telefoneCliente = telefoneCliente.trim().takeIf { it.isNotEmpty() },
                    comentarioInterno = comentarioLimpo,
                    idProfissional = estadoAtual.profissionalSelecionadoId,
                    idCampanha = estadoAtual.campanhaTotemId,
                    codigoCampanha = if (estadoAtual.campanhaTotemId == null) CODIGO_CAMPANHA_TOTEM else null
                )
                val response = api().enviarAvaliacao(request)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    _uiState.update {
                        it.copy(
                            enviandoAvaliacao = false,
                            totemEtapa = TotemEtapa.OuvidoriaConcluida(
                                protocoloId = body.idAvaliacao,
                                mensagem = body.mensagem
                            )
                        )
                    }
                } else {
                    val msg = extrairErroApi(response, "Falha ao enviar relato interno")
                    _uiState.update {
                        it.copy(enviandoAvaliacao = false, erroTotem = msg)
                    }
                }
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(enviandoAvaliacao = false, erroTotem = mensagemErroConexao())
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        enviandoAvaliacao = false,
                        erroTotem = e.message ?: "Erro ao enviar relato."
                    )
                }
            }
        }
    }

    fun resetarTotem() {
        _uiState.update {
            it.copy(
                totemEtapa = TotemEtapa.SelecaoEstrelas,
                profissionalSelecionadoId = null,
                enviandoAvaliacao = false,
                erroTotem = null
            )
        }
    }

    fun limparErroTotem() {
        _uiState.update { it.copy(erroTotem = null) }
    }

    fun abrirDialogDesbloqueio() {
        _uiState.update {
            it.copy(dialogDesbloqueioAberto = true, erroDesbloqueio = null)
        }
    }

    fun fecharDialogDesbloqueio() {
        _uiState.update {
            it.copy(
                dialogDesbloqueioAberto = false,
                desbloqueandoGestor = false,
                erroDesbloqueio = null
            )
        }
    }

    /**
     * Valida a senha do usuário autenticado antes de sair do Totem público para o Painel do Gestor.
     */
    fun desbloquearModoGestor(senha: String) {
        val emailSessao = _uiState.value.usuario?.email
        if (emailSessao.isNullOrBlank()) {
            sair("Sessão inválida. Faça login novamente.")
            return
        }
        if (senha.isEmpty()) {
            _uiState.update { it.copy(erroDesbloqueio = "Informe a senha do gestor.") }
            return
        }

        _uiState.update { it.copy(desbloqueandoGestor = true, erroDesbloqueio = null) }

        viewModelScope.launch {
            try {
                val response = api().login(LoginRequest(email = emailSessao, senha = senha))
                if (!response.isSuccessful || response.body() == null) {
                    val msg = if (response.code() == 401) {
                        "Senha incorreta."
                    } else {
                        extrairErroApi(response, "Não foi possível validar acesso")
                    }
                    _uiState.update {
                        it.copy(desbloqueandoGestor = false, erroDesbloqueio = msg)
                    }
                    return@launch
                }

                val loginBody = response.body()!!
                sessionManager.salvarSessao(loginBody)

                _uiState.update {
                    it.copy(
                        usuario = loginBody.usuario,
                        nomeEmpresa = loginBody.usuario.nomeFantasiaEmpresa,
                        dialogDesbloqueioAberto = false,
                        desbloqueandoGestor = false,
                        erroDesbloqueio = null,
                        telaAtual = TelaAtual.GESTOR
                    )
                }
                carregarDadosGestor(_uiState.value.filtroAtual)
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(desbloqueandoGestor = false, erroDesbloqueio = mensagemErroConexao())
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        desbloqueandoGestor = false,
                        erroDesbloqueio = e.message ?: "Erro ao validar acesso."
                    )
                }
            }
        }
    }

    fun irParaModoTotem() {
        _uiState.update {
            it.copy(
                telaAtual = TelaAtual.TOTEM,
                totemEtapa = TotemEtapa.SelecaoEstrelas,
                profissionalSelecionadoId = null,
                erroTotem = null
            )
        }
        carregarDadosPublicosTotem()
    }

    fun carregarDadosGestor(filtro: FiltroNegativas = _uiState.value.filtroAtual) {
        val bearer = sessionManager.obterBearerToken()
        val idEmpresa = _uiState.value.usuario?.idEmpresa
        if (bearer.isNullOrBlank() || idEmpresa == null) {
            sair("Sessão expirada. Faça login novamente.")
            return
        }

        _uiState.update {
            it.copy(
                filtroAtual = filtro,
                carregandoGestor = true,
                erroGestor = null
            )
        }

        viewModelScope.launch {
            try {
                val servico = api()
                val metricasDeferred = async { servico.obterMetricas(idEmpresa, bearer) }
                val negativasDeferred = async { servico.listarNegativas(bearer, filtro.apiValue) }

                val respMetricas = metricasDeferred.await()
                val respNegativas = negativasDeferred.await()

                if (respMetricas.code() == 401 || respNegativas.code() == 401) {
                    sair("Sessão expirada. Faça login novamente.")
                    return@launch
                }

                if (!respMetricas.isSuccessful || respMetricas.body() == null) {
                    _uiState.update {
                        it.copy(
                            carregandoGestor = false,
                            erroGestor = extrairErroApi(respMetricas, "Erro ao carregar métricas")
                        )
                    }
                    return@launch
                }

                if (!respNegativas.isSuccessful || respNegativas.body() == null) {
                    _uiState.update {
                        it.copy(
                            carregandoGestor = false,
                            erroGestor = extrairErroApi(respNegativas, "Erro ao carregar avaliações")
                        )
                    }
                    return@launch
                }

                _uiState.update {
                    it.copy(
                        carregandoGestor = false,
                        erroGestor = null,
                        metricas = respMetricas.body(),
                        negativas = respNegativas.body().orEmpty()
                    )
                }
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(carregandoGestor = false, erroGestor = mensagemErroConexao())
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        carregandoGestor = false,
                        erroGestor = e.message ?: "Erro ao atualizar painel."
                    )
                }
            }
        }
    }

    fun alterarFiltroNegativas(filtro: FiltroNegativas) {
        if (filtro == _uiState.value.filtroAtual && _uiState.value.erroGestor == null) {
            return
        }
        carregarDadosGestor(filtro)
    }

    fun alterarBuscaNegativas(texto: String) {
        _uiState.update { it.copy(buscaNegativas = texto) }
    }

    fun marcarComoResolvido(idAvaliacao: Int) {
        val bearer = sessionManager.obterBearerToken()
        if (bearer.isNullOrBlank()) {
            sair("Sessão expirada. Faça login novamente.")
            return
        }

        _uiState.update { it.copy(resolvendoId = idAvaliacao, erroGestor = null) }

        viewModelScope.launch {
            try {
                val response = api().resolverAvaliacao(idAvaliacao, bearer)
                if (response.code() == 401) {
                    sair("Sessão expirada. Faça login novamente.")
                    return@launch
                }

                if (!response.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            resolvendoId = null,
                            erroGestor = extrairErroApi(response, "Falha ao resolver feedback")
                        )
                    }
                    return@launch
                }

                _uiState.update { it.copy(resolvendoId = null) }
                carregarDadosGestor(_uiState.value.filtroAtual)
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(resolvendoId = null, erroGestor = mensagemErroConexao())
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        resolvendoId = null,
                        erroGestor = e.message ?: "Erro ao marcar como resolvido."
                    )
                }
            }
        }
    }

    fun sair(mensagemLogin: String? = null) {
        sessionManager.limparSessao()
        _uiState.update {
            AppUiState(
                telaAtual = TelaAtual.LOGIN,
                apiBaseUrl = sessionManager.obterApiBaseUrl(),
                erroLogin = mensagemLogin
            )
        }
    }

    companion object {
        private const val CODIGO_CAMPANHA_TOTEM = "totem-recepcao"
    }
}
