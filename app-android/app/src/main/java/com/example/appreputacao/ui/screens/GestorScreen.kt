package com.example.appreputacao.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appreputacao.data.model.AvaliacaoNegativaItem
import com.example.appreputacao.data.model.MetricasEmpresaResponse
import com.example.appreputacao.ui.theme.BorderGray
import com.example.appreputacao.ui.theme.CanvasGray
import com.example.appreputacao.ui.theme.EmeraldAccent
import com.example.appreputacao.ui.theme.ErrorBg
import com.example.appreputacao.ui.theme.ErrorBorder
import com.example.appreputacao.ui.theme.ErrorText
import com.example.appreputacao.ui.theme.NavyHeader
import com.example.appreputacao.ui.theme.NavyHeaderAccent
import com.example.appreputacao.ui.theme.PrimaryBlue
import com.example.appreputacao.ui.theme.StarAmber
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
import com.example.appreputacao.ui.viewmodel.FiltroNegativas
import com.example.appreputacao.util.formatarDataIsoBr
import java.util.Locale

@Composable
fun GestorScreen(
    nomeEmpresa: String,
    nomeGestor: String,
    metricas: MetricasEmpresaResponse?,
    negativas: List<AvaliacaoNegativaItem>,
    filtroAtual: FiltroNegativas,
    buscaTexto: String,
    carregando: Boolean,
    resolvendoId: Int?,
    erro: String?,
    onAtualizar: () -> Unit,
    onAlterarFiltro: (FiltroNegativas) -> Unit,
    onAlterarBusca: (String) -> Unit,
    onMarcarResolvido: (Int) -> Unit,
    onIrParaTotem: () -> Unit,
    onSair: () -> Unit
) {
    val negativasFiltradas = remember(negativas, buscaTexto) {
        val termo = buscaTexto.trim().lowercase()
        if (termo.isEmpty()) {
            negativas
        } else {
            negativas.filter { item ->
                listOfNotNull(
                    item.nomeCliente,
                    item.telefoneCliente,
                    item.comentarioInterno,
                    item.profissionalNome,
                    item.campanhaTitulo
                ).any { campo -> campo.lowercase().contains(termo) }
            }
        }
    }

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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = nomeEmpresa.ifBlank { "Painel do Gestor" },
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gestão: $nomeGestor",
                            color = Color(0xFFDBEAFE),
                            fontSize = 12.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onAtualizar, enabled = !carregando) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Atualizar dados",
                                tint = Color.White
                            )
                        }
                        TextButton(onClick = onIrParaTotem) {
                            Text("Totem", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onSair) {
                            Text("Sair", color = Color(0xFFDBEAFE))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!erro.isNullOrBlank()) {
                item {
                    Surface(
                        color = ErrorBg,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, ErrorBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = erro, color = ErrorText, fontSize = 13.sp)
                            OutlinedButton(
                                onClick = onAtualizar,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, ErrorBorder)
                            ) {
                                Text("Tentar novamente", color = ErrorText)
                            }
                        }
                    }
                }
            }

            if (carregando && metricas == null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryBlue)
                    }
                }
            } else if (metricas != null) {
                item {
                    SecaoMetricas(metricas = metricas)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Feedbacks Negativos (Notas 1 a 3)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if (negativas.isNotEmpty()) {
                            Text(
                                text = "${negativasFiltradas.size} item(ns)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMuted
                            )
                        }
                    }

                    OutlinedTextField(
                        value = buscaTexto,
                        onValueChange = onAlterarBusca,
                        placeholder = { Text("Buscar por nome, telefone ou comentário...", fontSize = 13.5.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Buscar",
                                tint = TextMuted
                            )
                        },
                        trailingIcon = {
                            if (buscaTexto.isNotEmpty()) {
                                IconButton(onClick = { onAlterarBusca("") }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Limpar busca",
                                        tint = TextMuted
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FiltroNegativas.entries.forEach { filtro ->
                            FilterChip(
                                selected = filtro == filtroAtual,
                                onClick = { onAlterarFiltro(filtro) },
                                label = { Text(filtro.rotulo, fontSize = 13.sp) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyHeader,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            if (!carregando && negativasFiltradas.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, BorderGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                buscaTexto.isNotBlank() ->
                                    "Nenhum feedback encontrado para \"$buscaTexto\"."
                                filtroAtual == FiltroNegativas.PENDENTE ->
                                    "Nenhum feedback negativo pendente de tratativa."
                                else ->
                                    "Nenhum registro encontrado para este filtro."
                            },
                            color = TextSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(
                    items = negativasFiltradas,
                    key = { it.idAvaliacao }
                ) { item ->
                    CardFeedbackNegativo(
                        item = item,
                        resolvendo = resolvendoId == item.idAvaliacao,
                        onMarcarResolvido = { onMarcarResolvido(item.idAvaliacao) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SecaoMetricas(metricas: MetricasEmpresaResponse) {
    val zona = classificarZonaNps(metricas.nps, metricas.totalAvaliacoes)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                titulo = "Índice NPS",
                valor = if (metricas.totalAvaliacoes > 0) {
                    formatarDecimalBr(metricas.nps, 1)
                } else {
                    "--"
                },
                rodape = "Prom. ${formatarDecimalBr(metricas.percentualPromotores, 1)}% • Detr. ${formatarDecimalBr(metricas.percentualDetratores, 1)}%",
                accentColor = PrimaryBlue,
                badgeTexto = zona.texto,
                badgeBg = zona.bg,
                badgeBorder = zona.border,
                badgeText = zona.textColor,
                modifier = Modifier.weight(1f)
            )

            KpiCard(
                titulo = "Nota Média",
                valor = "${formatarDecimalBr(metricas.notaMedia, 2)} / 5",
                rodape = "${metricas.totalAvaliacoes} avaliação(ões)",
                accentColor = StarAmber,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val temPendente = metricas.pendentesTratativa > 0
            KpiCard(
                titulo = "Pendentes",
                valor = metricas.pendentesTratativa.toString(),
                rodape = "Resolvidas: ${metricas.resolvidasTratativa}",
                accentColor = if (temPendente) ErrorText else EmeraldAccent,
                badgeTexto = if (temPendente) "Atenção" else "Em dia",
                badgeBg = if (temPendente) ErrorBg else SuccessBg,
                badgeBorder = if (temPendente) ErrorBorder else SuccessBorder,
                badgeText = if (temPendente) ErrorText else SuccessText,
                modifier = Modifier.weight(1f)
            )

            KpiCard(
                titulo = "Triagem Geral",
                valor = "${metricas.totalPromotores} / ${metricas.totalDetratores}",
                rodape = "Promotores / Detratores",
                accentColor = NavyHeaderAccent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiCard(
    titulo: String,
    valor: String,
    rodape: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    badgeTexto: String? = null,
    badgeBg: Color = SurfaceAlt,
    badgeBorder: Color = BorderGray,
    badgeText: Color = TextSecondary
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, BorderGray)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = titulo,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    if (!badgeTexto.isNullOrBlank()) {
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, badgeBorder)
                        ) {
                            Text(
                                text = badgeTexto,
                                color = badgeText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = valor,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )

                Text(
                    text = rodape,
                    fontSize = 11.5.sp,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun CardFeedbackNegativo(
    item: AvaliacaoNegativaItem,
    resolvendo: Boolean,
    onMarcarResolvido: () -> Unit
) {
    val pendente = item.statusTratativa == "PENDENTE"

    Card(
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderGray),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = WarningBg,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, WarningBorder)
                    ) {
                        Text(
                            text = "${item.nota} ★",
                            color = WarningText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = formatarDataIsoBr(item.dataAvaliacao),
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                Surface(
                    color = if (pendente) ErrorBg else SuccessBg,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, if (pendente) ErrorBorder else SuccessBorder)
                ) {
                    Text(
                        text = if (pendente) "Pendente" else "Resolvido",
                        color = if (pendente) ErrorText else SuccessText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = item.comentarioInterno?.takeIf { it.isNotBlank() }
                    ?: "Sem comentário escrito pelo cliente.",
                fontSize = 14.sp,
                color = TextPrimary
            )

            HorizontalDivider(color = Color(0xFFEEF2F6))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val cliente = item.nomeCliente?.takeIf { it.isNotBlank() } ?: "Cliente não identificado"
                val contato = item.telefoneCliente?.takeIf { it.isNotBlank() } ?: "Sem telefone"
                Text(
                    text = "$cliente • $contato",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary
                )

                val prof = item.profissionalNome ?: "Atendimento geral"
                val canal = item.campanhaTitulo ?: "Canal direto"
                Text(
                    text = "$prof • $canal",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }

            if (pendente) {
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onMarcarResolvido,
                    enabled = !resolvendo,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (resolvendo) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text("Marcar como Resolvido", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private data class ZonaNpsUi(
    val texto: String,
    val bg: Color,
    val border: Color,
    val textColor: Color
)

private fun classificarZonaNps(nps: Double, total: Int): ZonaNpsUi {
    return when {
        total == 0 -> ZonaNpsUi("Sem dados", SurfaceAlt, BorderGray, TextSecondary)
        nps >= 50.0 -> ZonaNpsUi("Qualidade", SuccessBg, SuccessBorder, SuccessText)
        nps >= 0.0 -> ZonaNpsUi("Atenção", WarningBg, WarningBorder, WarningText)
        else -> ZonaNpsUi("Crítico", ErrorBg, ErrorBorder, ErrorText)
    }
}

private fun formatarDecimalBr(valor: Double, casas: Int): String =
    String.format(Locale.forLanguageTag("pt-BR"), "%.${casas}f", valor)
