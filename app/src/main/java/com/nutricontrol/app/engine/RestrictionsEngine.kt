package com.nutricontrol.app.engine

import com.nutricontrol.app.data.Allergen
import com.nutricontrol.app.data.AllergenData
import com.nutricontrol.app.data.ActivityLevel
import com.nutricontrol.app.data.ENumberMatcher
import com.nutricontrol.app.data.NutrientLimit
import com.nutricontrol.app.data.NutrientLimitData
import com.nutricontrol.app.data.SemaphoreAdditive
import com.nutricontrol.app.data.SemaphoreLevel
import com.nutricontrol.app.data.UserProfileEntity

enum class IssueType { ALLERGEN, INGREDIENT, ADDITIVE, NUTRIENT, NUTRI_SCORE }

enum class IssueLevel(val danger: Boolean) { DANGER(true), WARNING(false) }

data class RestrictionIssue(
    val type: IssueType,
    val level: IssueLevel,
    val title: String,
    val message: String,
    val additiveLevel: SemaphoreLevel? = null,
    val nutrientKey: String? = null,
    val percentage: Int? = null
)

data class RestrictionAnalysis(
    val issues: List<RestrictionIssue>,
    val summary: String,
    val hasDanger: Boolean,
    val hasWarning: Boolean
)

object RestrictionsEngine {

    /**
     * @param additiveCatalog catálogo valorado de aditivos del Estudio Clínico
     *   ([com.nutricontrol.app.data.AdditiveCatalog]). Si se omite, los aditivos
     *   detectados por `additivesTags` se notifican sin descripción del estudio.
     */
    fun analyze(
        productText: String,
        nutriments: Map<String, Double>,
        nutriscore: String?,
        additivesTags: List<String>,
        restrictions: UserProfileEntity?,
        additiveCatalog: List<SemaphoreAdditive> = emptyList()
    ): RestrictionAnalysis {
        val issues = mutableListOf<RestrictionIssue>()

        if (restrictions != null) {
            checkAllergens(issues, productText, restrictions)
            checkBannedIngredients(issues, productText, restrictions)
            checkAdditives(issues, productText, additivesTags, restrictions, additiveCatalog)
            checkNutrientLimits(issues, nutriments, restrictions)
        }
        checkNutriscore(issues, nutriscore)

        val danger = issues.filter { it.level.danger }
        val warning = issues.filter { !it.level.danger }
        val hasDanger = danger.isNotEmpty()
        val hasWarning = warning.isNotEmpty()

        // El resumen nombra los elementos detectados: antes solo decía
        // "1 componente incompatible" y el usuario tenía que buscarlo en la lista.
        val summary = when {
            hasDanger -> {
                val cuantos = if (danger.size == 1) {
                    "1 componente incompatible"
                } else {
                    "${danger.size} componentes incompatibles"
                }
                val verbo = if (danger.size == 1) "Se ha" else "Se han"
                "$verbo detectado $cuantos con tu perfil: ${danger.joinToString("; ") { it.title }}."
            }
            hasWarning -> {
                val cuantos = if (warning.size == 1) "1 aspecto" else "${warning.size} aspectos"
                "Hay $cuantos que conviene revisar: ${warning.joinToString("; ") { it.title }}."
            }
            else ->
                "No se han detectado elementos incompatibles con tu perfil."
        }

        return RestrictionAnalysis(
            issues = issues,
            summary = summary,
            hasDanger = hasDanger,
            hasWarning = hasWarning
        )
    }

    private fun checkAllergens(
        issues: MutableList<RestrictionIssue>,
        productText: String,
        r: UserProfileEntity
    ) {
        if (r.selectedAllergenIds.isEmpty()) return
        val found: List<Allergen> = AllergenData.findAllergensInText(productText, r.selectedAllergenIds)
        for (allergen in found) {
            issues.add(
                RestrictionIssue(
                    type = IssueType.ALLERGEN,
                    level = IssueLevel.DANGER,
                    title = "Alérgeno: ${allergen.name}",
                    message = "Este producto contiene ${allergen.name.lowercase()}, que está en tu lista de restricciones."
                )
            )
        }
    }

    private fun checkBannedIngredients(
        issues: MutableList<RestrictionIssue>,
        productText: String,
        r: UserProfileEntity
    ) {
        if (r.bannedIngredients.isEmpty()) return
        val lower = AllergenData.normalize(productText)
        for (banned in r.bannedIngredients) {
            if (banned.isBlank()) continue
            if (lower.contains(AllergenData.normalize(banned))) {
                issues.add(
                    RestrictionIssue(
                        type = IssueType.INGREDIENT,
                        level = IssueLevel.DANGER,
                        title = "Ingrediente prohibido: $banned",
                        message = "Se ha detectado \"$banned\" en la lista de ingredientes."
                    )
                )
            }
        }
    }

