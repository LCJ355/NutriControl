package com.nutricontrol.app.engine

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MorseFeedbackTest {

    @Test
    fun `scan correcto usa la letra I`() {
        assertThat(MorseFeedback.forScan(ScanOutcome.CORRECT)).isEqualTo(MorseSignal.I)
        assertThat(MorseSignal.I.pattern).isEqualTo("..")
    }

    @Test
    fun `scan incorrecto usa la letra N`() {
        assertThat(MorseFeedback.forScan(ScanOutcome.INCORRECT)).isEqualTo(MorseSignal.N)
        assertThat(MorseSignal.N.pattern).isEqualTo("-.")
    }

    @Test
    fun `ocr con texto utilizable es correcto`() {
        assertThat(MorseFeedback.forScan("Hidratos de carbono 12 g")).isEqualTo(MorseSignal.I)
    }

    @Test
    fun `ocr vacio o demasiado corto es incorrecto`() {
        assertThat(MorseFeedback.forScan("")).isEqualTo(MorseSignal.N)
        assertThat(MorseFeedback.forScan(null)).isEqualTo(MorseSignal.N)
        assertThat(MorseFeedback.forScan("a")).isEqualTo(MorseSignal.N)
        assertThat(MorseFeedback.forScan(".....")).isEqualTo(MorseSignal.N)
    }

    @Test
    fun `codigo de barras encontrado es correcto`() {
        assertThat(MorseFeedback.forScan(productFound = true)).isEqualTo(MorseSignal.I)
        assertThat(MorseFeedback.forScan(productFound = false)).isEqualTo(MorseSignal.N)
    }

    @Test
    fun `contraindicacion usa tres pitidos largos`() {
        val recommendation = Recommendation(RecommendationLevel.NO_RECOMENDADO, emptyList())
        assertThat(MorseFeedback.forResult(recommendation)).isEqualTo(MorseSignal.O)
        assertThat(MorseSignal.O.pattern).isEqualTo("---")
    }

    @Test
    fun `advertencia usa tres pitidos cortos`() {
        val recommendation = Recommendation(RecommendationLevel.RESTRINGIR, emptyList())
        assertThat(MorseFeedback.forResult(recommendation)).isEqualTo(MorseSignal.S)
        assertThat(MorseSignal.S.pattern).isEqualTo("...")
    }

    @Test
    fun `sin contraindicaciones usa un pitido corto`() {
        val recommendation = Recommendation(RecommendationLevel.RECOMENDADO, emptyList())
        assertThat(MorseFeedback.forResult(recommendation)).isEqualTo(MorseSignal.E)
        assertThat(MorseSignal.E.pattern).isEqualTo(".")
    }
}
