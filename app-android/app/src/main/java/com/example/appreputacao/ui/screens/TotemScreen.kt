package com.example.appreputacao.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appreputacao.data.model.ProfissionalPublico
import com.example.appreputacao.ui.theme.BorderGray
import com.example.appreputacao.ui.theme.CanvasGray
import com.example.appreputacao.ui.theme.EmeraldAccent
import com.example.appreputacao.ui.theme.ErrorBg
import com.example.appreputacao.ui.theme.ErrorBorder
import com.example.appreputacao.ui.theme.ErrorText
import com.example.appreputacao.ui.theme.NavyHeader
import com.example.appreputacao.ui.theme.NavyHeaderAccent
import com.example.appreputacao.ui.theme.PrimaryBlue
import com.example.appreputacao.ui.theme.PrimaryBlueBorder
import com.example.appreputacao.ui.theme.PrimaryBlueSoft
import com.example.appreputacao.ui.theme.StarAmber
import com.example.appreputacao.ui.theme.StarAmberBorder
import com.example.appreputacao.ui.theme.StarAmberSoft
import com.example.appreputacao.ui.theme.SuccessBg
import com.example.appreputacao.ui.theme.SuccessBorder
import com.example.appreputacao.ui.theme.SuccessText
import com.example.appreputacao.ui.theme.SurfaceAlt
import com.example.appreputacao.ui.theme.SurfaceWhite
import com.example.appreputacao.ui.theme.TextMuted
import com.example.appreputacao.ui.theme.TextPrimary
import com.example.appreputacao.ui.theme.TextSecondary
import com.example.appreputacao.ui.theme.WarningBg
import com.example.appreputacao.ui.theme.WarningBorder
import com.example.appreputacao.ui.theme.WarningText
import com.example.appreputacao.ui.viewmodel.TotemEtapa
import com.example.appreputacao.util.QrCodeGenerator
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TotemScreen(
    nomeEmpresa: String,
    emailGestor: String,
    profissionais: List<ProfissionalPublico>,
    profissionalSelecionadoId: Int?,
    etapa: TotemEtapa,
    enviandoAvaliacao: Boolean,
    erroTotem: String?,
    dialogDesbloqueioAberto: Boolean,
    desbloqueandoGestor: Boolean,
    erroDesbloqueio: String?,
    onSelecionarProfissional: (Int?) -> Unit,
    onSelecionarNota: (Int) -> Unit,
    onEnviarOuvidoria: (nota: Int, comentario: String, nome: String, telefone: String) -> Unit,
    onResetarTotem: () -> Unit,
    onAbrirDesbloqueio: () -> Unit,
    onFecharDesbloqueio: () -> Unit,
    onDesbloquearGestor: (String) -> Unit,
    onSair: () -> Unit
) {
    Scaffold(
        containerColor = CanvasGray,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(NavyHeader, NavyHeaderAccent)))
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = nomeEmpresa.ifBlank { "Totem de Avaliação" },
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Avaliação rápida de atendimento",
                            color = Color(0xFFDBEAFE),
                            fontSize = 12.5.sp
                        )
                    }

                    // Ícone discreto de cadeado para proteger acesso aos relatos internos (LGPD)
                    IconButton(onClick = onAbrirDesbloqueio) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Área do Gestor",
                            tint = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, BorderGray)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (!erroTotem.isNullOrBlank()) {
                        Surface(
                            color = ErrorBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ErrorBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = erroTotem,
                                color = ErrorText,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = etapa,
                        contentKey = { it::class },
                        transitionSpec = {
                            (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 16 })
                                .togetherWith(fadeOut(tween(180)))
                        },
                        label = "totem_etapa"
                    ) { etapaAtual ->
                        when (etapaAtual) {
                            is TotemEtapa.SelecaoEstrelas -> {
                                ConteudoSelecaoEstrelas(
                                    profissionais = profissionais,
                                    profissionalSelecionadoId = profissionalSelecionadoId,
                                    enviando = enviandoAvaliacao,
                                    onSelecionarProfissional = onSelecionarProfissional,
                                    onSelecionarNota = onSelecionarNota
                                )
                            }

                            is TotemEtapa.OuvidoriaForm -> {
                                ConteudoOuvidoriaForm(
                                    notaInicial = etapaAtual.nota,
                                    enviando = enviandoAvaliacao,
                                    onVoltar = onResetarTotem,
                                    onEnviar = onEnviarOuvidoria
                                )
                            }

                            is TotemEtapa.QrCodePromotor -> {
                                ConteudoQrCodePromotor(
                                    linkGoogle = etapaAtual.linkGoogle,
                                    registradoNaApi = etapaAtual.registradoNaApi,
                                    onConcluir = onResetarTotem
                                )
                            }

                            is TotemEtapa.OuvidoriaConcluida -> {
                                ConteudoOuvidoriaConcluida(
                                    protocoloId = etapaAtual.protocoloId,
                                    mensagem = etapaAtual.mensagem,
                                    onConcluir = onResetarTotem
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (dialogDesbloqueioAberto) {
        DialogDesbloqueioGestor(
            emailGestor = emailGestor,
            carregando = desbloqueandoGestor,
            erro = erroDesbloqueio,
            onFechar = onFecharDesbloqueio,
            onConfirmar = onDesbloquearGestor,
            onSair = onSair
        )
    }
}

@Composable
private fun ConteudoSelecaoEstrelas(
    profissionais: List<ProfissionalPublico>,
    profissionalSelecionadoId: Int?,
    enviando: Boolean,
    onSelecionarProfissional: (Int?) -> Unit,
    onSelecionarNota: (Int) -> Unit
) {
    var menuAberto by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Como foi o seu atendimento hoje?",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Toque em uma nota de 1 a 5 estrelas para avaliar sua experiência.",
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        if (profissionais.isNotEmpty()) {
            val selecionado = profissionais.firstOrNull { it.idProfissional == profissionalSelecionadoId }
            val textoSelecao = selecionado?.let {
                if (it.cargoEspecialidade.isNullOrBlank()) it.nome else "${it.nome} (${it.cargoEspecialidade})"
            } ?: "Atendimento geral / Não informar"

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Atendido por (opcional):",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { if (!enviando) menuAberto = true },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, BorderGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = textoSelecao,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuAberto,
                        onDismissRequest = { menuAberto = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Atendimento geral / Não informar") },
                            onClick = {
                                onSelecionarProfissional(null)
                                menuAberto = false
                            }
                        )
                        profissionais.forEach { prof ->
                            val rotulo = if (prof.cargoEspecialidade.isNullOrBlank()) {
                                prof.nome
                            } else {
                                "${prof.nome} — ${prof.cargoEspecialidade}"
                            }
                            DropdownMenuItem(
                                text = { Text(rotulo) },
                                onClick = {
                                    onSelecionarProfissional(prof.idProfissional)
                                    menuAberto = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (nota in 1..5) {
                val destaquePromotor = nota >= 4
                val fundoBotao = if (destaquePromotor) StarAmberSoft else SurfaceAlt
                val bordaBotao = when {
                    nota == 5 -> EmeraldAccent.copy(alpha = 0.55f)
                    destaquePromotor -> StarAmber
                    else -> StarAmberBorder
                }
                val corEstrela = if (destaquePromotor) StarAmber else StarAmber.copy(alpha = 0.85f)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = fundoBotao,
                    shadowElevation = if (destaquePromotor) 3.dp else 1.dp,
                    border = BorderStroke(if (destaquePromotor) 1.5.dp else 1.dp, bordaBotao),
                    modifier = Modifier
                        .weight(1f)
                        .height(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !enviando) { onSelecionarNota(nota) }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        EstrelaVetorial(
                            cor = corEstrela,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = nota.toString(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        Surface(
            color = PrimaryBlueSoft,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, PrimaryBlueBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "1 — Muito insatisfeito", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                Text(text = "5 — Excelente", fontSize = 12.sp, color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
            }
        }

        if (enviando) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = PrimaryBlue,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Registrando avaliação...",
                    fontSize = 13.5.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ConteudoQrCodePromotor(
    linkGoogle: String,
    registradoNaApi: Boolean,
    onConcluir: () -> Unit
) {
    val context = LocalContext.current
    var segundosRestantes by remember { mutableIntStateOf(20) }
    var erroAberturaNavegador by remember { mutableStateOf<String?>(null) }

    // Reseta o totem automaticamente para o próximo cliente após 20 segundos
    LaunchedEffect(linkGoogle) {
        segundosRestantes = 20
        while (segundosRestantes > 0) {
            delay(1000L)
            segundosRestantes -= 1
        }
        onConcluir()
    }

    val qrBitmap = remember(linkGoogle) {
        QrCodeGenerator.gerarQrCodeBitmap(linkGoogle, 640)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = SuccessBg,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, SuccessBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = SuccessText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Muito obrigado pela sua avaliação!",
                    color = SuccessText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Text(
            text = "Aponte a câmera do seu celular para avaliar no Google Meu Negócio:",
            fontSize = 15.sp,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        if (!registradoNaApi) {
            Surface(
                color = WarningBg,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, WarningBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Conexão instável com o servidor. QR Code exibido via cache local do dispositivo.",
                    color = WarningText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Surface(
            color = Color.White,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, BorderGray)
        ) {
            if (qrBitmap != null) {
                Image(
                    bitmap = qrBitmap,
                    contentDescription = "QR Code para avaliação no Google Meu Negócio",
                    modifier = Modifier
                        .padding(12.dp)
                        .size(210.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .padding(16.dp)
                        .size(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Link do Google Review não configurado.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Text(
            text = linkGoogle,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Retornando ao início automaticamente em ${segundosRestantes}s",
            fontSize = 12.5.sp,
            color = TextSecondary
        )

        Button(
            onClick = onConcluir,
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Text("Concluir / Nova Avaliação", fontWeight = FontWeight.SemiBold)
        }

        if (linkGoogle.isNotBlank()) {
            OutlinedButton(
                onClick = {
                    val resultado = runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(linkGoogle))
                        context.startActivity(intent)
                    }
                    if (resultado.isFailure) {
                        erroAberturaNavegador = "Não foi possível abrir o navegador neste aparelho."
                    }
                },
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, BorderGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Testar link no navegador", color = TextPrimary)
            }
        }

        if (!erroAberturaNavegador.isNullOrBlank()) {
            Text(text = erroAberturaNavegador!!, fontSize = 12.sp, color = ErrorText)
        }
    }
}

@Composable
private fun ConteudoOuvidoriaForm(
    notaInicial: Int,
    enviando: Boolean,
    onVoltar: () -> Unit,
    onEnviar: (nota: Int, comentario: String, nome: String, telefone: String) -> Unit
) {
    var notaAtual by rememberSaveable(notaInicial) { mutableIntStateOf(notaInicial) }
    var comentario by rememberSaveable { mutableStateOf("") }
    var nomeCliente by rememberSaveable { mutableStateOf("") }
    var telefoneCliente by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = SurfaceAlt,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, BorderGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Canal Direto com a Gestão",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = "Lamentamos que sua experiência não tenha sido excelente. Seu relato será enviado apenas para nossa gestão resolver internamente.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Nota selecionada:",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..3).forEach { nota ->
                    FilterChip(
                        selected = notaAtual == nota,
                        onClick = { if (!enviando) notaAtual = nota },
                        label = { Text("$nota ★") },
                        shape = RoundedCornerShape(4.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyHeader,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        OutlinedTextField(
            value = comentario,
            onValueChange = { comentario = it },
            label = { Text("O que podemos melhorar?") },
            placeholder = { Text("Descreva brevemente o ocorrido...") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = nomeCliente,
            onValueChange = { nomeCliente = it },
            label = { Text("Seu nome (opcional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = telefoneCliente,
            onValueChange = { telefoneCliente = it },
            label = { Text("WhatsApp / Telefone (opcional)") },
            placeholder = { Text("(11) 99999-8888") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onVoltar,
                enabled = !enviando,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, BorderGray),
                modifier = Modifier
                    .weight(0.4f)
                    .height(48.dp)
            ) {
                Text("Voltar", color = TextPrimary)
            }

            Button(
                onClick = { onEnviar(notaAtual, comentario, nomeCliente, telefoneCliente) },
                enabled = !enviando,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                modifier = Modifier
                    .weight(0.6f)
                    .height(48.dp)
            ) {
                if (enviando) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text("Enviar para a Gestão", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ConteudoOuvidoriaConcluida(
    protocoloId: Int,
    mensagem: String,
    onConcluir: () -> Unit
) {
    var segundosRestantes by remember { mutableIntStateOf(5) }

    LaunchedEffect(protocoloId) {
        segundosRestantes = 5
        while (segundosRestantes > 0) {
            delay(1000L)
            segundosRestantes -= 1
        }
        onConcluir()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = Color(0xFFEFF6FF),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, Color(0xFFBFDBFE))
        ) {
            Text(
                text = "Manifestação registrada",
                color = PrimaryBlue,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Text(
            text = mensagem,
            fontSize = 15.sp,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Surface(
            color = SurfaceAlt,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, BorderGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Protocolo interno: #$protocoloId",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(12.dp)
            )
        }

        Text(
            text = "Reiniciando para o próximo atendimento em ${segundosRestantes}s",
            fontSize = 12.5.sp,
            color = TextMuted
        )

        Button(
            onClick = onConcluir,
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Text("Nova Avaliação", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DialogDesbloqueioGestor(
    emailGestor: String,
    carregando: Boolean,
    erro: String?,
    onFechar: () -> Unit,
    onConfirmar: (String) -> Unit,
    onSair: () -> Unit
) {
    var senha by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!carregando) onFechar() },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(6.dp),
        title = {
            Text(
                text = "Acesso Restrito do Gestor",
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Confirme a senha da conta ($emailGestor) para abrir o painel administrativo.",
                    fontSize = 13.5.sp,
                    color = TextSecondary
                )

                if (!erro.isNullOrBlank()) {
                    Surface(
                        color = ErrorBg,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, ErrorBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = erro,
                            color = ErrorText,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = senha,
                    onValueChange = { senha = it },
                    label = { Text("Senha do gestor") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                TextButton(
                    onClick = onSair,
                    enabled = !carregando
                ) {
                    Text(
                        text = "Trocar conta / Desvincular aparelho",
                        fontSize = 12.5.sp,
                        color = TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(senha) },
                enabled = !carregando,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Text(if (carregando) "Validando..." else "Acessar Painel")
            }
        },
        dismissButton = {
            TextButton(onClick = onFechar, enabled = !carregando) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun EstrelaVetorial(
    cor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val raioExterno = size.minDimension / 2f
        val raioInterno = raioExterno * 0.42f
        val path = Path()

        for (i in 0 until 10) {
            val anguloRad = Math.toRadians((-90 + i * 36).toDouble())
            val raio = if (i % 2 == 0) raioExterno else raioInterno
            val x = cx + (raio * cos(anguloRad)).toFloat()
            val y = cy + (raio * sin(anguloRad)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = cor)
    }
}
