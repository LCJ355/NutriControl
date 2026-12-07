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
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import kotlin.concurrent.thread

/**
 * Prueba de extremo a extremo del descargador contra un servidor local: cubre
 * OkHttp, la deteccion de tipo, la extraccion de HTML y el OCR del PDF sin
 * depender de internet ni de una web externa.
 */
@RunWith(AndroidJUnit4::class)
class MenuFetcherInstrumentedTest {

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun descargaYExtraeUnaCartaHtmlLocal() = runBlocking {
        val html = """
            <html><body>
              <h1>Carta</h1>
              <p>Paella de marisco 18 €</p>
              <p>Tarta de queso 6 €</p>
            </body></html>
        """.trimIndent()
        val puerto = servir("text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))

        val resultado = withTimeout(30_000) {
            MenuFetcher.descargar(context, "http://127.0.0.1:$puerto/menu")
        }

        val exito = resultado as MenuFetchResult.Success
        assertThat(exito.source).isEqualTo(MenuSource.WEB)
        assertThat(exito.text).contains("Paella de marisco")
        assertThat(exito.text).contains("Tarta de queso")
    }

    @Test
    fun descargaYLeeUnPdfLocal() = runBlocking {
        val pdf = crearPdf()
        val puerto = servir("application/pdf", pdf)

        val resultado = withTimeout(120_000) {
            MenuFetcher.descargar(context, "http://127.0.0.1:$puerto/carta")
        }

        val exito = resultado as MenuFetchResult.Success
        assertThat(exito.source).isEqualTo(MenuSource.PDF)
        assertThat(exito.text.uppercase()).contains("PAELLA")
    }

    private fun crearPdf(): ByteArray {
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

        val salida = ByteArrayOutputStream()
        documento.writeTo(salida)
        documento.close()
        return salida.toByteArray()
    }

    /** Sirve una unica peticion HTTP y devuelve el puerto local. */
    private fun servir(contentType: String, cuerpo: ByteArray): Int {
        val servidor = ServerSocket(0)
        thread(isDaemon = true) {
            runCatching {
                servidor.accept().use { socket ->
                    val lector = socket.getInputStream().bufferedReader(Charsets.US_ASCII)
                    while (true) {
                        val linea = lector.readLine() ?: break
                        if (linea.isEmpty()) break
                    }
                    val cabecera = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: $contentType\r\n" +
                        "Content-Length: ${cuerpo.size}\r\n" +
                        "Connection: close\r\n\r\n"
                    val salida = socket.getOutputStream()
                    salida.write(cabecera.toByteArray(Charsets.US_ASCII))
                    salida.write(cuerpo)
                    salida.flush()
                }
            }
            runCatching { servidor.close() }
        }
        return servidor.localPort
    }
}
