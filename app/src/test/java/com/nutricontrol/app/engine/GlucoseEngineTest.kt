package com.nutricontrol.app.engine

import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.UserProfileEntity
import org.junit.Test

class GlucoseEngineTest {

    @Test
    fun `analyze - favorable when low carbs and sugars, high fiber`() {
        val profile = UserProfileEntity()
        val result = GlucoseEngine.analyze(
            carbs = 10.0,
            sugars = 3.0,
            fiber = 8.0,
            profile = profile
        )

        assertThat(result.label).isEqualTo("FAVORABLE")
        assertThat(result.score).isLessThan(30)
        assertThat(result.carbs).isEqualTo(10.0)
        assertThat(result.sugars).isEqualTo(3.0)
        assertThat(result.fiber).isEqualTo(8.0)
    }

    @Test
    fun `analyze - precaucion when moderate carbs and sugars`() {
        val profile = UserProfileEntity()
        val result = GlucoseEngine.analyze(
            carbs = 30.0,
            sugars = 10.0,
            fiber = 10.0,
            profile = profile
        )

        assertThat(result.label).isEqualTo("PRECAUCIÓN")
        assertThat(result.score).isGreaterThan(30)
        assertThat(result.score).isLessThan(60)
    }

    @Test
    fun `analyze - alto when high carbs and sugars`() {
        val profile = UserProfileEntity()
        val result = GlucoseEngine.analyze(
            carbs = 60.0,
            sugars = 25.0,
            fiber = 1.0,
            profile = profile
        )

        assertThat(result.label).isEqualTo("ALTO")
        assertThat(result.score).isGreaterThan(60)
    }

    @Test
    fun `analyze - applies stricter thresholds for diabetes`() {
        val profile = UserProfileEntity().copy(
            conditions = listOf(MedicalCondition.DIABETES_TIPO_2)
        )

        val result = GlucoseEngine.analyze(
            carbs = 20.0,
            sugars = 8.0,
            fiber = 4.0,
            profile = profile
        )

        assertThat(result.reason).contains("umbrales ajustados")
    }

    @Test
    fun `analyze - handles null values gracefully`() {
        val profile = UserProfileEntity()
        val result = GlucoseEngine.analyze(
            carbs = null,
            sugars = null,
            fiber = null,
            profile = profile
        )

        assertThat(result.label).isEqualTo("SIN DATOS")
        assertThat(result.reason).contains("No se han podido extraer datos")
        assertThat(result.carbs).isNull()
        assertThat(result.sugars).isNull()
        assertThat(result.fiber).isNull()
    }

    @Test
    fun `analyze - score is clamped between 0 and 100`() {
        val profile = UserProfileEntity()

        val resultHigh = GlucoseEngine.analyze(
            carbs = 100.0,
            sugars = 50.0,
            fiber = 0.0,
            profile = profile
        )
        assertThat(resultHigh.score).isAtMost(100)

        val resultLow = GlucoseEngine.analyze(
            carbs = 0.0,
            sugars = 0.0,
            fiber = 20.0,
            profile = profile
        )
        assertThat(resultLow.score).isAtLeast(0)
    }
}