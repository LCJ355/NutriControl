package com.nutricontrol.app.engine

import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.data.UserProfileEntity
import org.junit.Test

class RestrictionsEngineTest {

    @Test
    fun `analyze - detects allergens in product text`() {
        val profile = UserProfileEntity().copy(
            selectedAllergenIds = listOf("gluten", "milk")
        )

        val result = RestrictionsEngine.analyze(
            productText = "Pan integral con harina de trigo y leche",
            nutriments = emptyMap(),
            nutriscore = "a",
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.issues).isNotEmpty()
        assertThat(result.hasDanger).isTrue()
        assertThat(result.issues.any { it.title.contains("Gluten") }).isTrue()
    }

    @Test
    fun `analyze - detects avoided additives`() {
        val profile = UserProfileEntity().copy(
            bannedAdditiveCodes = listOf("E102", "E110")
        )

        val result = RestrictionsEngine.analyze(
            productText = "Refresco con colorantes",
            nutriments = emptyMap(),
            nutriscore = "a",
            additivesTags = listOf("E102", "E330"),
            restrictions = profile
        )

        assertThat(result.issues.any { it.title.contains("E102") }).isTrue()
    }

    @Test
    fun `analyze - warns about high salt`() {
        val profile = UserProfileEntity().copy(
            enabledNutrientLimits = listOf("salt")
        )

        val result = RestrictionsEngine.analyze(
            productText = "Sopa instantanea",
            nutriments = mapOf("salt" to 4.5),
            nutriscore = "c",
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.issues.any { it.nutrientKey == "salt" }).isTrue()
        assertThat(result.hasWarning).isTrue()
    }

    @Test
    fun `analyze - warns about high saturated fat`() {
        val profile = UserProfileEntity().copy(
            enabledNutrientLimits = listOf("saturatedFat")
        )

        val result = RestrictionsEngine.analyze(
            productText = "Patatas fritas",
            nutriments = mapOf("saturatedFat" to 18.0),
            nutriscore = "d",
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.issues.any { it.nutrientKey == "saturatedFat" }).isTrue()
    }

    @Test
    fun `analyze - nutrient limits match Open Food Facts keys`() {
        val profile = UserProfileEntity().copy(
            enabledNutrientLimits = listOf("saturatedFat", "energy", "protein")
        )

        val result = RestrictionsEngine.analyze(
            productText = "Producto de prueba",
            nutriments = mapOf(
                "saturated-fat" to 18.0,
                "energy-kcal" to 1900.0,
                "proteins" to 10.0
            ),
            nutriscore = null,
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.issues.map { it.nutrientKey })
            .containsExactly("saturatedFat", "energy")
    }

    @Test
    fun `analyze - sodium limit is expressed in milligrams`() {
        val profile = UserProfileEntity().copy(
            enabledNutrientLimits = listOf("sodium")
        )

        val result = RestrictionsEngine.analyze(
            productText = "Salazon",
            nutriments = mapOf("sodium" to 1700.0),
            nutriscore = null,
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.issues.any { it.nutrientKey == "sodium" }).isTrue()
    }

    @Test
    fun `analyze - favorable when no issues`() {
        val profile = UserProfileEntity()

        val result = RestrictionsEngine.analyze(
            productText = "Arroz con verduras",
            nutriments = mapOf("salt" to 0.1, "saturatedFat" to 0.5),
            nutriscore = "a",
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.hasDanger).isFalse()
        assertThat(result.hasWarning).isFalse()
        assertThat(result.issues).isEmpty()
    }

    @Test
    fun `analyze - nutriscore D or E adds warning`() {
        val profile = UserProfileEntity()

        val resultD = RestrictionsEngine.analyze(
            productText = "Producto procesado",
            nutriments = emptyMap(),
            nutriscore = "d",
            additivesTags = emptyList(),
            restrictions = profile
        )

        val resultE = RestrictionsEngine.analyze(
            productText = "Producto muy procesado",
            nutriments = emptyMap(),
            nutriscore = "e",
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(resultD.hasWarning).isTrue()
        assertThat(resultE.hasWarning).isTrue()
    }

    @Test
    fun `analyze - summary names the detected component`() {
        val profile = UserProfileEntity()

        val result = RestrictionsEngine.analyze(
            productText = "Producto procesado",
            nutriments = emptyMap(),
            nutriscore = "d",
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.summary).contains("Nutri-Score: D")
        assertThat(result.summary).doesNotContain("(s)")
    }

    @Test
    fun `analyze - summary uses singular grammar and names the allergen`() {
        val profile = UserProfileEntity().copy(
            selectedAllergenIds = listOf("gluten")
        )

        val result = RestrictionsEngine.analyze(
            productText = "Pan de trigo",
            nutriments = emptyMap(),
            nutriscore = "a",
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.summary).contains("Se ha detectado 1 componente incompatible")
        assertThat(result.summary).contains("Gluten")
    }

    @Test
    fun `analyze - case insensitive allergen detection`() {
        val profile = UserProfileEntity().copy(
            selectedAllergenIds = listOf("eggs")
        )

        val result = RestrictionsEngine.analyze(
            productText = "Mayonesa con HUEVO pasteurizado",
            nutriments = emptyMap(),
            nutriscore = "a",
            additivesTags = emptyList(),
            restrictions = profile
        )

        assertThat(result.hasDanger).isTrue()
    }
}