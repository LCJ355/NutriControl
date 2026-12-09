package com.nutricontrol.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nutricontrol.app.ui.NutriControlTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prueba de humo de la interfaz real: monta la app sin pasar por el diálogo de
 * permiso de cámara (se simula concedido) y comprueba que Inicio y Perfil
 * aparecen. Se ejecuta en un dispositivo o emulador.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun abreInicioYNavegaAPerfil() {
        composeRule.setContent {
            NutriControlTheme {
                NutriControlApp(cameraPermissionGranted = true)
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("NutriControl").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("NutriControl").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Carta QR").assertIsDisplayed()

        // "Perfil" solo existe en la barra inferior desde que se quitaron las
        // tarjetas redundantes de Inicio.
        composeRule.onAllNodesWithText("Perfil").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Perfil personal").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Perfil personal").assertIsDisplayed()
    }

    @Test
    fun abreInformacionDesdeLaBarraInferior() {
        composeRule.setContent {
            NutriControlTheme {
                NutriControlApp(cameraPermissionGranted = true)
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Info").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Info").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Información y ayuda").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Información y ayuda").assertIsDisplayed()
    }
}
