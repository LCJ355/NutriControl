package com.nutricontrol.app.menu

import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.UserProfileEntity
import org.junit.Test

class MenuEngineTest {

    private val carta = """
        ENTRANTES
        Croquetas de jamón ......... 8,50 €
        Ensalada César 9 €
        PRINCIPALES
        Paella de marisco 18,00 €
        Solomillo con nata 22 €
        POSTRES
        Tarta de queso 6 €
    """.trimIndent()

    private fun analizar(perfil: UserProfileEntity?): MenuAnalysis = MenuEngine.analizar(
        texto = carta,
        url = "https://carta.example.com/menu",
        fuente = MenuSource.WEB,
        truncado = false,
        perfil = perfil
    )

    private fun alertas(analisis: MenuAnalysis, plato: String): List<String> =
        analisis.dishes.first { it.name == plato }.alerts.map { it.title }

    @Test
    fun `extrae los platos sin precios ni cabeceras`() {
        val analisis = analizar(null)

        assertThat(analisis.dishes.map { it.name }).containsExactly(
            "Croquetas de jamón",
            "Ensalada César",
            "Paella de marisco",
            "Solomillo con nata",
            "Tarta de queso"
        )
        assertThat(analisis.dishes.first { it.name == "Paella de marisco" }.section)
            .isEqualTo("PRINCIPALES")
        assertThat(analisis.domain).isEqualTo("carta.example.com")
    }

    @Test
    fun `detecta alergenos tipicos de una carta`() {
        val perfil = UserProfileEntity(
            selectedAllergenIds = listOf("gluten", "milk")
        )

        val analisis = analizar(perfil)

        assertThat(alertas(analisis, "Croquetas de jamón")).contains("Alérgeno: Gluten")
        assertThat(alertas(analisis, "Tarta de queso")).contains("Alérgeno: Leche")
        assertThat(alertas(analisis, "Paella de marisco")).doesNotContain("Alérgeno: Leche")
    }

    @Test
    fun `detecta alergenos aunque el nombre no use la palabra de la etiqueta`() {
        val perfil = UserProfileEntity(selectedAllergenIds = listOf("fish"))
        val analisis = MenuEngine.analizar(
            texto = "Salmón a la plancha 14 €",
            url = "https://carta.example.com",
            fuente = MenuSource.WEB,
            truncado = false,
            perfil = perfil
        )

        assertThat(alertas(analisis, "Salmón a la plancha")).contains("Alérgeno: Pescado")
    }

    @Test
    fun `avisa por acido urico en marisco`() {
        val perfil = UserProfileEntity(conditions = listOf(MedicalCondition.GOTA))

        val analisis = analizar(perfil)

        assertThat(alertas(analisis, "Paella de marisco")).contains("Aviso para ácido úrico")
    }

    @Test
    fun `avisa por colesterol si esta en condiciones personalizadas`() {
        val perfil = UserProfileEntity(customConditions = listOf("Colesterol alto"))

        val analisis = analizar(perfil)

        assertThat(alertas(analisis, "Solomillo con nata")).contains("Aviso para colesterol")
    }

    @Test
    fun `respeta los ingredientes prohibidos del perfil`() {
        val perfil = UserProfileEntity(bannedIngredients = listOf("nata"))

        val analisis = analizar(perfil)

        assertThat(alertas(analisis, "Solomillo con nata"))
            .contains("Ingrediente prohibido: nata")
    }

    @Test
    fun `sin perfil solo deja una nota informativa`() {
        val analisis = analizar(null)

        assertThat(analisis.dishes.flatMap { it.alerts }.none { it.title.startsWith("Alérgeno") }).isTrue()
        assertThat(analisis.notes.joinToString()).contains("No tienes alergias")
    }

    @Test
    fun `marca la fritura como aviso general`() {
        val analisis = analizar(null)

        assertThat(alertas(analisis, "Croquetas de jamón"))
            .contains("Elaboración frita o rebozada")
    }

    @Test
    fun `ignora numeros de telefono y lineas sin letras`() {
        val analisis = MenuEngine.analizar(
            texto = "Reservas: 912 345 678\n---\nPaella 15 €",
            url = "https://carta.example.com",
            fuente = MenuSource.WEB,
            truncado = false,
            perfil = null
        )

        assertThat(analisis.dishes.map { it.name }).containsExactly("Paella")
    }
}
