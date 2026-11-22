package com.example.appreputacao.util

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Utilitários locais para geração offline de QR Code (ZXing) e formatação de data.
 */
object QrCodeGenerator {

    private const val COR_MODULO = 0xFF111827.toInt()
    private const val COR_FUNDO = 0xFFFFFFFF.toInt()

    /**
     * Gera localmente um ImageBitmap contendo o QR Code da URL fornecida,
     * sem depender de requisições externas ou permissão de câmera.
     */
    fun gerarQrCodeBitmap(conteudo: String, tamanhoPx: Int = 600): ImageBitmap? {
        if (conteudo.isBlank() || tamanhoPx <= 0) return null

        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(
                conteudo,
                BarcodeFormat.QR_CODE,
                tamanhoPx,
                tamanhoPx,
                hints
            )
            val largura = matrix.width
            val altura = matrix.height
            val pixels = IntArray(largura * altura)

            for (y in 0 until altura) {
                val offset = y * largura
                for (x in 0 until largura) {
                    pixels[offset + x] = if (matrix[x, y]) COR_MODULO else COR_FUNDO
                }
            }

            val bitmap = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, largura, 0, 0, largura, altura)
            bitmap.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Converte data ISO-8601 da API (ex.: "2026-11-20T18:10:00") para formato brasileiro "20/11/2026 18:10".
 * Implementação pura compatível com minSdk = 24.
 */
fun formatarDataIsoBr(iso: String?): String {
    if (iso.isNullOrBlank()) return "--"

    val partes = iso.trim().split("T", " ")
    val dataPartes = partes.getOrNull(0)?.split("-") ?: return iso
    if (dataPartes.size < 3) return iso

    val ano = dataPartes[0]
    val mes = dataPartes[1]
    val dia = dataPartes[2].take(2)

    val horaBruta = partes.getOrNull(1)?.take(5)
    return if (!horaBruta.isNullOrBlank() && horaBruta.contains(":")) {
        "$dia/$mes/$ano $horaBruta"
    } else {
        "$dia/$mes/$ano"
    }
}
