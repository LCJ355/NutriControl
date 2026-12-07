package com.nutricontrol.app.engine

import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.PurineAliasEntity
import com.nutricontrol.app.data.PurineFoodEntity
import com.nutricontrol.app.data.UserProfileEntity
import org.junit.Test

class PurineEngineTest {

    private val testPurineFoods = listOf(
        PurineFoodEntity(
            nameEs = "Sardina",
            nameEn = "Sardine",
            purineMg = 300,
            category = "MUY_ALTA",
            isAlcohol = false
        ),
        PurineFoodEntity(
            nameEs = "Cerveza",
            nameEn = "Beer",
            purineMg = 15,
            category = "BAJA",
            isAlcohol = true
        ),
        PurineFoodEntity(
            nameEs = "Pollo",
            nameEn = "Chicken",
            purineMg = 170,
            category = "ALTA",
            isAlcohol = false
        )
    )

    private val testAliases = listOf(
        PurineAliasEntity.from(listOf("sardina", "sardinas"), "Sardina"),
        PurineAliasEntity.from(listOf("cerveza"), "Cerveza"),
        PurineAliasEntity.from(listOf("pollo"), "Pollo")
    )

    @Test
    fun `analyze - favorable when no purine ingredients`() {
        val ingredients = listOf("agua", "sal", "azucar", "aceite")
        val profile = UserProfileEntity()

        val result = PurineEngine.analyze(ingredients, testPurineFoods, testAliases, profile)

        assertThat(result.label).isEqualTo("FAVORABLE")
        assertThat(result.matchedFoods).isEmpty()
        assertThat(result.reason).contains("No se han identificado")
    }

    @Test
    fun `analyze - sin ingredientes devuelve SIN DATOS`() {
        val result = PurineEngine.analyze(
            ingredients = emptyList(),
            purineFoods = testPurineFoods,
            aliases = testAliases,
            profile = UserProfileEntity()
        )

        assertThat(result.label).isEqualTo("SIN DATOS")
        assertThat(result.reason).contains("No se ha podido leer la lista de ingredientes")
    }

    @Test
    fun `analyze - detects high purine ingredient`() {
        val ingredients = listOf("sardina", "pan")
        val profile = UserProfileEntity()

        val result = PurineEngine.analyze(ingredients, testPurineFoods, testAliases, profile)

        assertThat(result.matchedFoods).hasSize(1)
        assertThat(result.matchedFoods[0].nameEs).isEqualTo("Sardina")
        assertThat(result.matchedFoods[0].category).isEqualTo("MUY_ALTA")
    }

    @Test
    fun `analyze - detects alcohol and adds warning`() {
        val ingredients = listOf("cerveza", "agua", "malta")
        val profile = UserProfileEntity()

        val result = PurineEngine.analyze(ingredients, testPurineFoods, testAliases, profile)

        assertThat(result.matchedFoods.any { it.isAlcohol }).isTrue()
        assertThat(result.reason).contains("alcohol")
    }

    @Test
    fun `analyze - case insensitive matching`() {
        val ingredients = listOf("SARDINA", "PoLlO", "CeRvEzA")
        val profile = UserProfileEntity()

        val result = PurineEngine.analyze(ingredients, testPurineFoods, testAliases, profile)

        assertThat(result.matchedFoods.map { it.nameEs })
            .containsExactly("Sardina", "Pollo", "Cerveza")
    }

    @Test
    fun `analyze - whole word matching only`() {
        val ingredients = listOf("sardinasin", "polloentero")
        val profile = UserProfileEntity()

        val result = PurineEngine.analyze(ingredients, testPurineFoods, testAliases, profile)

        assertThat(result.matchedFoods).isEmpty()
    }

    @Test
    fun `analyze - gout profile escalates label`() {
        val ingredients = listOf("pollo")
        val profile = UserProfileEntity().copy(
            conditions = listOf(MedicalCondition.GOTA)
        )

        val result = PurineEngine.analyze(ingredients, testPurineFoods, testAliases, profile)

        assertThat(result.label).isEqualTo("ALTO")
        assertThat(result.reason).contains("ATENCION")
    }

    @Test
    fun `analyze - distinct matched foods`() {
        val ingredients = listOf("pollo", "pollo", "pollo")
        val profile = UserProfileEntity()

        val result = PurineEngine.analyze(ingredients, testPurineFoods, testAliases, profile)

        assertThat(result.matchedFoods).hasSize(1)
    }

    @Test
    fun `analyze - uses database values when available`() {
        val ingredients = listOf("sardina")
        val profile = UserProfileEntity()

        val result = PurineEngine.analyze(ingredients, testPurineFoods, testAliases, profile)

        assertThat(result.matchedFoods[0].purineMg).isEqualTo(300)
        assertThat(result.matchedFoods[0].confidence).isEqualTo(0.95f)
    }
}