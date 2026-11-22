package com.example.appreputacao.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appreputacao.ui.theme.BorderGray
import com.example.appreputacao.ui.theme.CanvasGray
import com.example.appreputacao.ui.theme.ErrorBg
import com.example.appreputacao.ui.theme.ErrorBorder
import com.example.appreputacao.ui.theme.ErrorText
import com.example.appreputacao.ui.theme.NavyHeader
import com.example.appreputacao.ui.theme.PrimaryBlue
import com.example.appreputacao.ui.theme.SurfaceAlt
import com.example.appreputacao.ui.theme.SurfaceWhite
import com.example.appreputacao.ui.theme.TextMuted
import com.example.appreputacao.ui.theme.TextPrimary
import com.example.appreputacao.ui.theme.TextSecondary
import com.example.appreputacao.ui.viewmodel.ModoInicial

@Composable
fun LoginScreen(
    apiBaseUrlInicial: String,
    carregando: Boolean,
    erro: String?,
    onEntrar: (email: String, senha: String, apiUrl: String, modoDestino: ModoInicial) -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var senha by rememberSaveable { mutableStateOf("") }
    var apiUrl by rememberSaveable { mutableStateOf(apiBaseUrlInicial) }
    var modoDestino by rememberSaveable { mutableStateOf(ModoInicial.TOTEM) }
    var exibirConfigServidor by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = CanvasGray,
        topBar = {
            Surface(color = NavyHeader, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "Reputação Local",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Totem de Balcão e Painel Mobile",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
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
                    .widthIn(max = 460.dp),
                shape = RoundedCornerShape(6.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderGray)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Vincular Dispositivo",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Autentique o gestor para associar o aparelho à empresa e iniciar o atendimento.",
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
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("E-mail corporativo") },
                        placeholder = { Text("admin@sorrisopleno.com.br") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = senha,
                        onValueChange = { senha = it },
                        label = { Text("Senha") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )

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
                                    onClick = { modoDestino = modo },
                                    label = { Text(modo.rotulo, fontSize = 12.5.sp) },
                                    shape = RoundedCornerShape(4.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyHeader,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onEntrar(email, senha, apiUrl, modoDestino) },
                        enabled = !carregando,
                        shape = RoundedCornerShape(4.dp),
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

                    Surface(
                        color = SurfaceAlt,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, BorderGray),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceAlt)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Credenciais de demonstração (seed):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                            Text(
                                text = "admin@sorrisopleno.com.br  /  admin123",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
