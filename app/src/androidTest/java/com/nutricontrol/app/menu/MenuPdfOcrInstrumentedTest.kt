package com.nutricontrol.app.menu

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class MenuPdfOcrInstrumentedTest {

    @Test
    fun leeElTextoDeUnPdfGenerado() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val documento = PdfDocument()
        val info = PdfDocument.PageInfo.Builder(600, 800, 1).create()
        val pagina = documento.startPage(info)
        val pintura = Paint().apply {
            color = Color.BLACK
            textSize = 52f
            isAntiAlias = true
        }
        pagina.canvas.drawText("Paella de marisco", 40f, 200f, pintura)
        pagina.canvas.drawText("Tarta de queso", 40f, 320f, pintura)
        documento.finishPage(pagina)

        val archivo = File(context.cacheDir, "carta_ocr_test.pdf")
        FileOutputStream(archivo).use { documento.writeTo(it) }
        documento.close()

        val texto = withTimeout(60_000) {
            MenuPdfOcr.extraerTexto(context, archivo.readBytes())
        }
        archivo.delete()

        val reconocido = texto.uppercase()
        assertThat(reconocido).contains("PAELLA")
        assertThat(reconocido).contains("QUESO")
    }
}
