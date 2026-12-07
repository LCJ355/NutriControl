package com.nutricontrol.app.engine

import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.UserProfileEntity

object GlucoseEngine {

    data class Thresholds(
        val carbsLow: Double,
        val carbsHigh: Double,
        val sugarsLow: Double,
        val sugarsHigh: Double,
        val fiberGood: Double,
        val fiberOk: Double
    )

    private val defaultThresholds = Thresholds(
        carbsLow = 15.0,
        carbsHigh = 45.0,
        sugarsLow = 5.0,
        sugarsHigh = 15.0,
        fiberGood = 6.0,
        fiberOk = 3.0
    )

    fun analyze(
        carbs: Double?,
        sugars: Double?,
        fiber: Double?,
        profile: UserProfileEntity?
    ): GlucoseAnalysis {
        // Sin ningún dato no se puede clasificar. Antes se devolvía PRECAUCIÓN
        // por el valor inicial del score, y la app acababa diciendo "Restringir"
        // sin haber leído nada.
        if (carbs == null && sugars == null && fiber == null) {
            return GlucoseAnalysis(
                label = "SIN DATOS",
                reason = "No se han podido extraer datos de hidratos, azúcares ni fibra de la etiqueta.",
                carbs = null,
                sugars = null,
                fiber = null,
                score = 0
            )
        }

        val t = if (profile != null && hasDiabetes(profile)) {
            defaultThresholds.copy(
                carbsLow = defaultThresholds.carbsLow * 0.8,
                carbsHigh = defaultThresholds.carbsHigh * 0.8,
                sugarsLow = defaultThresholds.sugarsLow * 0.8,
                sugarsHigh = defaultThresholds.sugarsHigh * 0.8
            )
        } else {
            defaultThresholds
        }

        var score = 50

        val carbsStatus = when {
            carbs == null -> null
            carbs < t.carbsLow -> { score -= 10; "dentro de los niveles favorables" }
            carbs < t.carbsHigh -> { score += 0; "nivel moderado" }
            else -> { score += 20; "nivel elevado" }
        }

        val sugarsStatus = when {
            sugars == null -> null
            sugars < t.sugarsLow -> { score -= 10; "bajo" }
            sugars < t.sugarsHigh -> { score += 0; "nivel moderado" }
            else -> { score += 20; "nivel elevado" }
        }

        val fiberStatus = when {
            fiber == null -> null
            fiber > t.fiberGood -> { score -= 10; "buena fuente de fibra" }
            fiber > t.fiberOk -> { score += 0; "fuente moderada de fibra" }
            else -> { score += 10; "bajo en fibra" }
        }

        val label = when {
            score <= 30 -> "FAVORABLE"
            score <= 60 -> "PRECAUCIÓN"
            else -> "ALTO"
        }

        val reason = buildString {
            if (carbs != null) {
                append("Hidratos: ${formatValue(carbs)} g/100 g — $carbsStatus")
            }
            if (sugars != null) {
                if (isNotEmpty()) append(". ")
                append("Azúcares: ${formatValue(sugars)} g/100 g — $sugarsStatus")
            }
            if (fiber != null) {
                if (isNotEmpty()) append(". ")
                append("Fibra: ${formatValue(fiber)} g/100 g — $fiberStatus")
            }
            if (carbs == null && sugars == null && fiber == null) {
                append("No se han podido extraer datos de hidratos, azúcares o fibra.")
            }
            if (profile != null && hasDiabetes(profile)) {
                append(" Se han aplicado umbrales ajustados por condición médica.")
            }
        }

        return GlucoseAnalysis(
            label = label,
            reason = reason,
            carbs = carbs,
            sugars = sugars,
            fiber = fiber,
            score = score.coerceIn(0, 100)
        )
    }

    private fun hasDiabetes(profile: UserProfileEntity): Boolean {
        return profile.conditions.contains(MedicalCondition.DIABETES_TIPO_1) ||
            profile.conditions.contains(MedicalCondition.DIABETES_TIPO_2)
    }

    private fun formatValue(v: Double): String {
        return if (v == v.toLong().toDouble()) {
            v.toLong().toString()
        } else {
            "%.1f".format(v)
        }
    }
}
