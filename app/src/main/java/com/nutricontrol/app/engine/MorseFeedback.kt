package com.nutricontrol.app.engine

/**
 * Señales de código Morse usadas como aviso sonoro.
 *
 * Cada letra se representa como una lista de símbolos "." (punto) y "-" (raya).
 * La separación entre letras la gestiona el reproductor de audio.
 *
 * El aviso nunca se escribe en pantalla: se emite como pitidos.
 */
enum class MorseSignal(val letters: List<String>) {
    /** Un pitido corto. */
    E(listOf(".")),
    /** Tres pitidos cortos. */
    S(listOf("...")),
    /** Tres pitidos largos. */
    O(listOf("---")),
    /** Escaneo correcto: dos pitidos cortos. */
    I(listOf("..")),
    /** Escaneo incorrecto: una raya y un punto. */
    N(listOf("-.")),
    /** Sin datos suficientes para valorar el producto. */
    SIN_DATOS(listOf("-.-"));

    val pattern: String get() = letters.joinToString(" ")
}

/** Resultado de la operación de escaneo (lectura de etiqueta o código de barras). */
enum class ScanOutcome { CORRECT, INCORRECT }

/**
 * Decide qué señal Morse corresponde a cada situación.
 *
 * - Escaneo correcto -> I (..), escaneo incorrecto -> N (-.)
 * - Resultado con contraindicación (peligro) -> O (---), tres pitidos largos
 * - Resultado con advertencia -> S (...), tres pitidos cortos
 * - Resultado sin contraindicaciones -> E (.), un pitido corto
 */
object MorseFeedback {

    private const val MIN_OCR_CHARS = 5

    fun forScan(outcome: ScanOutcome): MorseSignal = when (outcome) {
        ScanOutcome.CORRECT -> MorseSignal.I
        ScanOutcome.INCORRECT -> MorseSignal.N
    }

    fun forScan(ocrText: String?): MorseSignal =
        forScan(if (isUsableOcrText(ocrText)) ScanOutcome.CORRECT else ScanOutcome.INCORRECT)

    fun forScan(productFound: Boolean): MorseSignal =
        forScan(if (productFound) ScanOutcome.CORRECT else ScanOutcome.INCORRECT)

    /**
     * Señal de resultado basada en la recomendación, que ya agrega las
     * enfermedades descritas en el perfil (diabetes, gota/hiperuricemia,
     * hipertensión, colesterol) y las restricciones alimentarias.
     */
    fun forResult(recommendation: Recommendation): MorseSignal =
        when (recommendation.level) {
            RecommendationLevel.NO_RECOMENDADO -> MorseSignal.O
            RecommendationLevel.RESTRINGIR -> MorseSignal.S
            RecommendationLevel.RECOMENDADO -> MorseSignal.E
            RecommendationLevel.SIN_DATOS -> MorseSignal.SIN_DATOS
        }

    fun forResult(analysis: FullAnalysis): MorseSignal = forResult(analysis.recommendation)

    fun isUsableOcrText(text: String?): Boolean {
        val trimmed = text?.trim().orEmpty()
        return trimmed.length >= MIN_OCR_CHARS && trimmed.any { it.isLetterOrDigit() }
    }
}
