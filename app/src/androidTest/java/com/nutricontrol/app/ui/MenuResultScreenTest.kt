package com.nutricontrol.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.menu.MenuAlert
import com.nutricontrol.app.menu.MenuAlertLevel
import com.nutricontrol.app.menu.MenuAnalysis
import com.nutricontrol.app.menu.MenuDish
import com.nutricontrol.app.menu.MenuSaveState
import com.nutricontrol.app.menu.MenuSource
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MenuResultScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val analisis = MenuAnalysis(
        url = "https://carta.example.com/menu",
        domain = "carta.example.com",
        source = MenuSource.WEB,
        dishes = listOf(
            MenuDish(
                name = "Croquetas de jamón",
                section = "ENTRANTES",
                alerts = listOf(
                    MenuAlert(
                        level = MenuAlertLevel.DANGER,
                        title = "Alérgeno: Gluten",
                        detail = "La carta sugiere gluten."
                    )
                )
            ),
            MenuDish(
                name = "Paella de marisco",
                section = "PRINCIPALES",
                alerts = listOf(
                    MenuAlert(
                        level = MenuAlertLevel.WARNING,
                        title = "Aviso para ácido úrico",
                        detail = "Marisco: conviene moderar la ración."
                    )
                )
            )
        )
    )

    @Test
    fun muestraLosPlatosYLosAvisos() {
        composeRule.setContent {
            NutriControlTheme {
                MenuResultScreen(
                    analysis = analisis,
                    loading = false,
                    progress = "",
                    error = null,
                    url = analisis.url,
                    saveState = MenuSaveState.ASK,
                    onSave = {},
                    onDismissSave = {},
                    onRetry = {},
                    onScanAnother = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("Carta de restaurante").assertIsDisplayed()
        composeRule.onNodeWithText("Croquetas de jamón").assertIsDisplayed()
        composeRule.onNodeWithText("Alérgeno: Gluten").assertIsDisplayed()
        composeRule.onNodeWithText("Paella de marisco").assertIsDisplayed()
        composeRule.onNodeWithText("Aviso para ácido úrico").assertIsDisplayed()
        composeRule.onNodeWithText("Escanear otra carta")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun ofreceGuardarLaCartaEnElHistorial() {
        var guardada = false
        composeRule.setContent {
            NutriControlTheme {
                MenuResultScreen(
                    analysis = analisis,
                    loading = false,
                    progress = "",
                    error = null,
                    url = analisis.url,
                    saveState = MenuSaveState.ASK,
                    onSave = { guardada = true },
                    onDismissSave = {},
                    onRetry = {},
                    onScanAnother = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("¿Guardar esta carta en el historial?")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Guardar")
            .performScrollTo()
            .performClick()

        assertThat(guardada).isTrue()
    }

    @Test
    fun elBotonReintentarVuelveALanzarLaDescarga() {
        var reintentado = false
        composeRule.setContent {
            NutriControlTheme {
                MenuResultScreen(
                    analysis = null,
                    loading = false,
                    progress = "",
                    error = "No se pudo descargar la carta.",
                    url = "https://carta.example.com/menu",
                    saveState = MenuSaveState.ASK,
                    onSave = {},
                    onDismissSave = {},
                    onRetry = { reintentado = true },
                    onScanAnother = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("Reintentar").performClick()

        assertThat(reintentado).isTrue()
    }
}
