package com.nutricontrol.app.camera

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OcrRecorteTest {

    private fun marco(
        izquierda: Float,
        arriba: Float,
        derecha: Float,
        abajo: Float,
        aspectoVista: Float
    ) = MarcoCaptura(izquierda, arriba, derecha, abajo, aspectoVista)

    @Test
    fun `un marco a pantalla completa recorta solo lo que no se ve`() {
        // Vista 0,45 e imagen 0,75: de la foto solo se ve el 60 % central del ancho.
        val recorte = calcularRecorteEnImagen(
            marco = marco(0f, 0f, 1f, 1f, aspectoVista = 0.45f),
            aspectoImagen = 0.75f
        )

        assertThat(recorte.izquierda).isWithin(0.001f).of(0.2f)
        assertThat(recorte.arriba).isWithin(0.001f).of(0f)
        assertThat(recorte.derecha).isWithin(0.001f).of(0.8f)
        assertThat(recorte.abajo).isWithin(0.001f).of(1f)
    }

    @Test
    fun `pantalla estrecha recorta los lados de una foto 4 por 3`() {
        // Vista 9:20 (0,45) e imagen 3:4 (0,75): la foto se recorta por los lados.
        val recorte = calcularRecorteEnImagen(
            marco = marco(0.1f, 0.3f, 0.9f, 0.7f, aspectoVista = 0.45f),
            aspectoImagen = 0.75f
        )

        assertThat(recorte.izquierda).isWithin(0.001f).of(0.26f)
        assertThat(recorte.derecha).isWithin(0.001f).of(0.74f)
        // En vertical la imagen ocupa toda la pantalla: el marco no se desplaza.
        assertThat(recorte.arriba).isWithin(0.001f).of(0.3f)
        assertThat(recorte.abajo).isWithin(0.001f).of(0.7f)
    }

    @Test
    fun `pantalla ancha recorta arriba y abajo de una foto mas alta`() {
        // Vista 0,5 e imagen 0,4: la foto es mas alta que la vista.
        val recorte = calcularRecorteEnImagen(
            marco = marco(0.2f, 0.25f, 0.8f, 0.75f, aspectoVista = 0.5f),
            aspectoImagen = 0.4f
        )

        // Fraccion visible en vertical = 0,4 / 0,5 = 0,8.
        assertThat(recorte.arriba).isWithin(0.001f).of(0.3f)
        assertThat(recorte.abajo).isWithin(0.001f).of(0.7f)
        assertThat(recorte.izquierda).isWithin(0.001f).of(0.2f)
        assertThat(recorte.derecha).isWithin(0.001f).of(0.8f)
    }

    @Test
    fun `el recorte siempre queda dentro de la imagen`() {
        val recorte = calcularRecorteEnImagen(
            marco = marco(0f, 0f, 1f, 1f, aspectoVista = 0.2f),
            aspectoImagen = 1.5f
        )

        assertThat(recorte.izquierda).isAtLeast(0f)
        assertThat(recorte.arriba).isAtLeast(0f)
        assertThat(recorte.derecha).isAtMost(1f)
        assertThat(recorte.abajo).isAtMost(1f)
        assertThat(recorte.izquierda).isLessThan(recorte.derecha)
        assertThat(recorte.arriba).isLessThan(recorte.abajo)
    }
}
