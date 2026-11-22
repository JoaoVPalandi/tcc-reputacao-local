package com.example.appreputacao.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.appreputacao.data.model.LoginResponse
import com.example.appreputacao.data.model.UsuarioResumo
import com.example.appreputacao.data.remote.RetrofitClient

/**
 * Gerencia a persistência local de sessão (JWT, vínculo da empresa, cache do link Google
 * para o Modo Totem e URL configurada da API) usando SharedPreferences.
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun salvarSessao(loginResponse: LoginResponse) {
        val usuario = loginResponse.usuario
        prefs.edit()
            .putString(KEY_TOKEN, loginResponse.accessToken)
            .putInt(KEY_ID_USUARIO, usuario.idUsuario)
            .putInt(KEY_ID_EMPRESA, usuario.idEmpresa)
            .putString(KEY_NOME_USUARIO, usuario.nome)
            .putString(KEY_EMAIL_USUARIO, usuario.email)
            .putString(KEY_PERFIL_USUARIO, usuario.perfil)
            .putString(KEY_NOME_EMPRESA, usuario.nomeFantasiaEmpresa)
            .apply()
    }

    fun temSessaoAtiva(): Boolean {
        val token = prefs.getString(KEY_TOKEN, null)
        val idEmpresa = prefs.getInt(KEY_ID_EMPRESA, 0)
        return !token.isNullOrBlank() && idEmpresa > 0
    }

    fun obterTokenPuro(): String? = prefs.getString(KEY_TOKEN, null)

    fun obterBearerToken(): String? {
        val token = obterTokenPuro() ?: return null
        return "Bearer $token"
    }

    fun obterUsuario(): UsuarioResumo? {
        val idUsuario = prefs.getInt(KEY_ID_USUARIO, 0)
        val idEmpresa = prefs.getInt(KEY_ID_EMPRESA, 0)
        val nome = prefs.getString(KEY_NOME_USUARIO, null)
        val email = prefs.getString(KEY_EMAIL_USUARIO, null)
        val perfil = prefs.getString(KEY_PERFIL_USUARIO, null)
        val nomeEmpresa = prefs.getString(KEY_NOME_EMPRESA, null)

        if (idUsuario <= 0 || idEmpresa <= 0 || nome == null || email == null || perfil == null || nomeEmpresa == null) {
            return null
        }

        return UsuarioResumo(
            idUsuario = idUsuario,
            idEmpresa = idEmpresa,
            nome = nome,
            email = email,
            perfil = perfil,
            nomeFantasiaEmpresa = nomeEmpresa
        )
    }

    fun salvarLinkGoogleCache(linkGoogle: String) {
        if (linkGoogle.isNotBlank()) {
            prefs.edit().putString(KEY_LINK_GOOGLE_CACHE, linkGoogle.trim()).apply()
        }
    }

    fun obterLinkGoogleCache(): String = prefs.getString(KEY_LINK_GOOGLE_CACHE, "").orEmpty()

    fun salvarApiBaseUrl(url: String) {
        val normalizada = RetrofitClient.normalizarBaseUrl(url)
        prefs.edit().putString(KEY_API_BASE_URL, normalizada).apply()
    }

    fun obterApiBaseUrl(): String {
        val salva = prefs.getString(KEY_API_BASE_URL, null)
        return if (salva.isNullOrBlank()) {
            RetrofitClient.DEFAULT_BASE_URL
        } else {
            RetrofitClient.normalizarBaseUrl(salva)
        }
    }

    /**
     * Encerra a sessão atual preservando apenas a URL da API configurada no aparelho.
     */
    fun limparSessao() {
        val urlPreservada = obterApiBaseUrl()
        prefs.edit()
            .clear()
            .putString(KEY_API_BASE_URL, urlPreservada)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "reputacao_local_prefs"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_ID_USUARIO = "id_usuario"
        private const val KEY_ID_EMPRESA = "id_empresa"
        private const val KEY_NOME_USUARIO = "nome_usuario"
        private const val KEY_EMAIL_USUARIO = "email_usuario"
        private const val KEY_PERFIL_USUARIO = "perfil_usuario"
        private const val KEY_NOME_EMPRESA = "nome_fantasia_empresa"
        private const val KEY_LINK_GOOGLE_CACHE = "link_google_cache"
        private const val KEY_API_BASE_URL = "api_base_url"
    }
}
