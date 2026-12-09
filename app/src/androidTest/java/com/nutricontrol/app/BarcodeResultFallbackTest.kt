package com.nutricontrol.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.engine.ProductInfo
import com.nutricontrol.app.ui.NutriControlTheme
import com.nutricontrol.app.viewmodel.AnalysisSaveState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BarcodeResultFallbackTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun botonEscanearEtiquetaCuandoElProductoNoExiste() {
        var escanearPulsado = false

        composeRule.setContent {
            NutriControlTheme {
                BarcodeResultScreen(
                    product = ProductInfo(
                        barcode = "0000000000000",
                        found = false,
                        productName = null,
                        brands = null,
                        nutriscoreGrade = null,
                        ingredientsText = null,
                        nutrimentsPer100g = emptyMap(),
                        imageUrl = null,
                        error = "Producto no encontrado en Open Food Facts."
                    ),
                    result = null,
                    saveState = AnalysisSaveState.ASK,
                    onSaveAnalysis = {},
                    onDiscardAnalysis = {},
                    onBack = {},
                    onScanLabel = { escanearPulsado = true }
                )
            }
        }

        composeRule.onNodeWithText("Escanear etiqueta de todos modos")
            .assertIsDisplayed()
            .performClick()

        assertThat(escanearPulsado).isTrue()
    }
}
