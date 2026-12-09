package com.nutricontrol.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AboutScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun muestraElMenuYLaPrivacidad() {
        composeRule.setContent {
            NutriControlTheme {
                AboutScreen(
                    onBack = {},
                    onOpenInstructions = {}
                )
            }
        }

        composeRule.onNodeWithText("Información y ayuda").assertIsDisplayed()
        composeRule.onNodeWithText("Buscar actualización").assertIsDisplayed()
        composeRule.onNodeWithText("Cómo usar").assertIsDisplayed()
        composeRule.onNodeWithText("Privacidad").performScrollTo().performClick()

        composeRule.onNodeWithText("Qué se guarda en el teléfono").assertIsDisplayed()
        composeRule.onNodeWithText("Permisos").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun comoUsarAvisaAlNavegador() {
        var abierto = false
        composeRule.setContent {
            NutriControlTheme {
                AboutScreen(
                    onBack = {},
                    onOpenInstructions = { abierto = true }
                )
            }
        }

        composeRule.onNodeWithText("Cómo usar").performClick()

        assertThat(abierto).isTrue()
    }

    @Test
    fun verificarInstalacionMuestraLaFirma() {
        composeRule.setContent {
            NutriControlTheme {
                AboutScreen(
                    onBack = {},
                    onOpenInstructions = {}
                )
            }
        }

        composeRule.onNodeWithText("Verificar instalación").performScrollTo().performClick()

        composeRule.onNodeWithText("Datos de la instalación").assertIsDisplayed()
        composeRule.onNodeWithText("Huella de firma (SHA-256)").assertIsDisplayed()
        composeRule.onNodeWithText("com.nutricontrol.app").assertIsDisplayed()
    }
}
