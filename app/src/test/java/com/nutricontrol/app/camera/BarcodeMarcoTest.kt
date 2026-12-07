package com.nutricontrol.app.camera

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BarcodeMarcoTest {

    private val marco = MarcoCaptura(
        izquierda = 0.2f,
        arriba = 0.4f,
        derecha = 0.8f,
        abajo = 0.6f,
        aspectoVista = 0.5f
    )

    @Test
    fun `un codigo centrado cuenta como dentro del recuadro`() {
        assertThat(
            centroDentroDelMarco(
                centroX = 500f,
                centroY = 500f,
                anchoImagen = 1000,
                altoImagen = 1000,
                rotacionGrados = 0,
                marco = marco
            )
        ).isTrue()
    }

    @Test
    fun `un codigo fuera por la izquierda se descarta`() {
        assertThat(
            centroDentroDelMarco(
                centroX = 100f,
                centroY = 500f,
                anchoImagen = 1000,
                altoImagen = 1000,
                rotacionGrados = 0,
                marco = marco
            )
        ).isFalse()
    }

    @Test
    fun `un codigo fuera por arriba se descarta`() {
        assertThat(
            centroDentroDelMarco(
                centroX = 500f,
                centroY = 150f,
                anchoImagen = 1000,
                altoImagen = 1000,
                rotacionGrados = 0,
                marco = marco
            )
        ).isFalse()
    }

    @Test
    fun `un codigo en el borde del recuadro se acepta`() {
        assertThat(
            centroDentroDelMarco(
                centroX = 200f,
                centroY = 400f,
                anchoImagen = 1000,
                altoImagen = 1000,
                rotacionGrados = 0,
                marco = marco
            )
        ).isTrue()
    }

    @Test
    fun `con tamano de imagen invalido no se acepta nada`() {
        assertThat(
            centroDentroDelMarco(
                centroX = 0f,
                centroY = 0f,
                anchoImagen = 0,
                altoImagen = 0,
                rotacionGrados = 0,
                marco = marco
            )
        ).isFalse()
    }

    @Test
    fun `con rotacion de 90 grados se usan las dimensiones giradas`() {
        // Imagen de sensor 1000x500 girada a vertical: el area util es 500x1000.
        // Un centro en (250, 500) cae justo en el centro de la imagen girada.
        assertThat(
            centroDentroDelMarco(
                centroX = 250f,
                centroY = 500f,
                anchoImagen = 1000,
                altoImagen = 500,
                rotacionGrados = 90,
                marco = marco
            )
        ).isTrue()

        // Sin girar las dimensiones ese mismo punto quedaria fuera por abajo.
        assertThat(
            centroDentroDelMarco(
                centroX = 250f,
                centroY = 500f,
                anchoImagen = 1000,
                altoImagen = 500,
                rotacionGrados = 0,
                marco = marco
            )
        ).isFalse()
    }
}
