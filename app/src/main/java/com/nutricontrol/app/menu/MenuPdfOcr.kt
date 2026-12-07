package com.nutricontrol.app.menu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Bitmap.Config
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.max

/**
 * Convierte un PDF de carta en texto.
 *
 * Muchos restaurantes publican la carta como PDF escaneado, sin texto
 * seleccionable. Se renderiza cada pagina a un bitmap y se pasa por el OCR de ML
 * Kit. Se limita el numero de paginas para no encadenar decenas de OCR.
 */
object MenuPdfOcr {

    private const val MAX_PAGINAS = 6
    private const val ANCHO_OBJETIVO = 1400

    suspend fun extraerTexto(
        context: Context,
        bytes: ByteArray,
        onProgress: (pagina: Int, total: Int) -> Unit = { _, _ -> }
    ): String = withContext(Dispatchers.IO) {
        val archivo = File(context.cacheDir, "carta_${System.currentTimeMillis()}.pdf")
        var descriptor: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        try {
            archivo.writeBytes(bytes)
            descriptor = ParcelFileDescriptor.open(
                archivo,
                ParcelFileDescriptor.MODE_READ_ONLY
            )
            renderer = PdfRenderer(descriptor)

            val total = minOf(renderer.pageCount, MAX_PAGINAS)
            val texto = StringBuilder()

            for (indice in 0 until total) {
                onProgress(indice + 1, total)
                val pagina = renderer.openPage(indice)
                try {
                    val escala = ANCHO_OBJETIVO.toFloat() / pagina.width.toFloat()
                    val ancho = ANCHO_OBJETIVO
                    val alto = max(1, (pagina.height * escala).toInt())
                    val bitmap = Bitmap.createBitmap(ancho, alto, Config.ARGB_8888)
                    Canvas(bitmap).drawColor(Color.WHITE)
                    pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    val reconocido = reconocer(recognizer, bitmap)
                    bitmap.recycle()

                    if (reconocido.isNotBlank()) {
                        texto.append(reconocido)
                        texto.append('\n')
                    }
                } finally {
                    pagina.close()
                }
            }

            texto.toString()
        } catch (error: Exception) {
            ""
        } finally {
            runCatching { recognizer.close() }
            runCatching { renderer?.close() }
            runCatching { descriptor?.close() }
            archivo.delete()
        }
    }

    private suspend fun reconocer(recognizer: TextRecognizer, bitmap: Bitmap): String =
        suspendCancellableCoroutine { continuacion ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { resultado ->
                    if (continuacion.isActive) continuacion.resume(resultado.text)
                }
                .addOnFailureListener {
                    if (continuacion.isActive) continuacion.resume("")
                }
        }
}
