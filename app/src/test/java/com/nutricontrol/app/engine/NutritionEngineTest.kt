package com.nutricontrol.app.engine

import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.data.PurineAliasEntity
import com.nutricontrol.app.data.PurineFoodEntity
import com.nutricontrol.app.data.UserProfileEntity
import kotlinx.coroutines.runBlocking
import org.junit.Test

class NutritionEngineTest {

    private val testPurineFoods = listOf(
        PurineFoodEntity(
            nameEs = "Sardina",
            nameEn = "Sardine",
            purineMg = 300,
            category = "MUY_ALTA",
            isAlcohol = false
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
        PurineAliasEntity.from(listOf("pollo"), "Pollo")
    )

    @Test
    fun `analyze - sin datos devuelve SIN DATOS`() = runBlocking {
        val productInfo = ProductInfo(
            barcode = "0000000000000",
            found = false,
            productName = null,
            brands = null,
            nutriscoreGrade = null,
            ingredientsText = null,
            nutrimentsPer100g = emptyMap(),
            imageUrl = null,
            error = "Producto no encontrado en Open Food Facts."
        )

        val result = NutritionEngine.analyze(
            ocrText = null,
            productInfo = productInfo,
            profile = UserProfileEntity(),
            purineFoods = testPurineFoods,
            purineAliases = testAliases
        )

        assertThat(result.overallLabel).isEqualTo("SIN DATOS")
        assertThat(result.recommendation.level).isEqualTo(RecommendationLevel.SIN_DATOS)
    }

    @Test
    fun `analyze - uses product info from barcode`() = runBlocking {
        val productInfo = ProductInfo(
            barcode = "123456789",
            found = true,
            productName = "Test Product",
            brands = "Test Brand",
            nutriscoreGrade = "a",
            ingredientsText = "pollo, arroz, aceite",
            nutrimentsPer100g = mapOf(
                "carbohydrates" to 20.0,
                "sugars" to 5.0,
                "fiber" to 3.0
            ),
            imageUrl = "http://example.com/image.jpg",
            categories = "comidas preparadas",
            additivesTags = listOf("E300")
        )
        val profile = UserProfileEntity()

        val result = NutritionEngine.analyze(
            ocrText = null,
            productInfo = productInfo,
            profile = profile,
            purineFoods = testPurineFoods,
            purineAliases = testAliases
        )

        assertThat(result.scannedWith).isEqualTo("CODIGO DE BARRAS")
        assertThat(result.glucose.carbs).isEqualTo(20.0)
        assertThat(result.glucose.sugars).isEqualTo(5.0)
        assertThat(result.glucose.fiber).isEqualTo(3.0)
        assertThat(result.uricAcid.matchedFoods.any { it.nameEs == "Pollo" }).isTrue()
    }

    @Test
    fun `analyze - uses OCR text when no product info`() = runBlocking {
        val ocrText = """
            INGREDIENTES: pollo, arroz, aceite, sal
            VALORES NUTRICIONALES POR 100G:
            HIDRATOS DE CARBONO 15g
            AZUCARES 3g
            FIBRA ALIMENTARIA 2g
        """.trimIndent()

        val profile = UserProfileEntity()

        val result = NutritionEngine.analyze(
            ocrText = ocrText,
            productInfo = null,
            profile = profile,
            purineFoods = testPurineFoods,
            purineAliases = testAliases
        )

        assertThat(result.scannedWith).isEqualTo("OCR")
        assertThat(result.glucose.carbs).isEqualTo(15.0)
        assertThat(result.glucose.sugars).isEqualTo(3.0)
        assertThat(result.glucose.fiber).isEqualTo(2.0)
        assertThat(result.uricAcid.matchedFoods.any { it.nameEs == "Pollo" }).isTrue()
    }

    @Test
    fun `analyze - overall label REVISAR when glucose is ALTO`() = runBlocking {
        val productInfo = ProductInfo(
            barcode = "123",
            found = true,
            productName = "High Sugar Product",
            brands = null,
            nutriscoreGrade = "e",
            ingredientsText = "azucar, harina",
            nutrimentsPer100g = mapOf(
                "carbohydrates" to 80.0,
                "sugars" to 50.0,
                "fiber" to 0.5
            ),
            imageUrl = null,
            categories = null,
            additivesTags = emptyList()
        )
        val profile = UserProfileEntity()

        val result = NutritionEngine.analyze(
            ocrText = null,
            productInfo = productInfo,
            profile = profile,
            purineFoods = testPurineFoods,
            purineAliases = testAliases
        )

        assertThat(result.overallLabel).isEqualTo("REVISAR")
    }

    @Test
    fun `analyze - overall label SIN ALERTAS when all favorable`() = runBlocking {
        val productInfo = ProductInfo(
            barcode = "123",
            found = true,
            productName = "Healthy Product",
            brands = null,
            nutriscoreGrade = "a",
            ingredientsText = "espinacas, zanahoria, aceite",
            nutrimentsPer100g = mapOf(
                "carbohydrates" to 10.0,
                "sugars" to 2.0,
                "fiber" to 5.0
            ),
            imageUrl = null,
            categories = null,
            additivesTags = emptyList()
        )
        val profile = UserProfileEntity()

        val result = NutritionEngine.analyze(
            ocrText = null,
            productInfo = productInfo,
            profile = profile,
            purineFoods = testPurineFoods,
            purineAliases = testAliases
        )

        assertThat(result.overallLabel).isEqualTo("SIN ALERTAS")
    }
}