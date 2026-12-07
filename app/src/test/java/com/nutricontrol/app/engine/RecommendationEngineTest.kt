package com.nutricontrol.app.engine

import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.UserProfileEntity
import org.junit.Test

class RecommendationEngineTest {

    @Test
    fun `recomendado when favorable and no conditions`() {
        val result = RecommendationEngine.evaluate(
            glucoseLabel = "FAVORABLE",
            uricAcidLabel = "FAVORABLE",
            hasDanger = false,
            hasWarning = false,
            profile = UserProfileEntity()
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.RECOMENDADO)
    }

    @Test
    fun `sin datos no recomienda ni restringe`() {
        val result = RecommendationEngine.evaluate(
            glucoseLabel = "SIN DATOS",
            uricAcidLabel = "SIN DATOS",
            hasDanger = false,
            hasWarning = false,
            profile = UserProfileEntity()
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.SIN_DATOS)
        assertThat(result.reasons).isNotEmpty()
    }

    @Test
    fun `nombra la restricción concreta en vez de un texto genérico`() {
        val issues = listOf(
            RestrictionIssue(
                type = IssueType.ALLERGEN,
                level = IssueLevel.DANGER,
                title = "Alérgeno: Lactosa",
                message = "Este producto contiene lactosa."
            ),
            RestrictionIssue(
                type = IssueType.NUTRIENT,
                level = IssueLevel.WARNING,
                title = "Sal: 4.5g (90% del límite diario)",
                message = "Supera los límites diarios."
            )
        )

        val result = RecommendationEngine.evaluate(
            glucoseLabel = "FAVORABLE",
            uricAcidLabel = "FAVORABLE",
            hasDanger = true,
            hasWarning = false,
            profile = UserProfileEntity(),
            restrictionIssues = issues
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.NO_RECOMENDADO)
        assertThat(result.reasons.any { it.contains("Lactosa") }).isTrue()
        // Solo el motivo del nivel que manda: el aviso de sal no diluye la contraindicación.
        assertThat(result.reasons.none { it.contains("Sal") }).isTrue()
    }

    @Test
    fun `mantiene el texto genérico si no llegan los detalles`() {
        val result = RecommendationEngine.evaluate(
            glucoseLabel = "FAVORABLE",
            uricAcidLabel = "FAVORABLE",
            hasDanger = true,
            hasWarning = false,
            profile = UserProfileEntity()
        )

        assertThat(result.reasons.any { it.contains("incompatibles") }).isTrue()
    }

    @Test
    fun `no recomendado when glucose alto with diabetes`() {
        val profile = UserProfileEntity().copy(
            conditions = listOf(MedicalCondition.DIABETES_TIPO_2)
        )

        val result = RecommendationEngine.evaluate(
            glucoseLabel = "ALTO",
            uricAcidLabel = "FAVORABLE",
            hasDanger = false,
            hasWarning = false,
            profile = profile
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.NO_RECOMENDADO)
        assertThat(result.reasons.any { it.contains("diabetes") }).isTrue()
    }

    @Test
    fun `restringir when uric acid precaucion with gout`() {
        val profile = UserProfileEntity().copy(
            conditions = listOf(MedicalCondition.GOTA)
        )

        val result = RecommendationEngine.evaluate(
            glucoseLabel = "FAVORABLE",
            uricAcidLabel = "PRECAUCIÓN",
            hasDanger = false,
            hasWarning = false,
            profile = profile
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.RESTRINGIR)
        assertThat(result.reasons.any { it.contains("gota") || it.contains("purinas") }).isTrue()
    }

    @Test
    fun `no recomendado when restrictions danger`() {
        val result = RecommendationEngine.evaluate(
            glucoseLabel = "FAVORABLE",
            uricAcidLabel = "FAVORABLE",
            hasDanger = true,
            hasWarning = false,
            profile = UserProfileEntity()
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.NO_RECOMENDADO)
    }

    @Test
    fun `no recomendado when hypertension and high salt`() {
        val profile = UserProfileEntity().copy(
            conditions = listOf(MedicalCondition.HIPERTENSION)
        )

        val result = RecommendationEngine.evaluate(
            glucoseLabel = "FAVORABLE",
            uricAcidLabel = "FAVORABLE",
            hasDanger = false,
            hasWarning = false,
            profile = profile,
            nutriments = mapOf("salt" to 2.0)
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.NO_RECOMENDADO)
    }

    @Test
    fun `no recomendado when custom colesterol condition and high saturated fat`() {
        val profile = UserProfileEntity().copy(
            customConditions = listOf("Colesterol alto")
        )

        val result = RecommendationEngine.evaluate(
            glucoseLabel = "FAVORABLE",
            uricAcidLabel = "FAVORABLE",
            hasDanger = false,
            hasWarning = false,
            profile = profile,
            nutriments = mapOf("saturated-fat" to 8.0)
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.NO_RECOMENDADO)
        assertThat(result.reasons.any { it.contains("colesterol") }).isTrue()
    }

    @Test
    fun `restringir when custom diabetes condition and moderate glucose`() {
        val profile = UserProfileEntity().copy(
            customConditions = listOf("Diabetes gestacional")
        )

        val result = RecommendationEngine.evaluate(
            glucoseLabel = "PRECAUCIÓN",
            uricAcidLabel = "FAVORABLE",
            hasDanger = false,
            hasWarning = false,
            profile = profile
        )

        assertThat(result.level).isEqualTo(RecommendationLevel.RESTRINGIR)
        assertThat(result.reasons.any { it.contains("diabetes") }).isTrue()
    }
}