    private fun checkAdditives(
        issues: MutableList<RestrictionIssue>,
        productText: String,
        additivesTags: List<String>,
        r: UserProfileEntity,
        catálogo: List<SemaphoreAdditive>
    ) {
        if (r.bannedAdditiveCodes.isEmpty()) return

        val porCodigo = catálogo.associateBy { it.code.uppercase() }
        val detectados = linkedMapOf<String, SemaphoreAdditive?>()

        // Aditivos presentes en la etiqueta, según el catálogo del estudio.
        catálogo.forEach { additive ->
            val codigo = additive.code.uppercase()
            if (codigo in detectados) return@forEach
            if (ENumberMatcher.contiene(productText, codigo)) detectados[codigo] = additive
        }
        // Y los que ya vienen resueltos por Open Food Facts.
        additivesTags.forEach { tag ->
            val codigo = tag.trim().uppercase()
            if (codigo.isNotEmpty() && codigo !in detectados) {
                detectados[codigo] = porCodigo[codigo]
            }
        }

        for ((codigo, additive) in detectados) {
            if (codigo !in r.bannedAdditiveCodes.map { it.uppercase() }) continue
            val nivel = additive?.level
            val titulo = if (additive != null) {
                "Aditivo: $codigo - ${additive.name}"
            } else {
                "Aditivo: $codigo"
            }
            val mensaje = additive?.reason
                ?: "Este aditivo esta en tu lista de restricciones."
            issues.add(
                RestrictionIssue(
                    type = IssueType.ADDITIVE,
                    level = if (nivel == SemaphoreLevel.AVOID) IssueLevel.DANGER else IssueLevel.WARNING,
                    title = titulo,
                    message = mensaje,
                    additiveLevel = nivel
                )
            )
        }
    }

    private fun checkNutrientLimits(
        issues: MutableList<RestrictionIssue>,
        nutriments: Map<String, Double>,
        r: UserProfileEntity
    ) {
        if (nutriments.isEmpty()) return
        val enabled: List<NutrientLimit> = NutrientLimitData.enabled(r.enabledNutrientLimits)
            .map { limit ->
                // El límite de energía se ajusta al peso y a la actividad que el
                // usuario configura. Es una estimación orientativa, no una pauta.
                if (limit.key == "energy") {
                    limit.copy(dailyLimit = limiteEnergetico(r))
                } else {
                    limit
                }
            }
        for (limit in enabled) {
            if (limit.warningThreshold < 0) continue
            val value = valorDeNutriente(nutriments, limit.key) ?: continue
            val percentage = value / limit.dailyLimit
            val level = when {
                percentage > 1.0 -> IssueLevel.DANGER
                percentage > limit.warningThreshold -> IssueLevel.WARNING
                else -> continue
            }
            val pct = (percentage * 100).toInt().coerceIn(0, 999)
            issues.add(
                RestrictionIssue(
                    type = IssueType.NUTRIENT,
                    level = level,
                    title = "${limit.name}: $value${limit.unit} (${pct}% del límite diario)",
                    message = "Supera los límites diarios que configuraste para ${limit.name.lowercase()}.",
                    nutrientKey = limit.key,
                    percentage = pct
                )
            )
        }
    }

    /** Estimación orientativa del gasto energético diario según peso y actividad. */
    private fun limiteEnergetico(r: UserProfileEntity): Double {
        val factor = when (r.activityLevel) {
            ActivityLevel.SEDENTARIO -> 25.0
            ActivityLevel.MODERADO -> 30.0
            ActivityLevel.ACTIVO -> 35.0
            ActivityLevel.MUY_ACTIVO -> 40.0
        }
        return (r.weight * factor).coerceIn(1200.0, 4000.0)
    }

    /**
     * Valor de un limite diario en el mapa de nutrientes.
     *
     * Los limites se nombran en camelCase ("saturatedFat", "protein",
     * "energy"), mientras que Open Food Facts y el OCR de la etiqueta usan las
     * claves de la tabla nutricional ("saturated-fat", "proteins",
     * "energy-kcal"). Sin estos alias, cuatro de los diez limites no encontraban
     * su valor ni siquiera con codigo de barras.
     */
    private fun valorDeNutriente(nutriments: Map<String, Double>, key: String): Double? {
        val alias = when (key) {
            "energy" -> listOf("energy", "energy-kcal")
            "protein" -> listOf("protein", "proteins")
            "saturatedFat" -> listOf("saturatedFat", "saturated-fat")
            "transFat" -> listOf("transFat", "trans-fat")
            else -> listOf(key)
        }
        return alias.firstNotNullOfOrNull { nutriments[it] }
    }

    private fun checkNutriscore(
        issues: MutableList<RestrictionIssue>,
        nutriscore: String?
    ) {
        if (nutriscore.isNullOrBlank()) return
        val grade = nutriscore.uppercase()
        if (grade == "D" || grade == "E") {
            issues.add(
                RestrictionIssue(
                    type = IssueType.NUTRI_SCORE,
                    level = IssueLevel.WARNING,
                    title = "Nutri-Score: $grade",
                    message = "El valor nutricional podría mejorarse."
                )
            )
        }
    }
}