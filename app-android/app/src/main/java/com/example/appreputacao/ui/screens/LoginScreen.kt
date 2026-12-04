package com.example.appreputacao.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appreputacao.R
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
import com.example.appreputacao.ui.theme.SurfaceAlt
import com.example.appreputacao.ui.theme.SurfaceWhite
import com.example.appreputacao.ui.theme.TextMuted
import com.example.appreputacao.ui.theme.TextPrimary
import com.example.appreputacao.ui.theme.TextSecondary
import com.example.appreputacao.ui.viewmodel.ModoInicial

private enum class AbaAuth(val titulo: String) {
    ENTRAR("Entrar"),
    CRIAR_CONTA("Criar Conta")
}

@Composable
fun LoginScreen(
    apiBaseUrlInicial: String,
    carregando: Boolean,
    erro: String?,
    onLimparErro: () -> Unit,
    onEntrar: (email: String, senha: String, apiUrl: String, modoDestino: ModoInicial) -> Unit,
    onRegistrarConta: (
        nomeFantasia: String,
        cnpj: String,
        linkGoogleReview: String,
        adminNome: String,
        adminEmail: String,
        adminSenha: String,
        apiUrl: String,
        modoDestino: ModoInicial
    ) -> Unit
) {
    var abaSelecionada by rememberSaveable { mutableStateOf(AbaAuth.ENTRAR) }

    // Campos de login
    var email by rememberSaveable { mutableStateOf("") }
    var senha by rememberSaveable { mutableStateOf("") }

    // Campos de criação de conta
    var nomeFantasia by rememberSaveable { mutableStateOf("") }
    var cnpj by rememberSaveable { mutableStateOf("") }
    var linkGoogleReview by rememberSaveable { mutableStateOf("") }
    var adminNome by rememberSaveable { mutableStateOf("") }
    var adminEmail by rememberSaveable { mutableStateOf("") }
    var adminSenha by rememberSaveable { mutableStateOf("") }

    var apiUrl by rememberSaveable { mutableStateOf(apiBaseUrlInicial) }
    var modoDestino by rememberSaveable { mutableStateOf(ModoInicial.TOTEM) }
    var exibirConfigServidor by rememberSaveable { mutableStateOf(false) }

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
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_reputacao_local),
                            contentDescription = "Logo Reputação Local",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Reputação Local",
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Totem de Balcão, Ouvidoria e Painel Mobile",
                            color = Color(0xFFDBEAFE),
                            fontSize = 12.5.sp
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
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, BorderGray)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SeletorAbasAuth(
                        abaSelecionada = abaSelecionada,
                        habilitado = !carregando,
                        onSelecionar = { novaAba ->
                            if (novaAba != abaSelecionada) {
                                abaSelecionada = novaAba
                                onLimparErro()
                            }
                        }
                    )

                    if (!erro.isNullOrBlank()) {
                        Surface(
                            color = ErrorBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ErrorBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = erro,
                                color = ErrorText,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = abaSelecionada,
                        transitionSpec = {
                            fadeIn(tween(200)).togetherWith(fadeOut(tween(150)))
                        },
                        label = "auth_tabs"
                    ) { aba ->
                        if (aba == AbaAuth.ENTRAR) {
                            FormularioEntrar(
                                email = email,
                                senha = senha,
                                modoDestino = modoDestino,
                                carregando = carregando,
                                onEmailChange = { email = it },
                                onSenhaChange = { senha = it },
                                onModoChange = { modoDestino = it },
                                onPreencherDemo = {
                                    email = DEMO_EMAIL
                                    senha = DEMO_SENHA
                                    onLimparErro()
                                },
                                onSubmit = { onEntrar(email, senha, apiUrl, modoDestino) }
                            )
                        } else {
                            FormularioCriarConta(
                                nomeFantasia = nomeFantasia,
                                cnpj = cnpj,
                                linkGoogleReview = linkGoogleReview,
                                adminNome = adminNome,
                                adminEmail = adminEmail,
                                adminSenha = adminSenha,
                                modoDestino = modoDestino,
                                carregando = carregando,
                                onNomeFantasiaChange = { nomeFantasia = it },
                                onCnpjChange = { cnpj = it },
                                onLinkGoogleChange = { linkGoogleReview = it },
                                onAdminNomeChange = { adminNome = it },
                                onAdminEmailChange = { adminEmail = it },
                                onAdminSenhaChange = { adminSenha = it },
                                onModoChange = { modoDestino = it },
                                onSubmit = {
                                    onRegistrarConta(
                                        nomeFantasia,
                                        cnpj,
                                        linkGoogleReview,
                                        adminNome,
                                        adminEmail,
                                        adminSenha,
                                        apiUrl,
                                        modoDestino
                                    )
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = BorderGray)

                    // Seção recolhível para ajustar URL da API (útil para celular físico via Wi-Fi)
                    TextButton(
                        onClick = { exibirConfigServidor = !exibirConfigServidor },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Text(
                            text = "Configurar URL da API",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        Icon(
                            imageVector = if (exibirConfigServidor) {
                                Icons.Filled.KeyboardArrowUp
                            } else {
                                Icons.Filled.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }

                    if (exibirConfigServidor) {
                        OutlinedTextField(
                            value = apiUrl,
                            onValueChange = { apiUrl = it },
                            label = { Text("URL Base do FastAPI") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "No Emulador Android use http://10.0.2.2:8000/. Em celular físico na mesma rede Wi-Fi, informe o IP do computador.",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeletorAbasAuth(
    abaSelecionada: AbaAuth,
    habilitado: Boolean,
    onSelecionar: (AbaAuth) -> Unit
) {
    Surface(
        color = SurfaceAlt,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderGray),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AbaAuth.entries.forEach { aba ->
                val ativa = aba == abaSelecionada
                Surface(
                    color = if (ativa) PrimaryBlue else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = habilitado) { onSelecionar(aba) }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = aba.titulo,
                            color = if (ativa) Color.White else TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = if (ativa) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularioEntrar(
    email: String,
    senha: String,
    modoDestino: ModoInicial,
    carregando: Boolean,
    onEmailChange: (String) -> Unit,
    onSenhaChange: (String) -> Unit,
    onModoChange: (ModoInicial) -> Unit,
    onPreencherDemo: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Vincular Dispositivo",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Autentique o gestor para associar o aparelho à empresa e iniciar o atendimento.",
                fontSize = 13.5.sp,
                color = TextSecondary
            )
        }

        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text("E-mail corporativo") },
            placeholder = { Text(DEMO_EMAIL) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = senha,
            onValueChange = onSenhaChange,
            label = { Text("Senha") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        SeletorModoInicial(
            modoDestino = modoDestino,
            onSelecionar = onModoChange
        )

        Button(
            onClick = onSubmit,
            enabled = !carregando,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (carregando) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = "Entrar no Sistema",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }

        Surface(
            color = PrimaryBlueSoft,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, PrimaryBlueBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Conta demo (seed):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NavyHeaderAccent
                    )
                    Text(
                        text = "$DEMO_EMAIL / $DEMO_SENHA",
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.size(8.dp))

                OutlinedButton(
                    onClick = onPreencherDemo,
                    enabled = !carregando,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, PrimaryBlue)
                ) {
                    Text(
                        text = "Preencher",
                        color = PrimaryBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun FormularioCriarConta(
    nomeFantasia: String,
    cnpj: String,
    linkGoogleReview: String,
    adminNome: String,
    adminEmail: String,
    adminSenha: String,
    modoDestino: ModoInicial,
    carregando: Boolean,
    onNomeFantasiaChange: (String) -> Unit,
    onCnpjChange: (String) -> Unit,
    onLinkGoogleChange: (String) -> Unit,
    onAdminNomeChange: (String) -> Unit,
    onAdminEmailChange: (String) -> Unit,
    onAdminSenhaChange: (String) -> Unit,
    onModoChange: (ModoInicial) -> Unit,
    onSubmit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Cadastrar Nova Empresa",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Crie sua empresa e conta de gestor para ativar o totem e as campanhas.",
                fontSize = 13.5.sp,
                color = TextSecondary
            )
        }

        OutlinedTextField(
            value = nomeFantasia,
            onValueChange = onNomeFantasiaChange,
            label = { Text("Nome fantasia da empresa") },
            placeholder = { Text("Ex.: Clínica Sorriso Pleno") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = cnpj,
            onValueChange = onCnpjChange,
            label = { Text("CNPJ") },
            placeholder = { Text("12.345.678/0001-90") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = linkGoogleReview,
            onValueChange = onLinkGoogleChange,
            label = { Text("Link do Google Review") },
            placeholder = { Text("https://g.page/r/.../review") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = adminNome,
            onValueChange = onAdminNomeChange,
            label = { Text("Nome do gestor") },
            placeholder = { Text("Ex.: Dra. Mariana Silva") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = adminEmail,
            onValueChange = onAdminEmailChange,
            label = { Text("E-mail do gestor") },
            placeholder = { Text("gestor@empresa.com.br") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = adminSenha,
            onValueChange = onAdminSenhaChange,
            label = { Text("Senha (mín. 6 caracteres)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        SeletorModoInicial(
            modoDestino = modoDestino,
            onSelecionar = onModoChange
        )

        Button(
            onClick = onSubmit,
            enabled = !carregando,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (carregando) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = "Criar Conta e Acessar",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun SeletorModoInicial(
    modoDestino: ModoInicial,
    onSelecionar: (ModoInicial) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Iniciar diretamente em:",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModoInicial.entries.forEach { modo ->
                val selecionado = modo == modoDestino
                FilterChip(
                    selected = selecionado,
                    onClick = { onSelecionar(modo) },
                    label = { Text(modo.rotulo, fontSize = 12.5.sp) },
                    shape = RoundedCornerShape(8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyHeader,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private const val DEMO_EMAIL = "admin@sorrisopleno.com.br"
private const val DEMO_SENHA = "admin123"
