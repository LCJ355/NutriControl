package com.nutricontrol.app.engine

import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.PurineAliasEntity
import com.nutricontrol.app.data.PurineFoodEntity
import com.nutricontrol.app.data.UserProfileEntity

object PurineEngine {

    fun analyze(
        ingredients: List<String>,
        purineFoods: List<PurineFoodEntity>,
        aliases: List<PurineAliasEntity>,
        profile: UserProfileEntity? = null
    ): PurineAnalysis {
        // Sin ingredientes no se puede afirmar que el producto sea favorable:
        // simplemente no hay datos. Antes se devolvía FAVORABLE por defecto.
        if (ingredients.isEmpty()) {
            return PurineAnalysis(
                label = "SIN DATOS",
                reason = "No se ha podido leer la lista de ingredientes.",
                matchedFoods = emptyList(),
                estimatedPurines = null
            )
        }

        val text = ingredients.joinToString(" ").lowercase()
        val matched = mutableListOf<MatchedFood>()

        for (alias in aliases) {
            val found = alias.keywords.any { keyword ->
                val idx = text.indexOf(keyword)
                if (idx >= 0) {
                    val before = if (idx > 0) text[idx - 1] else ' '
                    val after = if (idx + keyword.length < text.length) text[idx + keyword.length] else ' '
                    !before.isLetterOrDigit() && !after.isLetterOrDigit()
                } else {
                    false
                }
            }

            if (found) {
                val dbFood = purineFoods.find { food ->
                    food.nameEs.lowercase().let { name ->
                        alias.keywords.any { kw -> name == kw || name.startsWith(kw) }
                    }
                }

                if (dbFood != null) {
                    matched.add(
                        MatchedFood(
                            nameEs = dbFood.nameEs,
                            purineMg = dbFood.purineMg,
                            category = dbFood.category,
                            confidence = 0.95f,
                            isAlcohol = dbFood.isAlcohol
                        )
                    )
                } else {
                    val estimatedMg = estimatePurine(alias.singular)
                    matched.add(
                        MatchedFood(
                            nameEs = alias.singular,
                            purineMg = estimatedMg,
                            category = estimateCategory(estimatedMg),
                            confidence = 0.7f,
                            isAlcohol = alias.singular.lowercase() == "cerveza"
                        )
                    )
                }
            }
        }

        val distinct = matched.distinctBy { it.nameEs }
        val alcoholMatch = distinct.filter { it.isAlcohol }
        val purineMatch = distinct.filter { !it.isAlcohol }
        val highPurine = purineMatch.filter { it.category == "ALTA" || it.category == "MUY_ALTA" }

        val score = when {
            highPurine.isNotEmpty() -> 80
            purineMatch.any { it.category == "MODERADA" } -> 50
            purineMatch.isNotEmpty() -> 20
            else -> 0
        }

        val label = when {
            score >= 30 -> "PRECAUCION"
            else -> "FAVORABLE"
        }

        val reason = buildString {
            if (highPurine.isNotEmpty()) {
                val food = highPurine.first()
                append(
                    "Se ha identificado un ingrediente asociado a un contenido elevado de purinas: " +
                        "${food.nameEs} (${food.purineMg} mg/100g, categoria ${food.category})."
                )
            } else if (purineMatch.isNotEmpty()) {
                val food = purineMatch.maxByOrNull { it.purineMg }!!
                append(
                    "Se han detectado ingredientes con contenido moderado de purinas: " +
                        "${food.nameEs} (${food.purineMg} mg/100g)."
                )
            } else {
                append("No se han identificado ingredientes con contenido significativo de purinas.")
            }

            if (alcoholMatch.isNotEmpty()) {
                append(
                    " El consumo de alcohol (cerveza, vino) puede elevar los niveles de acido urico " +
                        "independientemente de su contenido en purinas."
                )
            }
        }

        val estimatedPurines = purineMatch.maxOfOrNull { it.purineMg }

        val hasGota = profile?.conditions?.any {
            it == MedicalCondition.GOTA || it == MedicalCondition.HIPERURICEMIA
        } == true

        val finalLabel = when {
            hasGota && score >= 30 -> "ALTO"
            hasGota && score > 0 -> "PRECAUCION"
            else -> label
        }

        val finalReason = buildString {
            append(reason)
            if (hasGota && score > 0) {
                append(
                    " ATENCION: Tu perfil indica gota o hiperuricemia. " +
                        "Se recomienda evitar o limitar estrictamente estos alimentos."
                )
            }
        }

        return PurineAnalysis(
            label = finalLabel,
            reason = finalReason,
            matchedFoods = distinct,
            estimatedPurines = estimatedPurines
        )
    }

    private fun estimatePurine(name: String): Int = when (name.lowercase()) {
        "sardina", "anchoa", "boqueron en vinagre", "mejillon", "arenque" -> 300
        "atun", "bonito", "ventresca", "jurel", "caballa", "melva" -> 180
        "pulpo", "calamar", "gamba", "langostino", "txangurro" -> 140
        "cangrejo", "bogavante", "centollo", "necora" -> 120
        "higado", "rinon", "criadillas" -> 200
        "cerveza" -> 9
        "levadura", "espirulina", "chlorella" -> 500
        "jamon", "morcilla", "chorizo" -> 80
        "bacalao", "merluza", "trucha", "salmon", "dorada", "lubina" -> 90
        "rape", "lenguado", "rodaballo", "congro", "abadejo" -> 85
        "lucio", "perca", "barbo", "carpio" -> 80
        "pollo", "ternera", "cerdo", "conejo" -> 100
        "lenteja", "garbanzo" -> 30
        "espinaca", "champinon" -> 20
        else -> 50
    }

    private fun estimateCategory(mg: Int): String = when {
        mg >= 300 -> "MUY_ALTA"
        mg >= 150 -> "ALTA"
        mg >= 50 -> "MODERADA"
        else -> "BAJA"
    }
}