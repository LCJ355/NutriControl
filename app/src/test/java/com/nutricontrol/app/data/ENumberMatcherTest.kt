package com.nutricontrol.app.data

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Pruebas de la detección de códigos E en el texto de una etiqueta.
 *
 * Es el punto más delicado: no debe confundir un código con otro más largo ni
 * perderse los que llevan sufijo de letra (E150d, E472e), que son los que más
 * aparecen en productos reales.
 */
class ENumberMatcherTest {

    private fun additive(codigo: String) = SemaphoreAdditive(
        code = codigo,
        name = "Aditivo $codigo",
        type = "Colorante",
        typeLabel = "Colorantes",
        level = SemaphoreLevel.AVOID,
        criteria = emptyList(),
        reason = "",
        usage = ""
    )

    private val catalogo = listOf(
        additive("E102"),
        additive("E150"),
        additive("E150d"),
        additive("E330"),
        additive("E472e")
    )

    @Test
    fun `detecta un codigo E en la lista de ingredientes`() {
        val encontrados = ENumberMatcher.encontrar(
            "Agua, colorante (E102), acidulante (E330)",
            catalogo
        ).map { it.code }

        assertThat(encontrados).containsExactly("E102", "E330")
    }

    @Test
    fun `no confunde un codigo con otro mas largo`() {
        val encontrados = ENumberMatcher.encontrar("Colorante E1020", catalogo).map { it.code }

        assertThat(encontrados).isEmpty()
    }

    @Test
    fun `detecta codigos con sufijo de letra`() {
        val encontrados = ENumberMatcher.encontrar(
            "Colorante E150d y emulsionante E472e",
            catalogo
        ).map { it.code }

        assertThat(encontrados).containsExactly("E150", "E150d", "E472e")
    }

    @Test
    fun `un codigo con sufijo no casa en un texto que solo trae el codigo base`() {
        val encontrados = ENumberMatcher.encontrar("Colorante E150", catalogo).map { it.code }

        assertThat(encontrados).containsExactly("E150")
    }
    @Test
    fun `tolera espacios y guiones entre la E y el numero`() {
        assertThat(ENumberMatcher.encontrar("Colorante E 102", catalogo).map { it.code })
            .containsExactly("E102")
        assertThat(ENumberMatcher.encontrar("Colorante E-330", catalogo).map { it.code })
            .containsExactly("E330")
    }

    @Test
    fun `no detecta el codigo dentro de una palabra`() {
        val encontrados = ENumberMatcher.encontrar("ELE102A", catalogo).map { it.code }

        assertThat(encontrados).isEmpty()
    }

    @Test
    fun `un texto vacio o nulo no devuelve nada`() {
        assertThat(ENumberMatcher.encontrar("", catalogo)).isEmpty()
        assertThat(ENumberMatcher.encontrar(null, catalogo)).isEmpty()
        assertThat(ENumberMatcher.encontrar("   ", catalogo)).isEmpty()
    }

    @Test
    fun `un catalogo vacio no devuelve nada`() {
        assertThat(ENumberMatcher.encontrar("Colorante E102", emptyList())).isEmpty()
    }

    @Test
    fun `es sensible a mayusculas y minusculas del texto`() {
        val encontrados = ENumberMatcher.encontrar("colorante e102", catalogo).map { it.code }

        assertThat(encontrados).containsExactly("E102")
    }

    @Test
    fun `extrae los codigos normalizados del texto`() {
        val codigos = ENumberMatcher.extraerCodigos(
            "Agua, E-330, colorante E 102 y caramelo E150d"
        )

        assertThat(codigos).containsExactly("E330", "E102", "E150D")
    }

    @Test
    fun `un codigo congelado junto a la palabra anterior no se pega`() {
        // El caso que rompia la version anterior: quitar el separador de "E 102"
        // dejaba "COLORANTEE102" y el codigo se perdia.
        val codigos = ENumberMatcher.extraerCodigos("COLORANTE E 102")

        assertThat(codigos).containsExactly("E102")
        assertThat(ENumberMatcher.contiene("COLORANTE E 102", "E102")).isTrue()
    }

    @Test
    fun `no extrae numeros que no son codigos E`() {
        val codigos = ENumberMatcher.extraerCodigos("Contiene 102 kcal y 3 g de grasa")

        assertThat(codigos).isEmpty()
    }
}
