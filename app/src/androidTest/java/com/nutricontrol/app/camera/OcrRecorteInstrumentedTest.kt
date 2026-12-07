package com.nutricontrol.app.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class OcrRecorteInstrumentedTest {

    @Test
    fun solo_lee_el_texto_que_esta_dentro_del_marco() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        // Imagen de prueba: texto arriba, en el centro y abajo.
        val bitmap = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 140f
            isAntiAlias = true
        }
        canvas.drawText("ARRIBA", 120f, 220f, paint)
        canvas.drawText("CENTRO", 120f, 860f, paint)
        canvas.drawText("ABAJO", 120f, 1460f, paint)

        val archivo = File(context.cacheDir, "ocr_recorte_test.png")
        FileOutputStream(archivo).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()

        // Solo la banda central (40 % - 60 % del alto).
        val marco = MarcoCaptura(
            izquierda = 0f,
            arriba = 0.4f,
            derecha = 1f,
            abajo = 0.6f,
            aspectoVista = 1200f / 1600f
        )

        val latch = CountDownLatch(1)
        var texto = ""
        OcrHelper.runOcr(context, Uri.fromFile(archivo), marco) {
            texto = it
            latch.countDown()
        }

        assertThat(latch.await(30, TimeUnit.SECONDS)).isTrue()
        archivo.delete()

        val reconocido = texto.uppercase()
        assertThat(reconocido).contains("CENTRO")
        assertThat(reconocido).doesNotContain("ARRIBA")
        assertThat(reconocido).doesNotContain("ABAJO")
    }
}
