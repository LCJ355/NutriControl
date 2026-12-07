package com.nutricontrol.app.engine

import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.data.PurineAliasEntity
import com.nutricontrol.app.data.PurineFoodEntity
import com.nutricontrol.app.data.UserProfileEntity
import kotlinx.coroutines.runBlocking
import org.junit.Test

/**
 * La tabla nutricional leida por OCR debe alimentar las mismas reglas que la
 * ficha de Open Food Facts: mismas claves, mismas unidades.
 */
class OcrNutrientesTest {

    private val etiqueta = """
        INGREDIENTES: harina, azucar, aceite, sal yodada
        VALORES NUTRICIONALES POR 100 G
        Valor energetico 1500 kJ / 360 kcal
        Grasas 12 g
        de las cuales saturadas 4,5 g
        Hidratos de carbono 60 g
        de los cuales azucares 25 g
        Fibra 3 g
        Proteinas 8 g
        Sal 4,5 g
        Sodio 480 mg
        Nutri-Score D
    """.trimIndent()

    @Test
    fun `extrae la tabla nutricional con las claves de Open Food Facts`() {
        val nutrientes = NutritionEngine.extraerNutrientesDeOcr(etiqueta)

        assertThat(nutrientes["carbohydrates"]).isEqualTo(60.0)
        assertThat(nutrientes["sugars"]).isEqualTo(25.0)
        assertThat(nutrientes["fiber"]).isEqualTo(3.0)
        assertThat(nutrientes["proteins"]).isEqualTo(8.0)
        assertThat(nutrientes["fat"]).isEqualTo(12.0)
        assertThat(nutrientes["saturated-fat"]).isEqualTo(4.5)
        assertThat(nutrientes["salt"]).isEqualTo(4.5)
    }

    @Test
    fun `sodio se guarda en miligramos y la energia en kilocalorias`() {
        val nutrientes = NutritionEngine.extraerNutrientesDeOcr(etiqueta)

        assertThat(nutrientes["sodium"]).isEqualTo(480.0)
        assertThat(nutrientes["energy-kcal"]).isWithin(0.5).of(358.5)
    }

    @Test
    fun `la sal de la lista de ingredientes no arrastra un numero`() {
        val nutrientes = NutritionEngine.extraerNutrientesDeOcr(
            "INGREDIENTES: agua, sal, conservador E202\nSOPA DESHIDRATADA"
        )

        assertThat(nutrientes).doesNotContainKey("salt")
    }

    @Test
    fun `grasas no confunde el total con las saturadas`() {
        val nutrientes = NutritionEngine.extraerNutrientesDeOcr(
            "Grasas saturadas 9 g\nGrasas totales 31 g"
        )

        assertThat(nutrientes["saturated-fat"]).isEqualTo(9.0)
        assertThat(nutrientes["fat"]).isEqualTo(31.0)
    }

    @Test
    fun `lee la letra del Nutri-Score cuando esta junto al logo`() {
        assertThat(NutritionEngine.extraerNutriScoreDeOcr("Nutri-Score D")).isEqualTo("D")
        assertThat(NutritionEngine.extraerNutriScoreDeOcr("NUTRI SCORE E")).isEqualTo("E")
        assertThat(NutritionEngine.extraerNutriScoreDeOcr("Nutri-Score")).isNull()
    }

    @Test
    fun `no confunde una palabra con la letra del Nutri-Score`() {
        assertThat(NutritionEngine.extraerNutriScoreDeOcr("Nutri-Score de calidad")).isNull()
        assertThat(NutritionEngine.extraerNutriScoreDeOcr("Nutri-Score Apto para diabeticos")).isNull()
        assertThat(NutritionEngine.extraerNutriScoreDeOcr("sin datos")).isNull()
    }

    @Test
    fun `el OCR dispara las mismas reglas que el codigo de barras`() = runBlocking {
        val perfil = UserProfileEntity().copy(enabledNutrientLimits = listOf("salt"))

        val resultado = NutritionEngine.analyze(
            ocrText = etiqueta,
            productInfo = null,
            profile = perfil,
            purineFoods = emptyList(),
            purineAliases = emptyList<PurineAliasEntity>(),
            additiveCatalog = emptyList()
        )

        // Sal por encima del limite diario: aviso en restricciones...
        assertThat(resultado.restrictions.hasWarning).isTrue()
        assertThat(resultado.restrictions.issues.any { it.nutrientKey == "salt" }).isTrue()
        // ...y la recomendacion deja de ser "Recomendado" nombrando el motivo
        // concreto, no un texto generico (el nivel exacto lo decide la glucosa,
        // que con 60 g de hidratos ya escala por si sola).
        assertThat(resultado.recommendation.level).isNotEqualTo(RecommendationLevel.RECOMENDADO)
        assertThat(resultado.recommendation.reasons.any { it.contains("Sal") }).isTrue()
        // Nutri-Score D leido de la etiqueta.
        assertThat(resultado.restrictions.issues.any { it.type == IssueType.NUTRI_SCORE }).isTrue()
    }

    @Test
    fun `el OCR tambien alimenta la glucosa`() = runBlocking {
        val resultado = NutritionEngine.analyze(
            ocrText = etiqueta,
            productInfo = null,
            profile = null,
            purineFoods = emptyList<PurineFoodEntity>(),
            purineAliases = emptyList()
        )

        assertThat(resultado.glucose.carbs).isEqualTo(60.0)
        assertThat(resultado.glucose.sugars).isEqualTo(25.0)
        assertThat(resultado.glucose.fiber).isEqualTo(3.0)
    }
}
