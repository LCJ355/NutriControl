package com.nutricontrol.app.audio

import android.media.AudioManager
import android.media.ToneGenerator
import com.nutricontrol.app.engine.MorseSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Reproduce una [MorseSignal] con un tono de notificación.
 *
 * Duraciones estándar de Morse a 120 ms por punto:
 * punto = 1 unidad, raya = 3 unidades, silencio entre símbolos = 1 unidad,
 * silencio entre letras = 3 unidades.
 */
object MorsePlayer {

    private const val UNIT_MS = 120
    private const val DOT_MS = UNIT_MS
    private const val DASH_MS = UNIT_MS * 3
    private const val SYMBOL_GAP_MS = UNIT_MS
    private const val LETTER_GAP_MS = UNIT_MS * 3
    private const val VOLUME = 90

    private const val TONE = ToneGenerator.TONE_PROP_BEEP

    suspend fun play(signal: MorseSignal) {
        withContext(Dispatchers.Default) {
            val toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, VOLUME)
            }.getOrNull() ?: return@withContext

            try {
                signal.letters.forEachIndexed { letterIndex, letter ->
                    letter.forEach { symbol ->
                        val duration = if (symbol == '-') DASH_MS else DOT_MS
                        toneGenerator.startTone(TONE, duration)
                        delay((duration + SYMBOL_GAP_MS).toLong())
                    }
                    if (letterIndex != signal.letters.lastIndex) {
                        delay(LETTER_GAP_MS.toLong())
                    }
                }
            } finally {
                toneGenerator.release()
            }
        }
    }
}
