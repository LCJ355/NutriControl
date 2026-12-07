package com.nutricontrol.app.engine

import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.UserProfileEntity

enum class RecommendationLevel(val label: String) {
    SIN_DATOS("Sin datos"),
    RECOMENDADO("Recomendado"),
    RESTRINGIR("Restringir"),
    NO_RECOMENDADO("No recomendado")
}

data class Recommendation(
    val level: RecommendationLevel,
    val reasons: List<String>
)

object RecommendationEngine {

    fun evaluate(
        glucoseLabel: String,
        uricAcidLabel: String,
        hasDanger: Boolean,
        hasWarning: Boolean,
        profile: UserProfileEntity?,
        nutriments: Map<String, Double> = emptyMap(),
        restrictionIssues: List<RestrictionIssue> = emptyList()
    ): Recommendation {
        var level = RecommendationLevel.RECOMENDADO
        val reasons = mutableListOf<String>()

        fun escalate(newLevel: RecommendationLevel) {
            if (newLevel.ordinal > level.ordinal) level = newLevel
        }

        val conditions = profile?.conditions ?: emptyList()
        val custom = profile?.customConditions ?: emptyList()
        val hasDiabetes = conditions.contains(MedicalCondition.DIABETES_TIPO_1) ||
            conditions.contains(MedicalCondition.DIABETES_TIPO_2) ||
            custom.any { matches(it, listOf("diabet")) }
        val hasGota = conditions.contains(MedicalCondition.GOTA) ||
            conditions.contains(MedicalCondition.HIPERURICEMIA) ||
            custom.any { matches(it, listOf("gota", "uric", "purina")) }
        val hasHipertension = conditions.contains(MedicalCondition.HIPERTENSION) ||
            custom.any { matches(it, listOf("hipertens", "presion", "tension")) }
        val hasColesterol = custom.any { matches(it, listOf("colesterol")) }

        val sinDatosGlucosa = normalize(glucoseLabel) == "SIN DATOS"
        val sinDatosUrico = normalize(uricAcidLabel) == "SIN DATOS"

        // Si no hay ningún dato nutricional y tampoco restricciones, no se puede
        // recomendar ni restringir: se devuelve un estado explícito.
        if (sinDatosGlucosa && sinDatosUrico && !hasDanger && !hasWarning) {
            return Recommendation(
                level = RecommendationLevel.SIN_DATOS,
                reasons = listOf("No se han podido leer datos suficientes del producto.")
            )
        }

        when (normalize(glucoseLabel)) {
            "ALTO" -> {
                escalate(RecommendationLevel.NO_RECOMENDADO)
                reasons.add(
                    if (hasDiabetes) "Alto en hidratos de carbono o azúcares para tu diabetes"
                    else "Alto en hidratos de carbono o azúcares"
                )
            }
            "PRECAUCION" -> {
                escalate(RecommendationLevel.RESTRINGIR)
                reasons.add(
                    if (hasDiabetes) "Hidratos o azúcares moderados: vigila las raciones por tu diabetes"
                    else "Hidratos de carbono o azúcares moderados"
                )
            }
        }

        when (normalize(uricAcidLabel)) {
            "ALTO" -> {
                escalate(RecommendationLevel.NO_RECOMENDADO)
                reasons.add(
                    if (hasGota) "Contiene purinas elevadas: no recomendado para gota o hiperuricemia"
                    else "Contiene purinas elevadas"
                )
            }
            "PRECAUCION" -> {
                escalate(RecommendationLevel.RESTRINGIR)
                reasons.add(
                    if (hasGota) "Purinas moderadas: limita su consumo por gota o hiperuricemia"
                    else "Contenido moderado de purinas"
                )
            }
        }

        if (hasDanger) {
            escalate(RecommendationLevel.NO_RECOMENDADO)
            // Se nombra el motivo concreto: "Contiene elementos incompatibles"
            // no dice si es un alergeno, un aditivo o un limite diario.
            reasons.add(
                concreteReason(
                    issues = restrictionIssues,
                    esPeligro = true,
                    fallback = "Contiene elementos incompatibles con tus restricciones alimentarias"
                )
            )
        } else if (hasWarning) {
            escalate(RecommendationLevel.RESTRINGIR)
            reasons.add(
                concreteReason(
                    issues = restrictionIssues,
                    esPeligro = false,
                    fallback = "Contiene elementos que conviene revisar segun tus restricciones"
                )
            )
        }

        if (hasHipertension) {
            val salt = nutriments["salt"] ?: 0.0
            val sodium = nutriments["sodium"] ?: 0.0
            when {
                salt >= 1.5 || sodium >= 600.0 -> {
                    escalate(RecommendationLevel.NO_RECOMENDADO)
                    reasons.add("Alto contenido en sal o sodio: no recomendado para hipertension")
                }
                salt >= 0.6 || sodium >= 240.0 -> {
                    escalate(RecommendationLevel.RESTRINGIR)
                    reasons.add("Contenido moderado de sal o sodio: vigila por hipertension")
                }
            }
        }

        if (hasColesterol) {
            val saturatedFat = nutriments["saturated-fat"] ?: 0.0
            when {
                saturatedFat >= 5.0 -> {
                    escalate(RecommendationLevel.NO_RECOMENDADO)
                    reasons.add("Alto en grasas saturadas: no recomendado para colesterol alto")
                }
                saturatedFat >= 1.5 -> {
                    escalate(RecommendationLevel.RESTRINGIR)
                    reasons.add("Grasas saturadas moderadas: vigila por colesterol alto")
                }
            }
        }

        if (sinDatosGlucosa || sinDatosUrico) {
            val faltan = buildList {
                if (sinDatosGlucosa) add("glucosa")
                if (sinDatosUrico) add("ácido úrico")
            }
            reasons.add("No se han podido leer datos de ${faltan.joinToString(" ni ")}.")
            if (level == RecommendationLevel.RECOMENDADO) {
                level = RecommendationLevel.SIN_DATOS
            }
        }

        if (reasons.isEmpty()) {
            reasons.add("No se han detectado componentes incompatibles con tu perfil")
        }

        return Recommendation(level = level, reasons = reasons)
    }

    /** Títulos concretos de las restricciones del nivel elegido, o el texto genérico si no llegan. */
    private fun concreteReason(
        issues: List<RestrictionIssue>,
        esPeligro: Boolean,
        fallback: String
    ): String {
        val titulos = issues.filter { it.level.danger == esPeligro }.map { it.title }
        return if (titulos.isEmpty()) fallback else titulos.joinToString(". ")
    }

    private fun matches(text: String, keywords: List<String>): Boolean {
        val normalized = text.lowercase()
            .replace('á', 'a').replace('é', 'e').replace('í', 'i')
            .replace('ó', 'o').replace('ú', 'u').replace('ü', 'u')
        return keywords.any { normalized.contains(it) }
    }

    private fun normalize(label: String): String =
        label.uppercase()
            .replace("Á", "A")
            .replace("É", "E")
            .replace("Í", "I")
            .replace("Ó", "O")
            .replace("Ú", "U")
}