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
        assertEquals("--", formatarDataIsoBr(null))
        assertEquals("--", formatarDataIsoBr(""))
    }

    @Test
    fun gerarQrCode_validaEntradaVaziaEMatrizZxing() {
        assertNull(QrCodeGenerator.gerarQrCodeBitmap("", 640))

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
        assertTrue(matrix[320, 320] || !matrix[0, 0])
    }

    @Test
    fun normalizarBaseUrl_garanteEsquemaEBarraFinal() {
        assertEquals(
            "http://10.0.2.2:8000/",
            RetrofitClient.normalizarBaseUrl("10.0.2.2:8000")
        )
    }
}
