package com.example.appreputacao

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appreputacao.ui.screens.GestorScreen
import com.example.appreputacao.ui.screens.LoginScreen
import com.example.appreputacao.ui.screens.TotemScreen
import com.example.appreputacao.ui.theme.AppReputacaoTheme
import com.example.appreputacao.ui.viewmodel.AppViewModel
import com.example.appreputacao.ui.viewmodel.TelaAtual

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppReputacaoTheme {
                val viewModel: AppViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsState()

                when (uiState.telaAtual) {
                    TelaAtual.LOGIN -> {
                        LoginScreen(
                            apiBaseUrlInicial = uiState.apiBaseUrl,
                            carregando = uiState.carregandoLogin,
                            erro = uiState.erroLogin,
                            onLimparErro = { viewModel.limparErroLogin() },
                            onEntrar = { email, senha, apiUrl, modo ->
                                viewModel.fazerLogin(email, senha, apiUrl, modo)
                            },
                            onRegistrarConta = { nomeFantasia, cnpj, linkGoogle, adminNome, adminEmail, adminSenha, apiUrl, modo ->
                                viewModel.registrarConta(
                                    nomeFantasia = nomeFantasia,
                                    cnpj = cnpj,
                                    linkGoogleReview = linkGoogle,
                                    adminNome = adminNome,
                                    adminEmail = adminEmail,
                                    adminSenha = adminSenha,
                                    apiUrl = apiUrl,
                                    modoDestino = modo
                                )
                            }
                        )
                    }

                    TelaAtual.TOTEM -> {
                        TotemScreen(
                            nomeEmpresa = uiState.nomeEmpresa,
                            emailGestor = uiState.usuario?.email.orEmpty(),
                            profissionais = uiState.profissionais,
                            profissionalSelecionadoId = uiState.profissionalSelecionadoId,
                            etapa = uiState.totemEtapa,
                            enviandoAvaliacao = uiState.enviandoAvaliacao,
                            erroTotem = uiState.erroTotem,
                            dialogDesbloqueioAberto = uiState.dialogDesbloqueioAberto,
                            desbloqueandoGestor = uiState.desbloqueandoGestor,
                            erroDesbloqueio = uiState.erroDesbloqueio,
                            onSelecionarProfissional = { viewModel.selecionarProfissional(it) },
                            onSelecionarNota = { viewModel.selecionarNotaTotem(it) },
                            onEnviarOuvidoria = { nota, comentario, nome, telefone ->
                                viewModel.enviarOuvidoria(nota, comentario, nome, telefone)
                            },
                            onResetarTotem = { viewModel.resetarTotem() },
                            onAbrirDesbloqueio = { viewModel.abrirDialogDesbloqueio() },
                            onFecharDesbloqueio = { viewModel.fecharDialogDesbloqueio() },
                            onDesbloquearGestor = { senha -> viewModel.desbloquearModoGestor(senha) },
                            onSair = { viewModel.sair() }
                        )
                    }

                    TelaAtual.GESTOR -> {
                        GestorScreen(
                            nomeEmpresa = uiState.nomeEmpresa,
                            nomeGestor = uiState.usuario?.nome.orEmpty(),
                            metricas = uiState.metricas,
                            negativas = uiState.negativas,
                            filtroAtual = uiState.filtroAtual,
                            buscaTexto = uiState.buscaNegativas,
                            carregando = uiState.carregandoGestor,
                            resolvendoId = uiState.resolvendoId,
                            erro = uiState.erroGestor,
                            onAtualizar = { viewModel.carregarDadosGestor() },
                            onAlterarFiltro = { filtro -> viewModel.alterarFiltroNegativas(filtro) },
                            onAlterarBusca = { texto -> viewModel.alterarBuscaNegativas(texto) },
                            onMarcarResolvido = { id -> viewModel.marcarComoResolvido(id) },
                            onIrParaTotem = { viewModel.irParaModoTotem() },
                            onSair = { viewModel.sair() }
                        )
                    }
                }
            }
        }
    }
}
