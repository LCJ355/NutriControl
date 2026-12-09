package com.nutricontrol.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.ui.components.AnalysisSaveCard
import com.nutricontrol.app.viewmodel.AnalysisSaveState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnalysisSaveCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun guardarAvisaAlViewModel() {
        var guardado = false
        composeRule.setContent {
            NutriControlTheme {
                AnalysisSaveCard(
                    state = AnalysisSaveState.ASK,
                    onSave = { guardado = true },
                    onDiscard = {}
                )
            }
        }

        composeRule.onNodeWithText("Guardar").performClick()

        assertThat(guardado).isTrue()
    }

    @Test
    fun eliminarDescartaElAnalisis() {
        var descartado = false
        composeRule.setContent {
            NutriControlTheme {
                AnalysisSaveCard(
                    state = AnalysisSaveState.ASK,
                    onSave = {},
                    onDiscard = { descartado = true }
                )
            }
        }

        composeRule.onNodeWithText("Eliminar").performClick()

        assertThat(descartado).isTrue()
    }

    @Test
    fun elEstadoGuardadoSeMuestra() {
        composeRule.setContent {
            NutriControlTheme {
                AnalysisSaveCard(
                    state = AnalysisSaveState.SAVED,
                    onSave = {},
                    onDiscard = {}
                )
            }
        }

        composeRule.onNodeWithText("Análisis guardado en el historial.")
            .assertIsDisplayed()
    }
}
