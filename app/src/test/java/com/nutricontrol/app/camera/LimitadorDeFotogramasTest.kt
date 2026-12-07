package com.nutricontrol.app.camera

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Pruebas del limitador de fotogramas del escáner de códigos de barras.
 *
 * El limitador es la pieza que evita que la cámara obligue a la CPU a trabajar de
 * forma continua: sin él se analizan unas 30 imágenes por segundo cuando un código
 * de barras se lee igual de bien con una fracción de ese ritmo.
 */
class LimitadorDeFotogramasTest {

    @Test
    fun `el primer fotograma siempre se analiza`() {
        val limitador = LimitadorDeFotogramas(intervaloMs = 250)

        assertThat(limitador.debeAnalizar(1_000)).isTrue()
    }

    @Test
    fun `descarta los fotogramas que llegan antes del intervalo`() {
        val limitador = LimitadorDeFotogramas(intervaloMs = 250)

        assertThat(limitador.debeAnalizar(1_000)).isTrue()
        assertThat(limitador.debeAnalizar(1_033)).isFalse()
        assertThat(limitador.debeAnalizar(1_100)).isFalse()
        assertThat(limitador.debeAnalizar(1_249)).isFalse()
    }

    @Test
    fun `analiza de nuevo al alcanzar el intervalo`() {
        val limitador = LimitadorDeFotogramas(intervaloMs = 250)

        assertThat(limitador.debeAnalizar(1_000)).isTrue()
        assertThat(limitador.debeAnalizar(1_250)).isTrue()
        assertThat(limitador.debeAnalizar(1_500)).isTrue()
    }

    @Test
    fun `a treinta fotogramas por segundo solo analiza cuatro`() {
        val limitador = LimitadorDeFotogramas(intervaloMs = 250)

        // Un segundo de camara a 30 fps: un fotograma cada 33 ms.
        val analizados = (0 until 30).count { i -> limitador.debeAnalizar(i * 33L) }

        // 0, 264, 528, 792, 1056... dentro del primer segundo entran 4.
        assertThat(analizados).isEqualTo(4)
    }

    @Test
    fun `el descarte no acumula credito para analizar en rafaga`() {
        val limitador = LimitadorDeFotogramas(intervaloMs = 250)

        assertThat(limitador.debeAnalizar(1_000)).isTrue()
        // Muchos fotogramas descartados seguidos no deben provocar varios analisis
        // inmediatos: solo el que cumple el intervalo desde el ultimo analizado.
        (1..20).forEach { assertThat(limitador.debeAnalizar(1_000 + it * 10L)).isFalse() }
        assertThat(limitador.debeAnalizar(1_250)).isTrue()
    }

    @Test
    fun `un intervalo de cero analiza todos los fotogramas`() {
        val limitador = LimitadorDeFotogramas(intervaloMs = 0)

        assertThat(limitador.debeAnalizar(1_000)).isTrue()
        assertThat(limitador.debeAnalizar(1_000)).isTrue()
    }
}
