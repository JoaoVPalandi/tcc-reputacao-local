package com.example.appreputacao

import com.example.appreputacao.data.remote.RetrofitClient
import com.example.appreputacao.util.QrCodeGenerator
import com.example.appreputacao.util.formatarDataIsoBr
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeAndDateUnitTest {

    @Test
    fun formatarDataIsoBr_converteDataValidaEVazios() {
        assertEquals("20/11/2026 18:10", formatarDataIsoBr("2026-11-20T18:10:00"))
        assertEquals("20/11/2026 09:05", formatarDataIsoBr("2026-11-20 09:05:12"))
        assertEquals("--", formatarDataIsoBr(null))
        assertEquals("--", formatarDataIsoBr(""))
        assertEquals("--", formatarDataIsoBr("   "))
    }

    @Test
    fun formatarDataIsoBr_trataApenasDataEFormatoInvalido() {
        assertEquals("20/11/2026", formatarDataIsoBr("2026-11-20"))
        assertEquals("formato-invalido", formatarDataIsoBr("formato-invalido"))
        assertEquals("2026/11", formatarDataIsoBr("2026/11"))
    }

    @Test
    fun gerarQrCode_validaEntradaVaziaEMatrizZxing() {
        assertNull(QrCodeGenerator.gerarQrCodeBitmap("", 640))
        assertNull(QrCodeGenerator.gerarQrCodeBitmap("https://www.google.com/maps", 0))

        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(
            "https://www.google.com/maps",
            BarcodeFormat.QR_CODE,
            640,
            640,
            hints
        )
        assertEquals(640, matrix.width)
        assertEquals(640, matrix.height)

        var temModuloEscuro = false
        var temModuloClaro = false
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    temModuloEscuro = true
                } else {
                    temModuloClaro = true
                }
                if (temModuloEscuro && temModuloClaro) break
            }
            if (temModuloEscuro && temModuloClaro) break
        }
        assertTrue("A matriz ZXing deve conter módulos escuros (true)", temModuloEscuro)
        assertTrue("A matriz ZXing deve conter módulos claros (false)", temModuloClaro)
    }

    @Test
    fun normalizarBaseUrl_garanteEsquemaEBarraFinal() {
        assertEquals(
            "http://10.0.2.2:8000/",
            RetrofitClient.normalizarBaseUrl("10.0.2.2:8000")
        )
        assertEquals(
            RetrofitClient.DEFAULT_BASE_URL,
            RetrofitClient.normalizarBaseUrl("")
        )
        assertEquals(
            RetrofitClient.DEFAULT_BASE_URL,
            RetrofitClient.normalizarBaseUrl("   ")
        )
        assertEquals(
            "https://api.sorrisopleno.com.br/",
            RetrofitClient.normalizarBaseUrl("https://api.sorrisopleno.com.br")
        )
        assertEquals(
            "https://api.sorrisopleno.com.br/",
            RetrofitClient.normalizarBaseUrl("https://api.sorrisopleno.com.br/")
        )
        assertEquals(
            "http://192.168.1.50:8000/",
            RetrofitClient.normalizarBaseUrl("  http://192.168.1.50:8000/  ")
        )
    }
}
