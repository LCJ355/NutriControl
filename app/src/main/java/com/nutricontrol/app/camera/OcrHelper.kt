package com.nutricontrol.app.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.max

/** Recuadro visible del escaner, expresado en fracciones de la vista previa. */
data class MarcoCaptura(
    val izquierda: Float,
    val arriba: Float,
    val derecha: Float,
    val abajo: Float,
    /** Relacion de aspecto (ancho / alto) de la vista previa en pantalla. */
    val aspectoVista: Float
)

/** Zona a recortar de la foto, en fracciones de la imagen ya orientada. */
data class RecorteRelativo(
    val izquierda: Float,
    val arriba: Float,
    val derecha: Float,
    val abajo: Float
)

/**
 * La vista previa usa `FILL_CENTER`: la foto se escala para cubrir la pantalla y
 * se recorta por los lados que sobran. Para recortar exactamente lo que el
 * usuario ve dentro del marco hay que deshacer ese recorte.
 */
internal fun calcularRecorteEnImagen(
    marco: MarcoCaptura,
    aspectoImagen: Float
): RecorteRelativo {
    val visibleAncho: Float
    val visibleAlto: Float
    when {
        marco.aspectoVista < aspectoImagen -> {
            // La imagen es mas ancha: se recorta por los lados.
            visibleAncho = marco.aspectoVista / aspectoImagen
            visibleAlto = 1f
        }
        else -> {
            // La imagen es mas alta: se recorta arriba y abajo.
            visibleAncho = 1f
            visibleAlto = aspectoImagen / marco.aspectoVista
        }
    }

    fun mapear(valor: Float, visible: Float): Float =
        (0.5f + (valor - 0.5f) * visible).coerceIn(0f, 1f)

    return RecorteRelativo(
        izquierda = mapear(marco.izquierda, visibleAncho),
        arriba = mapear(marco.arriba, visibleAlto),
        derecha = mapear(marco.derecha, visibleAncho),
        abajo = mapear(marco.abajo, visibleAlto)
    )
}

object OcrHelper {

    /** Lado mayor al que se reduce la foto antes de pasarla a ML Kit. */
    private const val LADO_MAXIMO = 2200

    fun runOcr(
        context: Context,
        uri: Uri,
        marco: MarcoCaptura? = null,
        onResult: (String) -> Unit
    ) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        val bitmap = try {
            leerBitmapOrientado(uri, marco)
        } catch (_: Exception) {
            null
        }

        if (bitmap == null) {
            recognizer.close()
            onResult("")
            return
        }

        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { result ->
                recognizer.close()
                bitmap.recycle()
                onResult(result.text)
            }
            .addOnFailureListener {
                recognizer.close()
                bitmap.recycle()
                onResult("")
            }
    }

    /**
     * Decodifica la foto reducida, la gira segun el EXIF y recorta la franja del
     * recuadro. Si no hay marco o algo falla, devuelve la foto completa.
     */
    private fun leerBitmapOrientado(uri: Uri, marco: MarcoCaptura?): Bitmap? {
        val ruta = uri.path ?: return null
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(ruta, limites)
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return null

        var muestra = 1
        while (max(limites.outWidth, limites.outHeight) / muestra > LADO_MAXIMO) {
            muestra *= 2
        }

        val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
        val original = BitmapFactory.decodeFile(ruta, opciones) ?: return null
        val orientada = aplicarOrientacion(original, orientacionExif(ruta))

        if (marco == null) return orientada
        if (orientada.width <= 0 || orientada.height <= 0) return orientada

        val recorte = calcularRecorteEnImagen(
            marco = marco,
            aspectoImagen = orientada.width.toFloat() / orientada.height.toFloat()
        )
        return recortar(orientada, recorte)
    }

    private fun orientacionExif(ruta: String): Int = runCatching {
        @Suppress("DEPRECATION")
        val exif = ExifInterface(ruta)
        exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun aplicarOrientacion(bitmap: Bitmap, orientacion: Int): Bitmap {
        val matriz = Matrix()
        when (orientacion) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matriz.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matriz.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matriz.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matriz.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matriz.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matriz.postRotate(90f)
                matriz.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matriz.postRotate(270f)
                matriz.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            val girada = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
            if (girada !== bitmap) bitmap.recycle()
            girada
        }.getOrDefault(bitmap)
    }

    private fun recortar(bitmap: Bitmap, recorte: RecorteRelativo): Bitmap {
        val x = (recorte.izquierda * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val y = (recorte.arriba * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val ancho = ((recorte.derecha - recorte.izquierda) * bitmap.width)
            .toInt()
            .coerceIn(1, bitmap.width - x)
        val alto = ((recorte.abajo - recorte.arriba) * bitmap.height)
            .toInt()
            .coerceIn(1, bitmap.height - y)

        // Si el recorte ocupa casi toda la foto, no merece la pena duplicar memoria.
        if (x == 0 && y == 0 && ancho == bitmap.width && alto == bitmap.height) {
            return bitmap
        }

        val recortada = Bitmap.createBitmap(bitmap, x, y, ancho, alto)
        bitmap.recycle()
        return recortada
    }
}
