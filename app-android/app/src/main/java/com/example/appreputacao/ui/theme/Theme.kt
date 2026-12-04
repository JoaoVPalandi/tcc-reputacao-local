package com.example.appreputacao.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueSoft,
    onPrimaryContainer = NavyHeader,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    tertiary = StarAmber,
    onTertiary = Color.White,
    background = CanvasGray,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceAlt,
    onSurfaceVariant = TextSecondary,
    outline = BorderGray,
    error = ErrorText,
    onError = Color.White
)

@Composable
fun AppReputacaoTheme(
    // dynamicColor desativado por padrão para preservar a identidade corporativa em qualquer aparelho
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
